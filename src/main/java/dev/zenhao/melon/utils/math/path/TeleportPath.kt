package dev.zenhao.melon.utils.math.path

import dev.zenhao.melon.utils.extension.sq
import dev.zenhao.melon.utils.math.path.CustomPathFinder.Companion.canPassThrow
import dev.zenhao.melon.utils.math.path.CustomPathFinder.Companion.checkPositionValidity
import melon.system.event.SafeClientEvent
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.MathHelper
import net.minecraft.util.math.Vec3d
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.max
import kotlin.math.min

object TeleportPath {
    fun SafeClientEvent.computePath(from: Vec3d, to: Vec3d, distance: Double = 2.0): CopyOnWriteArrayList<Vec3d>? {
        var topFrom = from
        if (!canPassThrow(BlockPos.ofFloored(topFrom))) {
            topFrom = CustomPathFinder.addVector(topFrom, 0.0, 1.0, 0.0)
        }

        val pathfinder = CustomPathFinder(topFrom, to)
        with(pathfinder) { compute() }

        var lastLoc: Vec3d? = null
        var lastDashLoc: Vec3d? = null
        val path = CopyOnWriteArrayList<Vec3d>()
        val pathFinderPath = pathfinder.path()
        if (pathFinderPath.isEmpty()) return null
        runCatching {
            for ((i, pathElm) in pathFinderPath.withIndex()) {
                if (pathElm == null) continue
                if (i == 0 || i == pathFinderPath.size - 1) {
                    if (lastLoc != null) {
                        path.add(CustomPathFinder.addVector(lastLoc!!, 0.5, 0.0, 0.5))
                    }
                    path.add(CustomPathFinder.addVector(pathElm, 0.5, 0.0, 0.5))
                    lastDashLoc = pathElm
                } else {
                    val lastLoc0 = lastLoc ?: continue
                    var lastDashLoc0 = lastDashLoc ?: continue
                    var canContinue = true
                    val dashDistance = 5.0
                    if (CustomPathFinder.squareDistanceTo(pathElm, lastDashLoc0) > dashDistance * dashDistance) {
                        canContinue = false
                    } else {
                        val smallX = min(lastDashLoc0.getX(), pathElm.getX())
                        val smallY = min(lastDashLoc0.getY(), pathElm.getY())
                        val smallZ = min(lastDashLoc0.getZ(), pathElm.getZ())
                        val bigX = max(lastDashLoc0.getX(), pathElm.getX())
                        val bigY = max(lastDashLoc0.getY(), pathElm.getY())
                        val bigZ = max(lastDashLoc0.getZ(), pathElm.getZ())
                        cordsLoop@ for (x in smallX.toInt()..bigX.toInt()) {
                            for (y in smallY.toInt()..bigY.toInt()) {
                                for (z in smallZ.toInt()..bigZ.toInt()) {
                                    if (!checkPositionValidity(x, y, z)) {
                                        canContinue = false
                                        break@cordsLoop
                                    }
                                }
                            }
                        }
                    }
                    if (!canContinue) {
                        lastLoc0.let {
                            runCatching { path.add(CustomPathFinder.addVector(it, 0.5, 0.0, 0.5)) }
                            lastDashLoc0 = it
                        }
                    }
                }
                lastLoc = pathElm
            }
        }

        return simplifyPath(path, distance)
    }

    /**
     * Simplify ur path with blink distance
     */
    private fun simplifyPath(path: CopyOnWriteArrayList<Vec3d>?, blinkDistance: Double): CopyOnWriteArrayList<Vec3d>? {
        if (path == null) return null

        val finalPath = mutableListOf<Vec3d>()
        var finalNode = path.first()

        var index = 0
        var flag = false

        while (true) {
            if (index < path.size) {
                val node = path[index]

                val xDist = finalNode.x - node.x
                val yDist = finalNode.y - node.y
                val zDist = finalNode.z - node.z

                if (MathHelper.squaredMagnitude(xDist, yDist, zDist) > blinkDistance.sq) {
                    flag = true
                }

                if (flag) {
                    index--

                    finalPath.add(path[index])
                    finalNode = path[index]

                    flag = false
                }

                ++index
            } else {
                finalPath.add(path[index - 1])
                return CopyOnWriteArrayList(finalPath)
            }
        }
    }

}
