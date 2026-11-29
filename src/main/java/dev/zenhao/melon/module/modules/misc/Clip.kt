package dev.zenhao.melon.module.modules.misc

import dev.zenhao.melon.module.Category
import dev.zenhao.melon.module.Module
import melon.utils.entity.EntityUtils.isMoving
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket
import net.minecraft.util.math.MathHelper
import kotlin.math.floor

object Clip: Module(
    name = "Clip",
    langName = "卡墙",
    category = Category.MISC,
    description = "Clip in xiao song"
) {

    private val delay by isetting("Delay", 5, 1, 10)

    private var packets = 0

    override fun onDisable() {
        packets = 0
    }

    override fun onEnable() {
        packets = 0
    }

    override fun getHudInfo(): String = packets.toString()

    init {

        onMotion {
            if (isMoving()) {
                packets = 0
                return@onMotion
            }

            if (player.age % delay == 0) {
                player.setPosition(
                    player.x + MathHelper.clamp(
                        (roundToClosest(
                            player.x, floor(
                                player.x
                            ) + 0.241, floor(player.x) + 0.759
                        ) - player.x),
                        -0.03, 0.03
                    ), player.y, player.z + MathHelper.clamp(
                        (roundToClosest(
                            player.z, floor(player.z) + 0.241, floor(
                                player.z
                            ) + 0.759
                        ) - player.z),
                        -0.03, 0.03
                    )
                )

                connection.sendPacket(PlayerMoveC2SPacket.PositionAndOnGround(
                    player.x, player.y, player.z, true
                ))

                connection.sendPacket(PlayerMoveC2SPacket.PositionAndOnGround(
                    roundToClosest(player.x, floor(player.x) + 0.23, floor(player.x) + 0.77),
                    player.y,
                    roundToClosest(player.z, floor(player.z) + 0.23, floor(player.z) + 0.77),
                    true))
            }
        }

    }

    private fun roundToClosest(num: Double, low: Double, high: Double): Double {
        val d2 = high - num
        val d1 = num - low
        if (d2 > d1) {
            return low
        }
        return high
    }

}