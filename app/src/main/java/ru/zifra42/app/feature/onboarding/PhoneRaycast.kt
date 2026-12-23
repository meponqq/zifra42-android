package ru.zifra42.app.feature.onboarding

import ru.zifra42.app.core.model.ZifraPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.tan

/** Result of casting a screen tap ray against the rotated `cockpit.glb` geometry. */
sealed interface PhoneHit {
    /** Hit directly on the `Display` glass plane; normalized UVs `[0, 1]` match top-left origin. */
    data class Screen(val u: Float, val v: Float) : PhoneHit

    /** Hit on the titanium unibody bezel outside the active display area. */
    data object Body : PhoneHit

    /** Tap landed outside the 3D handset silhouette (used for story edge navigation). */
    data object Miss : PhoneHit
}

/** Semantic UI action resolved from a direct touch on the 3D phone screen. */
sealed interface PhoneScreenAction {
    data class SelectPair(val index: Int) : PhoneScreenAction
    data object ToggleBells : PhoneScreenAction
    data class SelectEiosTab(val tabIndex: Int) : PhoneScreenAction
    data class SelectPalette(val palette: ZifraPalette) : PhoneScreenAction
    data class JumpToStep(val step: Int) : PhoneScreenAction
    data object CycleDefault : PhoneScreenAction
}

private const val SCREEN_HALF_W = 0.88f
private const val SCREEN_HALF_H = 1.76f
private const val SCREEN_Z = 0.115f
private const val BODY_HALF_W = 0.98f
private const val BODY_HALF_H = 1.92f

/** Exact camera distance matching `InteractivePhoneStage` Filament projection. */
fun computeCockpitCameraZ(
    width: Float,
    height: Float,
    rotX: Float,
    rotY: Float,
    fovDeg: Double = 29.0,
): Float {
    if (width <= 0f || height <= 0f) return 8.4f
    val aspect = width.toDouble() / height.toDouble()
    val baseDistance = (max(4.26, 2.68 / aspect) / (2.0 * tan(fovDeg * PI / 360.0))).toFloat()
    return baseDistance +
        0.84f * max(0f, abs(rotX) - 0.09f) +
        0.43f * max(0f, abs(rotY) - 0.25f)
}

/**
 * Pure Kotlin analytical raycast against the `cockpit.glb` display plane (`z = 0.115`).
 * Uses the exact same YXZ Euler order (`R = Ry * Rx * Rz`) as Filament's `modelMatrix`,
 * inverted via transpose (`R^T`), with zero Android/OpenGL dependency so it runs on JVM tests.
 */
fun raycastCockpit(
    px: Float,
    py: Float,
    width: Float,
    height: Float,
    rotX: Float,
    rotY: Float,
    rotZ: Float,
    cameraZ: Float,
    fovDeg: Double = 29.0,
): PhoneHit {
    if (width <= 0f || height <= 0f) return PhoneHit.Miss
    val aspect = width / height
    val tanHalfFov = tan(fovDeg * PI / 360.0).toFloat()

    // Normalized device coordinates with +Y up.
    val ndcX = (2f * px / width) - 1f
    val ndcY = 1f - (2f * py / height)

    // World ray origin = (0, 0, cameraZ), direction = (ndcX * aspect * tanHalfFov, ndcY * tanHalfFov, -1).
    val dirWx = ndcX * aspect * tanHalfFov
    val dirWy = ndcY * tanHalfFov
    val dirWz = -1f

    // Build orthonormal R = Ry * Rx * Rz.
    val cx = cos(rotX)
    val sx = sin(rotX)
    val cy = cos(rotY)
    val sy = sin(rotY)
    val cz = cos(rotZ)
    val sz = sin(rotZ)

    val r00 = cy * cz + sy * sx * sz
    val r01 = -cy * sz + sy * sx * cz
    val r02 = sy * cx
    val r10 = cx * sz
    val r11 = cx * cz
    val r12 = -sx
    val r20 = -sy * cz + cy * sx * sz
    val r21 = sy * sz + cy * sx * cz
    val r22 = cy * cx

    // Transform origin and direction into local phone space via R^T.
    val ox = r20 * cameraZ
    val oy = r21 * cameraZ
    val oz = r22 * cameraZ

    val dx = r00 * dirWx + r10 * dirWy + r20 * dirWz
    val dy = r01 * dirWx + r11 * dirWy + r21 * dirWz
    val dz = r02 * dirWx + r12 * dirWy + r22 * dirWz

    if (abs(dz) < 1e-5f) return PhoneHit.Miss
    val t = (SCREEN_Z - oz) / dz
    if (t <= 0f) return PhoneHit.Miss

    val lx = ox + dx * t
    val ly = oy + dy * t

    return when {
        lx in -SCREEN_HALF_W..SCREEN_HALF_W && ly in -SCREEN_HALF_H..SCREEN_HALF_H -> {
            val u = ((lx + SCREEN_HALF_W) / (2f * SCREEN_HALF_W)).coerceIn(0f, 1f)
            val v = ((SCREEN_HALF_H - ly) / (2f * SCREEN_HALF_H)).coerceIn(0f, 1f)
            PhoneHit.Screen(u = u, v = v)
        }
        lx in -BODY_HALF_W..BODY_HALF_W && ly in -BODY_HALF_H..BODY_HALF_H -> PhoneHit.Body
        else -> PhoneHit.Miss
    }
}

