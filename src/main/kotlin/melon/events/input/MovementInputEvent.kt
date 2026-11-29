package melon.events.input

import melon.system.event.*

class MovementInputEvent(var forward: Float, var strafe: Float): Event, IEventPosting by Companion {
    companion object : EventBus()
}