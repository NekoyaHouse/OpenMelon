package melon.events.player

import melon.system.event.Event
import melon.system.event.EventBus
import melon.system.event.IEventPosting

class PlayerJumpEvent(var yaw: Float): Event, IEventPosting by Companion {
    companion object : EventBus()
}