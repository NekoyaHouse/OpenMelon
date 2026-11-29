package dev.zenhao.melon.manager

import dev.zenhao.melon.utils.math.path.TeleportPath.computePath
import melon.events.TickEvent
import melon.events.player.PlayerMotionEvent
import melon.system.event.AlwaysListening
import melon.system.event.SafeClientEvent
import melon.system.event.safeEventListener
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket
import net.minecraft.util.math.Vec3d
import java.util.concurrent.CopyOnWriteArrayList

object TeleportManager: AlwaysListening {

    private var pathTo: CopyOnWriteArrayList<Vec3d>? = null
    private var pathBack: CopyOnWriteArrayList<Vec3d>? = null
    private var func: (() -> Unit)? = null

    fun onInit() {
        safeEventListener<TickEvent.Post>(Int.MIN_VALUE) {
            val path0 = pathTo ?: return@safeEventListener
            if (path0.isEmpty()) {
                func?.invoke()
                pathTo = null
                func = null
                return@safeEventListener
            }
            val data = path0.removeFirst()
            connection.sendPacket(PlayerMoveC2SPacket.PositionAndOnGround(data.x, data.y, data.z, true))
        }

        safeEventListener<TickEvent.Post>(Int.MIN_VALUE) {
            val path0 = pathBack ?: return@safeEventListener
            if (path0.isEmpty()) {
                pathBack = null
                func = null
                return@safeEventListener
            }
            val data = path0.removeFirst()
            connection.sendPacket(PlayerMoveC2SPacket.PositionAndOnGround(data.x, data.y, data.z, true))
        }

        safeEventListener<PlayerMotionEvent> {
            if (pathTo != null || pathBack != null) it.cancel()
        }
    }

    fun SafeClientEvent.addTeleport(from: Vec3d, to: Vec3d, distance: Double = 2.0, func: () -> Unit) {
        if (pathTo != null || pathBack != null || this@TeleportManager.func != null) return
        computePath(from, to, distance)?.let { path0 ->
            pathTo = path0
        }
        computePath(to, from, distance)?.let { path1 ->
            pathBack?.addAll(path1)
        }
        this@TeleportManager.func = func
    }

}