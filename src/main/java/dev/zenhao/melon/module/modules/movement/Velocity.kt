package dev.zenhao.melon.module.modules.movement

import dev.zenhao.melon.module.Category
import dev.zenhao.melon.module.Module
import melon.events.PacketEvents
import melon.system.event.safeEventListener
import melon.system.util.interfaces.DisplayEnum
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket
import net.minecraft.network.packet.s2c.play.ExplosionS2CPacket
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Direction

object Velocity : Module(name = "Velocity", langName = "防击退", category = Category.MOVEMENT) {
    val noPush = bsetting("NoPush", true)
    private val pauseInWater by bsetting("PauseInWater", false)
    private val explosions by bsetting("Explosions", true)
    private val mode by msetting("Mode", Mode.Custom)
    private val horizontal by fsetting("Horizontal", 0f, 0f, 100f).isTrue { mode == Mode.Custom }
    private val vertical by fsetting("Vertical", 0f, 0f, 100f).isTrue { mode == Mode.Custom }

    private var flag = false
    private var ccCooldown = 0

    init {
        safeEventListener<PacketEvents.Receive> { event ->

            if (pauseInWater && (player.isTouchingWater || player.isSubmergedInWater || player.isInLava)) return@safeEventListener

            if (ccCooldown > 0) {
                --ccCooldown
                return@safeEventListener
            }

            when (event.packet) {

                is EntityVelocityUpdateS2CPacket -> {
                    val velocity = event.packet
                    if (velocity.id == player.id) {
                        when (mode) {
                            Mode.Custom -> {
                                velocity.velocityX *= (horizontal / 100f).toInt()
                                velocity.velocityY *= (vertical / 100f).toInt()
                                velocity.velocityZ *= (horizontal / 100f).toInt()
                            }

                            Mode.Cancel -> {
                                event.cancel()
                            }

                            Mode.Grim -> {
                                event.cancel()
                                flag = true
                            }
                        }
                    }
                }

                is ExplosionS2CPacket -> {
                    if (!explosions) return@safeEventListener

                    val velocity = event.packet

                    when (mode) {
                        Mode.Custom -> {
                            velocity.playerVelocityX *= horizontal / 100f
                            velocity.playerVelocityY *= vertical / 100f
                            velocity.playerVelocityZ *= horizontal / 100f
                        }

                        Mode.Cancel -> {
                            velocity.playerVelocityX = 0f
                            velocity.playerVelocityY = 0f
                            velocity.playerVelocityZ = 0f
                        }

                        Mode.Grim -> {
                            velocity.playerVelocityX = 0f
                            velocity.playerVelocityY = 0f
                            velocity.playerVelocityZ = 0f

                            flag = true
                        }
                    }
                }

                is PlayerPositionLookS2CPacket -> {
                    when (mode) {
                        Mode.Grim -> {
                            ccCooldown = 5
                        }
                    }
                }
            }
        }

        onMotion {

            if (pauseInWater && (player.isTouchingWater || player.isSubmergedInWater || player.isInLava)) return@onMotion

            when (mode) {

                Mode.Grim -> {
                    if (flag) {
                        if (ccCooldown <= 0) {
                            connection.sendPacket(PlayerMoveC2SPacket.Full(
                                player.x, player.y, player.z,
                                player.lastYaw, player.lastPitch, player.isOnGround
                            ))

                            connection.sendPacket(PlayerActionC2SPacket(
                                PlayerActionC2SPacket.Action.STOP_DESTROY_BLOCK,
                                BlockPos.ofFloored(player.pos),
                                Direction.DOWN
                            ))

                            flag = false
                        }
                    }
                }

            }

        }
    }

    override fun getHudInfo(): String {
        return (mode as DisplayEnum).displayString
    }

    override fun onEnable() {
        ccCooldown = 0
    }

    private enum class Mode(override val displayName: CharSequence): DisplayEnum {
        Cancel("Cancel"),
        Custom("Custom"),
        Grim("Grim")
    }
}