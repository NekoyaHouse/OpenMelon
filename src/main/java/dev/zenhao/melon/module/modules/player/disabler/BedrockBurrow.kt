package dev.zenhao.melon.module.modules.player.disabler

import melon.events.PacketEvents
import melon.system.event.ListenerOwner
import melon.system.event.safeEventListener
import melon.utils.entity.EntityUtils.isInBedrock
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket

object BedrockBurrow: ListenerOwner() {

    fun enable() { subscribe() }
    fun disable() { unsubscribe() }

    init {

        safeEventListener<PacketEvents.Send> {
            if (!Disabler.bedrockBurrow) return@safeEventListener
            if (!isInBedrock()) return@safeEventListener

            if (it.packet is PlayerMoveC2SPacket.Full
                || it.packet is PlayerMoveC2SPacket.LookAndOnGround) it.cancel()
        }

    }

}