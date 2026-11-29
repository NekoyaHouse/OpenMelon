package dev.zenhao.melon.module.modules.combat

import dev.zenhao.melon.manager.HotbarManager.spoofHotbar
import dev.zenhao.melon.manager.HotbarManager.spoofHotbarBypass
import dev.zenhao.melon.manager.RotationManager
import dev.zenhao.melon.module.Category
import dev.zenhao.melon.module.Module
import dev.zenhao.melon.utils.TimerUtils
import dev.zenhao.melon.utils.inventory.HotbarSlot
import melon.system.event.SafeClientEvent
import melon.system.util.interfaces.DisplayEnum
import melon.utils.combat.getTargetList
import melon.utils.concurrent.threads.runSafe
import melon.utils.extension.fastPos
import melon.utils.extension.sendSequencedPacket
import melon.utils.inventory.slot.firstItem
import melon.utils.inventory.slot.hotbarSlots
import melon.utils.player.getTargetSpeed
import melon.utils.world.getNeighbor
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.item.Items
import net.minecraft.network.packet.c2s.play.HandSwingC2SPacket
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket
import net.minecraft.util.Hand
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Direction
import team.exception.melon.util.math.distanceSqToCenter
import team.exception.melon.util.math.sq

/**
 *
 * README: 都搞成list是为了以后个体其他可能要筛选走位置的功能整的
 *
 */
