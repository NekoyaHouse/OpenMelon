package dev.zenhao.melon.module.modules.movement

import dev.zenhao.melon.Melon
import dev.zenhao.melon.module.Category
import dev.zenhao.melon.module.Module
import dev.zenhao.melon.utils.TimerUtils
import melon.events.PacketEvents
import melon.system.event.SafeClientEvent
import melon.utils.entity.EntityUtils.isMoving
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket
import kotlin.math.max
import kotlin.math.min

object TickShift: Module(
    name = "TickShift",
    langName = "无移动加速",
    description = "Ez run",
    category = Category.MOVEMENT
) {

    private val timer by fsetting("Timer", 2.0f, 1.0f, 4.0f)
    private val packets by isetting("Packets", 20, 0, 1000)
    private val sneaking by bsetting("Sneaking", false)
    private val cancelGround by bsetting("CancelGround", false)
    private val cancelRotate by bsetting("CancelRotate", false)
    private val lagTime by isetting("LagTime", 1000, 0, 10000)

    private var ticks = 0
    private val lagTimer = TimerUtils()

    override fun onEnable() {
        reset()
    }

    override fun onDisable() {
        reset()
    }

    override fun getHudInfo(): String = ticks.toString()

    init {

        onMotion {
            if (!isMoving()) {
                Melon.TICK_TIMER = 1.0f
                ticks = min(ticks +1, packets)
            }

            if (!lagTimer.passed(lagTime)) {
                reset()
            } else if (ticks <= 0 || !isMoving() || (!sneaking && player.isSneaking)) {
                Melon.TICK_TIMER = 1.0f
            }
        }

        onPacketReceive {
            if (it.packet is PlayerPositionLookS2CPacket) lagTimer.reset()
        }

        onPacketSend {
            if (it.packet !is PlayerMoveC2SPacket) return@onPacketSend
            when (it.packet) {
                is PlayerMoveC2SPacket.Full -> {
                    shift(it, true)
                }

                is PlayerMoveC2SPacket.PositionAndOnGround -> {
                    shift(it, true)
                }

                is PlayerMoveC2SPacket.LookAndOnGround -> {
                    if (cancelRotate && (cancelGround || it.packet.isOnGround == player.onGround)) it.cancel()
                    shift(it, false)
                }

                is PlayerMoveC2SPacket.OnGroundOnly -> {
                    if (cancelGround) it.cancel()
                    shift(it, false)
                }
            }
        }

    }

    private fun SafeClientEvent.shift(event: PacketEvents.Send, moving: Boolean) {
        if (event.cancelled) return
        if (moving && isMoving() && ticks > 0 && (!sneaking || player.isSneaking)) {
            Melon.TICK_TIMER = getTimerValue()
        }
        ticks = max(0, ticks - 1)
    }

    private fun getTimerValue(): Float = timer

    private fun reset() {
        Melon.TICK_TIMER = 1.0f
        ticks = 0
    }

}