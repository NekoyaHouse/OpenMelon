package dev.zenhao.melon.module.modules.player.disabler

import melon.events.PacketEvents
import melon.system.event.ListenerOwner
import melon.system.event.safeEventListener
import melon.utils.entity.EntityUtils.isInBurrow
import net.minecraft.network.packet.c2s.play.*
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket

object BurrowBypass: ListenerOwner() {

    fun enable() { subscribe() }
    fun disable() { unsubscribe() }

    private val packetsIgnore = mutableListOf<PlayerMoveC2SPacket.LookAndOnGround>()

    init {
        safeEventListener<PacketEvents.Send> {
            if (!Disabler.burrowBypass) return@safeEventListener
            if (!isInBurrow()) return@safeEventListener
            if (it.packet is PlayerMoveC2SPacket) {
                if (Disabler.rotateInBurrow) when (it.packet) {
                    is PlayerMoveC2SPacket.LookAndOnGround -> {
                        packetsIgnore.forEach { data ->
                            if (packetEquals(it.packet, data)) {
                                packetsIgnore.remove(data)
                                return@safeEventListener
                            }
                        }
                    }
                }

                it.cancel()
            }
        }

        safeEventListener<PacketEvents.Receive> {
            if (!Disabler.burrowBypass) return@safeEventListener
            if (!Disabler.noServerMove) return@safeEventListener
            if (!isInBurrow()) return@safeEventListener
            if (it.packet !is PlayerPositionLookS2CPacket) return@safeEventListener
            it.packet.yaw = player.yaw
            it.packet.pitch = player.pitch
            it.packet.x = player.x
            it.packet.y = player.y
            it.packet.z = player.z
        }

        safeEventListener<PacketEvents.Receive> {
            if (!Disabler.burrowBypass) return@safeEventListener
            if (!Disabler.posSync) return@safeEventListener
            if (!isInBurrow()) return@safeEventListener
            if (it.packet !is PlayerPositionLookS2CPacket) return@safeEventListener
            connection.sendPacket(PlayerMoveC2SPacket.Full(
                player.x, -1337.0, player.z,
                player.yaw, player.pitch,
                player.isOnGround
            ))
        }

        safeEventListener<PacketEvents.Send> {
            if (!Disabler.burrowBypass) return@safeEventListener
            if (!Disabler.rotateInBurrow) return@safeEventListener
            if (!isInBurrow()) return@safeEventListener

            if (!(it.packet is PlayerInteractEntityC2SPacket
                || it.packet is PlayerInteractBlockC2SPacket
                || it.packet is PlayerInteractItemC2SPacket)) return@safeEventListener

            packetsIgnore.add(PlayerMoveC2SPacket.LookAndOnGround(player.yaw, player.pitch, player.onGround))
            connection.sendPacket(packetsIgnore.last())
        }
    }

    private fun packetEquals(pkt1: PlayerMoveC2SPacket.LookAndOnGround, pkt2: PlayerMoveC2SPacket.LookAndOnGround): Boolean {
        return pkt1.x == pkt2.x && pkt1.y == pkt2.y && pkt1.z == pkt2.z
                && pkt1.yaw == pkt2.yaw && pkt1.pitch == pkt2.pitch
                && pkt1.changeLook == pkt2.changeLook && pkt1.changePosition == pkt2.changePosition
                && pkt1.onGround == pkt2.onGround
    }

}