/** Maps normalized 3D display UV coordinates `(u, v)` to a semantic onboarding action. */
fun resolveScreenAction(
    step: Int,
    u: Float,
    v: Float,
    focusedPairIndex: Int,
    showBells: Boolean,
): PhoneScreenAction {
    val x = u.coerceIn(0f, 1f) * PhoneScreenCanvas.LOGICAL_W
    val y = v.coerceIn(0f, 1f) * PhoneScreenCanvas.LOGICAL_H

    // Bottom navigation dock inside the 3D screen (steps 0, 2, 3).
    if (step != 1 && y >= 706f) {
        return when {
            x < 138f -> PhoneScreenAction.JumpToStep(0)
            x < 256f -> PhoneScreenAction.JumpToStep(2)
            else -> PhoneScreenAction.JumpToStep(3)
        }
    }

    return when (step) {
        0 -> when {
            x in 290f..332f && y in 14f..54f -> PhoneScreenAction.ToggleBells
            y in 450f..648f -> {
                val offset = if (y < 550f) 1 else 2
                PhoneScreenAction.SelectPair((focusedPairIndex + offset) % PhoneScreenCanvas.demoPairs.size)
            }
            else -> PhoneScreenAction.CycleDefault
        }
        1 -> when {
            // Dismiss/toggle when tapping the dimmed header/calendar zone above the single sheet or the close X.
            y < 204f || (x >= 326f && y in 220f..282f) ->
                if (showBells) PhoneScreenAction.ToggleBells else PhoneScreenAction.CycleDefault
            // In detail view, tapping the remind/bells row or bottom CTA button toggles the bells sheet.
            !showBells && (y in 534f..596f || y >= 654f) -> PhoneScreenAction.ToggleBells
            // In bells view, map the exact 6-bell layout (50f step + 26f big break after pair 2) to demoPairs (pairs 2..5).
            showBells && y in 342f..672f -> {
                val bellPair = when {
                    y < 392f -> 1
                    y < 442f -> 2
                    y < 468f -> 2
                    y < 518f -> 3
                    y < 568f -> 4
                    y < 618f -> 5
                    else -> 6
                }
                val idx = PhoneScreenCanvas.demoPairs.indexOfFirst { it.num == bellPair }
                    .let { if (it >= 0) it else if (bellPair <= 2) 0 else PhoneScreenCanvas.demoPairs.lastIndex }
                PhoneScreenAction.SelectPair(idx)
            }
            else -> PhoneScreenAction.CycleDefault
        }
        2 -> when {
            y in 94f..156f -> {
                val idx = ((x - 14f) / 91f).toInt().coerceIn(0, 3)
                PhoneScreenAction.SelectEiosTab(idx)
            }
            else -> PhoneScreenAction.CycleDefault
        }
        3 -> when {
            y in 376f..702f -> {
                val col = if (x >= 196f) 1 else 0
                val row = ((y - 376f) / 107f).toInt().coerceIn(0, 2)
                val idx = (row * 2 + col).coerceIn(0, ZifraPalette.entries.lastIndex)
                PhoneScreenAction.SelectPalette(ZifraPalette.entries[idx])
            }
            else -> PhoneScreenAction.CycleDefault
        }
        else -> PhoneScreenAction.CycleDefault
    }
}
