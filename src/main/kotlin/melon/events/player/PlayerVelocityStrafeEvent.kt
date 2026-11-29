package melon.events.player

import melon.system.event.*
import net.minecraft.util.math.Vec3d

class PlayerVelocityStrafeEvent(
    var yaw: Float
) : Event, ICancellable by Cancellable(), IEventPosting by Companion {
    companion object : EventBus()
}