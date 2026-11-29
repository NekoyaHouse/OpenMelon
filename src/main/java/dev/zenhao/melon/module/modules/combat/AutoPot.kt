package dev.zenhao.melon.module.modules.combat

import dev.zenhao.melon.manager.HotbarManager.spoofHotbar
import dev.zenhao.melon.manager.HotbarManager.spoofHotbarBypass
import dev.zenhao.melon.manager.HotbarManager.spoofInvBypass
import dev.zenhao.melon.module.Category
import dev.zenhao.melon.module.Module
import dev.zenhao.melon.utils.inventory.HotbarSlot
import melon.system.util.interfaces.DisplayEnum
import melon.utils.entity.EntityUtils.isMoving
import melon.utils.extension.sendSequencedPacket
import melon.utils.inventory.slot.allSlots
import melon.utils.inventory.slot.firstItem
import melon.utils.inventory.slot.hotbarSlots
import net.minecraft.item.Items
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket
import net.minecraft.util.Hand

object AutoPot: Module(
    name = "AutoPot",
    langName = "自动喷药水",
    description = "Auto using pots",
    category = Category.COMBAT
) {

    private val head by bsetting("Head", true)
    private val onlyStop by bsetting("OnlyStop", true).isTrue { head }

    private val silentMode by msetting("SilentMode", SilentMode.InvPick)

    init {

        onMotion { event ->
            val potSlot: HotbarSlot = when(silentMode) {
                SilentMode.PickSpoof -> {
                    player.hotbarSlots.firstItem(Items.SPLASH_POTION) ?: return@onMotion
                }

                else -> {
                    player.allSlots.firstItem(Items.SPLASH_POTION)?.let { HotbarSlot(it) } ?: return@onMotion
                }
            }


            fun doThrow() {
                val pitch = if (head && ((onlyStop && !isMoving()) || !onlyStop)) {
                    -90f
                } else {
                    90f
                }

                connection.sendPacket(PlayerMoveC2SPacket.LookAndOnGround(player.yaw, pitch, player.onGround))
                event.setRotation(player.yaw, pitch)
                sendSequencedPacket(world) {
                    PlayerInteractItemC2SPacket(Hand.MAIN_HAND, it)
                }
            }

            when (silentMode) {
                SilentMode.InvPick -> {
                    spoofInvBypass(potSlot) {
                        doThrow()
                    }
                }

                SilentMode.SwapSpoof -> {
                    spoofHotbarBypass(potSlot) {
                        doThrow()
                    }
                }

                SilentMode.PickSpoof -> {
                    spoofHotbar(potSlot) {
                        doThrow()
                    }
                }
            }

            disable()
        }

    }

    private enum class SilentMode(override val displayName: CharSequence): DisplayEnum {
        InvPick("InvPick"),
        PickSpoof("PickSpoof"),
        SwapSpoof("SwapSpoof")
    }

}