package dev.zenhao.melon.module.modules.player.disabler

import dev.zenhao.melon.module.Category
import dev.zenhao.melon.module.Module

object Disabler: Module(
    name = "Disabler",
    langName = "禁用包绕过",
    category = Category.PLAYER
) {

    val burrowBypass by bsetting("BurrowBypass", false)
    val noServerMove by bsetting("NoServerMove", false).isTrue { burrowBypass }
    val rotateInBurrow by bsetting("RotateInBur", false).isTrue { burrowBypass }
    val posSync by bsetting("PosSync", false).isTrue { burrowBypass }

    val bedrockBurrow by bsetting("BedrockBurrow", false)

    override fun onEnable() {
        BurrowBypass.enable()
        BedrockBurrow.enable()
    }

    override fun onDisable() {
        BurrowBypass.disable()
        BedrockBurrow.disable()
    }

}