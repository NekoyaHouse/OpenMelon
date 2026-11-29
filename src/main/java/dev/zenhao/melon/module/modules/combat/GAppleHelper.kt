package dev.zenhao.melon.module.modules.combat

import dev.zenhao.melon.module.Category
import dev.zenhao.melon.module.Module
import melon.utils.inventory.slot.firstItem
import melon.utils.inventory.slot.hotbarSlots
import net.minecraft.item.Items

object GAppleHelper: Module(
    name = "GAppleHelper",
    langName = "金苹果助手",
    description = "Auto switch to golden apple",
    category = Category.COMBAT
) {

    init {
        onMotion {
            val gApple = player.hotbarSlots.firstItem(Items.ENCHANTED_GOLDEN_APPLE) ?:
                player.hotbarSlots.firstItem(Items.GOLDEN_APPLE) ?: return@onMotion

            player.inventory.selectedSlot = gApple.hotbarSlot
        }
    }

}