package dev.zenhao.melon.module.modules.movement

import dev.zenhao.melon.manager.RotationManager.lastRotationYaw
import dev.zenhao.melon.module.Category
import dev.zenhao.melon.module.Module
import melon.events.input.MovementInputEvent
import melon.events.player.PlayerJumpEvent
import melon.events.player.PlayerVelocityStrafeEvent
import melon.system.event.safeEventListener
import net.minecraft.util.math.MathHelper
import kotlin.math.abs


object StrafeFix: Module(
    name = "StrafeFix",
    langName = "移动修复",
    description = "Better movement to bypass grim ac",
    category = Category.MOVEMENT
) {

    init {

        safeEventListener<MovementInputEvent> { event ->
            lastRotationYaw?.let { yaw ->
                val forward: Float = event.forward
                val strafe: Float = event.strafe

                val angle = MathHelper.wrapDegrees(Math.toDegrees(direction(player.yaw, forward, strafe)))

                if (forward == 0f && strafe == 0f) {
                    return@safeEventListener
                }

                var closestForward = 0f
                var closestStrafe = 0f
                var closestDifference = Float.MAX_VALUE

                for (predictedForward in -1..1) {
                    for (predictedStrafe in -1..1) {
                        if (predictedStrafe == 0 && predictedForward == 0) continue

                        val predictedAngle = MathHelper.wrapDegrees(Math.toDegrees(
                            direction(yaw, predictedForward.toFloat(), predictedStrafe.toFloat())))
                        val difference = abs(angle - predictedAngle)

                        if (difference < closestDifference) {
                            closestDifference = difference.toFloat()
                            closestForward = predictedForward.toFloat()
                            closestStrafe = predictedStrafe.toFloat()
                        }
                    }
                }

                event.forward = closestForward
                event.strafe = closestStrafe
            }
        }

        safeEventListener<PlayerVelocityStrafeEvent> { event ->
            lastRotationYaw?.let { event.yaw = it }
        }

        safeEventListener<PlayerJumpEvent> { event ->
            lastRotationYaw?.let { event.yaw = it }
        }

    }

    private fun direction(rotationYaw0: Float, moveForward: Float, moveStrafing: Float): Double {
        var rotationYaw = rotationYaw0
        if (moveForward < 0f) rotationYaw += 180f

        var forward = 1f

        if (moveForward < 0f) forward = -0.5f
        else if (moveForward > 0f) forward = 0.5f

        if (moveStrafing > 0f) rotationYaw -= 90f * forward
        if (moveStrafing < 0f) rotationYaw += 90f * forward

        return Math.toRadians(rotationYaw.toDouble())
    }

}