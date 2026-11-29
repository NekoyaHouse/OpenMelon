package dev.zenhao.melon.module.modules.misc

import dev.zenhao.melon.module.Category
import dev.zenhao.melon.module.Module
import dev.zenhao.melon.module.hud.CombatItemHUD.getItemCount
import dev.zenhao.melon.utils.TimerUtils
import net.minecraft.item.Items
import kotlin.random.Random

object Spammer : Module(name = "Spammer", langName = "刷屏", category = Category.MISC) {
    private val mode = msetting("Mode", Mode.Normal)
    private val text by ssetting("Text", "")
    private val kit_number by isetting("KitNum", 1, 0, 10).enumIs(mode, Mode.AutoKit)
    private val delay by isetting("Delay(S)", 60, 0, 600)
    private val activeMode = msetting("ActiveWhen", ActiveMode.OneTotem)
    private val antiKick = bsetting("Anti Kick", true).enumIs(mode, Mode.Normal)
    private val randomLength by isetting("RandomLength", 4, 0, 10).enumIs(mode, Mode.Normal).isTrue(antiKick)

    private val timer = TimerUtils()

    init {
        onLoop {
            if (timer.tickAndReset(delay * 1000)) {
                when (mode.value) {
                    Mode.Normal -> connection.sendChatMessage(if (antiKick.value) "$text - ${generateRandomLetters(randomLength)}" else text)
                    Mode.AutoKit -> {
                        when (activeMode.value) {
                            ActiveMode.OneTotem -> if (getItemCount(Items.TOTEM_OF_UNDYING) > 1) return@onLoop
                            ActiveMode.NoCrystal -> if (getItemCount(Items.END_CRYSTAL) > 0) return@onLoop
                            ActiveMode.Both -> if (getItemCount(Items.TOTEM_OF_UNDYING) > 1 || getItemCount(Items.END_CRYSTAL) > 0) return@onLoop
                        }
                        player.networkHandler.sendChatCommand("/$text $kit_number")
                    }
                }
            }
        }
    }

    override fun getHudInfo(): String? {
        return mode.value.toString()
    }

    private fun generateRandomLetters(length: Int): String {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz1234567890" // 可以根据需要修改字母集合
        return (1..length)
            .map { alphabet[Random.nextInt(alphabet.length)] }
            .joinToString("")
    }

    enum class ActiveMode {
        OneTotem,
        NoCrystal,
        Both
    }

    enum class Mode {
        Normal,
        AutoKit
    }

}