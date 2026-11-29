package dev.zenhao.melon.module.hud

import dev.zenhao.melon.module.Category
import dev.zenhao.melon.module.HUDModule
import melon.events.TickEvent
import melon.system.event.SafeClientEvent
import melon.system.event.safeEventListener
import melon.system.render.newfont.FontRenderers
import melon.system.util.color.ColorRGB
import melon.utils.concurrent.threads.runSafe
import melon.utils.inventory.slot.allSlots
import net.minecraft.client.gui.DrawContext
import net.minecraft.item.Item
import net.minecraft.item.ItemStack
import net.minecraft.item.Items

object CombatItemHUD: HUDModule(
    name = "CombatItemHUD",
    langName = "战斗物品渲染",
    category = Category.HUD
) {

    private val crystal by bsetting("Crystal", true)
    private val gApple by bsetting("GApple", true)
    private val totem by bsetting("Totem", true)
    private val xp by bsetting("XP", true)
    private val potion by bsetting("SplashPotion", true)

    private val counts = mutableMapOf<Item, Int>()

    override var width: Float
        get() {
            var sum = 0f

            val itemWidth = 20f

            if (crystal) sum += itemWidth
            if (gApple) sum += itemWidth
            if (totem) sum += itemWidth
            if (xp) sum += itemWidth
            if (potion) sum += itemWidth

            return sum
        }
        set(_) {}
    override var height = 25f

    override fun onRender(context: DrawContext) {
        runSafe {
            var iteration = 0

            if (crystal) {
                drawItem(context, Items.END_CRYSTAL, iteration)
                ++iteration
            }
            if (gApple) {
                drawItem(context, Items.ENCHANTED_GOLDEN_APPLE, iteration)
                ++iteration
            }
            if (totem) {
                drawItem(context, Items.TOTEM_OF_UNDYING, iteration)
                ++iteration
            }
            if (xp) {
                drawItem(context, Items.EXPERIENCE_BOTTLE, iteration)
                ++iteration
            }
            if (potion) {
                drawItem(context, Items.SPLASH_POTION, iteration)
                ++iteration
            }

        }
    }

    init {
        safeEventListener<TickEvent.Post> {
            if (crystal) counts[Items.END_CRYSTAL] = getItemCount(Items.END_CRYSTAL)
            if (gApple) counts[Items.ENCHANTED_GOLDEN_APPLE] = getItemCount(Items.ENCHANTED_GOLDEN_APPLE)
            if (totem) counts[Items.TOTEM_OF_UNDYING] = getItemCount(Items.TOTEM_OF_UNDYING)
            if (xp) counts[Items.EXPERIENCE_BOTTLE] = getItemCount(Items.EXPERIENCE_BOTTLE)
            if (potion) counts[Items.SPLASH_POTION] = getItemCount(Items.SPLASH_POTION)
        }
    }

    private fun drawItem(context: DrawContext, item: Item, iteration: Int) {
        context.drawItem(ItemStack(item), x.toInt() + iteration * 20, y.toInt())
        FontRenderers.lexend.drawString(context.matrices, counts.getOrDefault(item, 0).toString(),
            (x + iteration * 20f + 8 - FontRenderers.lexend.getStringWidth(counts.getOrDefault(item, 0).toString()) / 2),
            (y + 20f), ColorRGB(255, 255, 255).toArgb(),
            false)
    }

    fun SafeClientEvent.getItemCount(item: Item): Int {
        var count = 0
        player.allSlots.forEach {
            if (it.stack.item == item) {
                count += it.stack.count
            }
        }
        return count
    }

}