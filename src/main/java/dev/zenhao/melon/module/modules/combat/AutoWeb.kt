package dev.zenhao.melon.module.modules.combat

import dev.zenhao.melon.manager.HotbarManager.spoofHotbar
import dev.zenhao.melon.manager.RotationManager
import dev.zenhao.melon.module.Category
import dev.zenhao.melon.module.Module
import dev.zenhao.melon.module.modules.combat.PistonPush.canPlacePiston
import dev.zenhao.melon.utils.TimerUtils
import melon.system.event.SafeClientEvent
import melon.system.util.interfaces.DisplayEnum
import melon.utils.block.BlockUtil.getNeighbor
import melon.utils.combat.getPredictedTargetBox
import melon.utils.concurrent.threads.runSafe
import melon.utils.entity.EntityUtils
import melon.utils.extension.fastPos
import melon.utils.extension.sendSequencedPacket
import melon.utils.hole.SurroundUtils
import melon.utils.hole.SurroundUtils.checkHole
import melon.utils.inventory.slot.firstBlock
import melon.utils.inventory.slot.hotbarSlots
import net.minecraft.block.Blocks
import net.minecraft.entity.player.PlayerEntity
import team.exception.melon.util.math.distanceSqToCenter
import melon.utils.player.getTargetSpeed
import melon.utils.world.getNeighbor
import net.minecraft.util.math.BlockPos
import team.exception.melon.util.math.sq
import kotlin.collections.ArrayList

object AutoWeb : Module(
    name = "AutoWeb",
    langName = "凹凸尾部",
    category = Category.COMBAT,
    description = "Traps your Enemies with Webs."
) {
    private val page = msetting("Page", Page.GENERAL)

    //General
    private val placeRange = dsetting("PlaceRange", 6.0, 0.0, 6.0).enumIs(page, Page.GENERAL)
    private val enemyRange = dsetting("EnemyRange", 8.0, 0.0, 10.0).enumIs(page, Page.GENERAL)
    private val blocksPerTick = isetting("BlocksPerTick", 4, 0, 10).enumIs(page, Page.GENERAL)
    private val rotate = bsetting("Rotate", false).enumIs(page, Page.GENERAL)
    private val strictDirection = bsetting("StrictDirection", false).enumIs(page, Page.GENERAL)
    private val face = bsetting("FacePlace", true).enumIs(page, Page.GENERAL)

    //Calc
    private val predictTicks = isetting("PredictTicks", 4, 0, 10).enumIs(page, Page.CALCULATION)
    private val smartDelay = bsetting("SmartDelay", true).enumIs(page, Page.CALCULATION)
    private val delayIgnoreFirst = bsetting("IgnoreOnFirst", true).enumIs(page, Page.CALCULATION) //在第一次放这个蜘蛛网的时候不用放这么慢,在后续补的时候才套用慢一点的delay
    private val speedLimit = dsetting("MaxSpeed", 20.0, 0.0, 36.0).enumIs(page, Page.CALCULATION).isTrue(smartDelay)
    private val normalDelay = isetting("Delay", 100, 0, 1000).enumIs(page, Page.CALCULATION)
    private val limitDelay = isetting("LimitDelay", 400, 0, 1000).enumIs(page, Page.CALCULATION).isTrue(smartDelay)

    //Pause
    private val holeCheck = bsetting("HoleCheck", true).enumIs(page, Page.PAUSE)
    private val usePause = bsetting("PauseOnUse", false).enumIs(page, Page.PAUSE)
    private val healthCheck = bsetting("HealthCheck", true).enumIs(page, Page.PAUSE)
    private val health = isetting("HP", 8, 0, 36).enumIs(page, Page.PAUSE).isTrue(healthCheck)
    private val pistonCheck = bsetting("PistonCheck", true).enumIs(page, Page.PAUSE)

    private var placedBlock: ArrayList<BlockPos> = ArrayList()
    private val timer: TimerUtils = TimerUtils()
    private var target: PlayerEntity? = null
    private var placedInTick: Int = 0

    override fun onEnable() {
        runSafe {
            timer.reset()
            target = null
            placedInTick = 0
            placedBlock.clear()
        }
    }

    init {
        onLoop {
            if (usePause.value && player.isUsingItem) return@onLoop
            if (healthCheck.value && player.health < health.value) return@onLoop
            if (GAppleHelper.isEnabled) return@onLoop
            target = EntityUtils.getClosestEnemy(enemyRange.value)
            target?.let {
                if (holeCheck.value && checkHole(it) != SurroundUtils.HoleType.NONE) return@let
                if (pistonCheck.value && canPlacePiston(it.blockPos)) return@let
                EntityUtils.getBlocksInsidePlayerBox(getPredictedTargetBox(it, predictTicks.value), if (face.value) it.blockY + 2 else it.blockY + 1)
                    .filter { block -> world.isAir(block) }
                    .filter { block -> player.eyePos.distanceSqToCenter(block) <= placeRange.value.sq }
                    .filter { block -> getNeighbor(block, strictDirection.value) != null }
                    .forEach { blockPos -> placeBlock(blockPos, it) }
            }
        }
    }

    private fun SafeClientEvent.placeBlock(blockPos: BlockPos, target: PlayerEntity) {
        if (placedInTick > blocksPerTick.value) {
            placedInTick = 0
            return
        }
        player.hotbarSlots.firstBlock(Blocks.COBWEB)?.let { slot ->
            val delay = getDelay(blockPos, target)
            if (timer.passedMs(delay.toLong())) {
                if (rotate.value) RotationManager.addRotations(blockPos, false)
                spoofHotbar(slot) {
                    sendSequencedPacket(world) {
                        if (delayIgnoreFirst.value && !placedBlock.contains(blockPos)) placedBlock.add(blockPos)
                        fastPos(blockPos, strictDirection.value, sequence = it)
                    }
                }
                placedInTick++
                timer.reset()
            }
        }
    }

    private fun getDelay(pos: BlockPos, target: PlayerEntity): Int {
        if (!smartDelay.value) return normalDelay.value
        if (delayIgnoreFirst.value && !placedBlock.contains(pos)) return normalDelay.value
        if (getTargetSpeed(target) <= speedLimit.value) return limitDelay.value

        placedBlock.clear()
        return normalDelay.value
    }

    override fun getHudInfo(): String {
        return target?.name?.string.toString()
    }

    enum class Page(override val displayName: CharSequence): DisplayEnum {
        GENERAL("General"),
        CALCULATION("Calc"),
        PAUSE("Pause")
    }
}