object PistonPush : Module(
    name = "PistonPush",
    langName = "活塞推人",
    category = Category.COMBAT,
    description = "Pushing your enemy out of the hole with pistons"
) {

    private val page = msetting("Page", Page.GENERAL)

    //General
    private val placeRange = dsetting("PlaceRange", 6.0, 0.0, 6.0).enumIs(page, Page.GENERAL)
    private val enemyRange = dsetting("EnemyRange", 8.0, 0.0, 10.0).enumIs(page, Page.GENERAL)
    private val blocksPerTick = isetting("BlocksPerTick", 4, 0, 10).enumIs(page, Page.GENERAL)
    private val rotate = bsetting("Rotate", false).enumIs(page, Page.GENERAL)
    private val rotatePiro = bsetting("PiroRotate", true).enumIs(page, Page.GENERAL).isTrue(rotate)
    private val strictDirection = bsetting("StrictDirection", false).enumIs(page, Page.GENERAL)
    private val spoofBypass by bsetting("SpoofBypass", false).enumIs(page, Page.GENERAL)
    private val swing by bsetting("Swing", true).enumIs(page, Page.GENERAL)
    private val packetSwing by bsetting("PacketSwing", false).enumIs(page, Page.GENERAL).isTrue { swing }

    //Calc
    private val checkY = bsetting("CheckY", true).enumIs(page, Page.CALCULATION) //没写完未来再整
    private val placeDelay = isetting("PlaceDelay", 50, 0, 250).enumIs(page, Page.CALCULATION)
    private val toggleMode = msetting("ToggleMode", Mode.Smart).enumIs(page, Page.CALCULATION)
    private val speedLimit = dsetting("MaxSpeed", 2.5, 0.0, 36.0).enumIs(page, Page.CALCULATION).enumIs(toggleMode, Mode.Smart)

    private val pushedPlayer: ArrayList<PlayerEntity> = ArrayList()
    private val timer: TimerUtils = TimerUtils()
    private var stage: Stage = Stage.Start
    private var placedInTick: Int = 0

    override fun onEnable() {
        runSafe {
            stage = Stage.Start
            timer.reset()
            placedInTick = 0
            pushedPlayer.clear()
        }
    }

    init {
        onMotion {
            getTargetList(enemyRange.value).forEach { player ->
                if (toggleMode.value == Mode.Smart) {
                    if (getTargetSpeed(player) > speedLimit.value) {
                        if (pushedPlayer.contains(player)) pushedPlayer.remove(player)
                        return@forEach
                    }
                    if (pushedPlayer.contains(player)) return@forEach
                }

                when (stage) {
                    Stage.Start -> {
                        stage = Stage.Piston
                    }
                    Stage.Piston -> {
                        getPistonPos(player.blockPos).entries.firstOrNull()?.let { data ->
                            try {
                                if (placeBlock(data.key, data.value, false)) { stage = Stage.Redstone }
                            } catch (_: IndexOutOfBoundsException) {
                                
                            }
                        }
                    }
                    Stage.Redstone -> {
                        getPistonPos(player.blockPos).entries.firstOrNull()?.let { data1 ->

                            try {
                                if (placeBlock(getRedStonePos(data1.key, data1.value)[0], null, true)) {
                                    pushedPlayer.add(player)
                                    stage = Stage.Pull
                                }
                            } catch (_: IndexOutOfBoundsException) {

                            }
                        }
                    }
                    Stage.Pull -> {
                        if (toggleMode.value == Mode.Toggle) {
                            toggle()
                        } else {
                            stage = Stage.Start
                        }
                        //TODO:pull feature
                    }
                }
            }
        }
    }

    private fun SafeClientEvent.placeBlock(pos: BlockPos,facing: Direction?, isRedstone: Boolean): Boolean {
        if (placedInTick > blocksPerTick.value) {
            placedInTick = 0
            return false
        }
        if (!timer.passedMs(placeDelay.value.toLong())) return false
        if (facing == null && !isRedstone) return false


        RotationManager.addRotations(pos, rotatePiro.value)

        facing?.let {
            if (!isRedstone) pistonRotate(pos, it.opposite)
        }

        getBlockType(isRedstone)?.let { item ->
            if (spoofBypass) spoofHotbarBypass(item) {
                sendSequencedPacket(world) {
                    fastPos(pos, strictDirection.value, sequence = it)
                }
                placedInTick++
                timer.reset()
            }
            else spoofHotbar(item) {
                sendSequencedPacket(world) {
                    fastPos(pos, strictDirection.value, sequence = it)
                }
                placedInTick++
                timer.reset()
            }

            if (swing) {
                if (packetSwing) connection.sendPacket(HandSwingC2SPacket(Hand.MAIN_HAND))
                else player.swingHand(Hand.MAIN_HAND)
            }
        }
        return true
    }

    private fun SafeClientEvent.getBlockType(isRedstone: Boolean): HotbarSlot? {
        return if (isRedstone) player.hotbarSlots.firstItem(Items.REDSTONE_BLOCK)
        else player.hotbarSlots.firstItem(Items.STICKY_PISTON) ?: player.hotbarSlots.firstItem(Items.PISTON)
    }

    private fun SafeClientEvent.pistonRotate(pos: BlockPos, facing: Direction) {
        RotationManager.startRotation()
        RotationManager.addRotations(blockPos = pos, prio = rotatePiro.value, side = true)

        connection.sendPacket(
            PlayerMoveC2SPacket.LookAndOnGround(
                when (facing) {
                    Direction.EAST -> -90f
                    Direction.NORTH -> 180f
                    Direction.SOUTH -> 0f
                    Direction.WEST -> 90f
                    else -> 0f
                }, 5.0f, true
            )
        )
    }

    fun SafeClientEvent.canPlacePiston(pos: BlockPos): Boolean {
        return getPistonPos(pos).isNotEmpty()
    }

    private fun SafeClientEvent.getPistonPos(pos: BlockPos): HashMap<BlockPos, Direction> {
        val list: HashMap<BlockPos, Direction> = HashMap()
        for (facing in Direction.entries) {
            if (facing == Direction.UP || facing == Direction.DOWN) continue
            val directionPos = pos.offset(facing).up()
            if (world.isAir(directionPos) && getNeighbor(directionPos) == null) continue
            if (getRedStonePos(directionPos, facing).isEmpty()) continue
            list[directionPos] = facing.opposite
        }
        list.filter { data -> player.eyePos.distanceSqToCenter(data.key) <= placeRange.value.sq }
        return list
    }

    private fun SafeClientEvent.getRedStonePos(pos: BlockPos, direction: Direction): List<BlockPos> {
        val list: ArrayList<BlockPos> = ArrayList()
        for (facing in Direction.entries) {
            if (facing == direction) continue
            if (world.isAir(pos.offset(facing))) list.add(pos.offset(facing))
        }
        return list.filter { block -> player.eyePos.distanceSqToCenter(block) <= placeRange.value.sq }
    }

    enum class Page(override val displayName: CharSequence): DisplayEnum {
        GENERAL("General"),
        CALCULATION("Calc"),
        PAUSE("Pause")
    }

    enum class Mode(override val displayName: CharSequence): DisplayEnum {
        Toggle("Toggle"),
        Smart("Smart")
    }

    enum class Stage {
        Start,
        Piston,
        Redstone,
        Pull
    }

}