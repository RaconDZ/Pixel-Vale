package com.example.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.R
import com.example.data.Direction
import com.example.data.EnemyKind
import com.example.data.HeroClass
import com.example.data.VfxType
import com.example.game.AnimePixelEnemies
import com.example.game.EnemyBattleStance
import com.example.game.HeroBattleStance
import com.example.game.HeroMotionMode
import com.example.game.OriginalHeroAnimator
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

fun HeroClass.portraitRes(): Int = when (this) {
    HeroClass.BLADE_VANGUARD -> R.drawable.img_class_vanguard_1796373266346
    HeroClass.ARCANE_WEAVER -> R.drawable.img_class_weaver_1796373267690
    HeroClass.SPELLBLADE -> R.drawable.img_class_spellblade_1796373268791
}

object AnimeBattleArt {

    fun DrawScope.drawAnimeHero(
        center: Offset,
        unitSize: Float,
        heroBmp: ImageBitmap?,
        verticalHeroBmp: ImageBitmap? = null,
        classTier: Int,
        stance: HeroBattleStance,
        isDefending: Boolean,
        idlePhase: Float,
        alpha: Float = 1f,
        isAttackPose: Boolean = false,
        isWindupDash: Boolean = false,
        attackProgress: Float = 0f,
        hitFlashAlpha: Float = 0f,
        smearTint: Color? = null,
        race: String = "Human",
        hairStyle: String = "Flowing",
        hairColor: String = "Raven Black",
        eyeColor: String = "Emerald Green",
        faceFeature: String = "None",
        outfitStyle: String = "Adventurer Tunic"
    ) {
        val activeAttack = isAttackPose || attackProgress > 0.02f ||
            stance == HeroBattleStance.DASH_STRIKE || stance == HeroBattleStance.CAST_SPELL
        val motionMode = if (activeAttack) HeroMotionMode.RUN else HeroMotionMode.IDLE
        val isHurt = stance == HeroBattleStance.HURT && hitFlashAlpha > 0.05f
        val effectiveAttackProgress = when {
            attackProgress > 0.01f -> attackProgress
            stance == HeroBattleStance.CAST_SPELL -> 0.58f
            else -> 0f
        }

        if (alpha > 0.9f) {
            drawOval(
                color = Color(0x660D0908),
                topLeft = Offset(center.x - unitSize * 0.34f, center.y + unitSize * 0.44f),
                size = Size(unitSize * 0.68f, unitSize * 0.16f)
            )
            if (isDefending || stance == HeroBattleStance.GUARD_PARRY) {
                drawHexShieldAura(center = center, radius = unitSize * 0.58f, phase = idlePhase, color = Color(0xFF38BDF8))
            } else if (isWindupDash) {
                drawWindupChargeAura(center = center, radius = unitSize * 0.52f, phase = idlePhase)
            } else if (classTier >= 2) {
                val auraCol = if (classTier >= 3) Color(0xFFF472B6) else Color(0xFFFDE047)
                drawOval(
                    color = auraCol.copy(alpha = 0.25f + 0.15f * sin(idlePhase * 2f * PI.toFloat())),
                    topLeft = Offset(center.x - unitSize * 0.40f, center.y + unitSize * 0.36f),
                    size = Size(unitSize * 0.80f, unitSize * 0.22f),
                    style = Stroke(width = 3f)
                )
            }
        }

        with(OriginalHeroAnimator) {
            drawSegmentedHero(
                heroBmp = heroBmp,
                verticalHeroBmp = verticalHeroBmp,
                center = center,
                sizePx = unitSize * 1.25f,
                facing = Direction.RIGHT,
                motionMode = motionMode,
                stridePhase = idlePhase * 6.28f,
                timeSec = idlePhase * 2.2f,
                alpha = alpha,
                isAttackPose = activeAttack,
                isHurt = isHurt,
                attackProgress = effectiveAttackProgress,
                isWindup = isWindupDash && !activeAttack,
                colorFilter = smearTint?.let { ColorFilter.tint(it) },
                race = race,
                hairStyle = hairStyle,
                hairColor = hairColor,
                eyeColor = eyeColor,
                faceFeature = faceFeature,
                outfitStyle = outfitStyle
            )
        }

        if (hitFlashAlpha > 0.05f && heroBmp != null) {
            with(OriginalHeroAnimator) {
                drawSegmentedHero(
                    heroBmp = heroBmp,
                    verticalHeroBmp = verticalHeroBmp,
                    center = center,
                    sizePx = unitSize * 1.25f,
                    facing = Direction.RIGHT,
                    motionMode = motionMode,
                    stridePhase = idlePhase * 6.28f,
                    timeSec = idlePhase * 2.2f,
                    alpha = hitFlashAlpha.coerceIn(0f, 0.85f),
                    isAttackPose = activeAttack,
                    isHurt = isHurt,
                    attackProgress = effectiveAttackProgress,
                    isWindup = isWindupDash && !activeAttack,
                    colorFilter = ColorFilter.tint(Color.White),
                    race = race,
                    hairStyle = hairStyle,
                    hairColor = hairColor,
                    eyeColor = eyeColor,
                    faceFeature = faceFeature,
                    outfitStyle = outfitStyle
                )
            }
        }
    }

    fun DrawScope.drawAnimeEnemy(
        center: Offset,
        unitSize: Float,
        kind: EnemyKind,
        stance: EnemyBattleStance,
        isBroken: Boolean,
        idlePhase: Float,
        enemyBitmap: ImageBitmap? = null,
        alpha: Float = 1f,
        hitFlashAlpha: Float = 0f
    ) {
        val frame = when {
            isBroken -> 0
            stance == EnemyBattleStance.TELEGRAPH_CHARGE -> if ((idlePhase * 12f).toInt() % 2 == 0) 1 else 0
            idlePhase < 0.5f -> 0
            else -> 1
        }
        val bmp = enemyBitmap ?: AnimeWorldArt.enemySprite(null, kind, frame)
        val drawSz = (unitSize * 1.46f).roundToInt().coerceAtLeast(1)

        val breatheY = if (!isBroken) sin(idlePhase * 2f * PI.toFloat()) * (drawSz * 0.028f) else 0f
        val chargeTremor = if (stance == EnemyBattleStance.TELEGRAPH_CHARGE) sin(idlePhase * 20f * PI.toFloat()) * (drawSz * 0.03f) else 0f
        val brokenTilt = if (isBroken) -12f else 0f
        val hurtTilt = if (hitFlashAlpha > 0.05f) 14f * hitFlashAlpha else 0f
        val hurtSquashX = if (hitFlashAlpha > 0.05f) 1f - hitFlashAlpha * 0.11f else 1f
        val hurtStretchY = if (hitFlashAlpha > 0.05f) 1f + hitFlashAlpha * 0.09f else 1f
        val brokenOffset = if (isBroken) unitSize * 0.08f else 0f

        val enemyPivot = Offset(center.x + chargeTremor, center.y + breatheY + brokenOffset)

        if (alpha > 0.9f) {
            drawOval(
                color = Color(0x660D0908),
                topLeft = Offset(center.x - drawSz * 0.34f, center.y + drawSz * 0.36f),
                size = Size(drawSz * 0.68f, drawSz * 0.16f)
            )
            if (stance == EnemyBattleStance.TELEGRAPH_CHARGE) {
                val pulse = 0.30f + 0.30f * sin(idlePhase * 10f * PI.toFloat())
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFE11D48).copy(alpha = pulse), Color.Transparent),
                        center = enemyPivot,
                        radius = drawSz * 0.72f
                    ),
                    radius = drawSz * 0.72f,
                    center = enemyPivot
                )
            }
        }

        val ox = (enemyPivot.x - drawSz * 0.5f).roundToInt()
        val oy = (enemyPivot.y - drawSz * 0.5f).roundToInt()

        withTransform({
            if (brokenTilt != 0f) rotate(brokenTilt, pivot = enemyPivot)
            if (hurtTilt != 0f) rotate(hurtTilt, pivot = enemyPivot)
            if (hurtSquashX != 1f || hurtStretchY != 1f) {
                scale(scaleX = hurtSquashX, scaleY = hurtStretchY, pivot = enemyPivot)
            }
        }) {
            drawImage(
                image = bmp,
                dstOffset = IntOffset(ox, oy),
                dstSize = IntSize(drawSz, drawSz),
                alpha = if (isBroken) alpha * 0.85f else alpha,
                filterQuality = FilterQuality.Medium
            )
            if (hitFlashAlpha > 0.05f) {
                drawImage(
                    image = bmp,
                    dstOffset = IntOffset(ox, oy),
                    dstSize = IntSize(drawSz, drawSz),
                    alpha = hitFlashAlpha.coerceIn(0f, 0.92f),
                    colorFilter = ColorFilter.tint(Color.White),
                    filterQuality = FilterQuality.Medium
                )
            }
        }

        val moteColor = when (kind) {
            EnemyKind.THORN_TREANT -> Color(0xFF34D399)
            EnemyKind.CRYPT_SKELETON -> Color(0xFFA855F7)
            EnemyKind.SHADOW_WISP -> Color(0xFF38BDF8)
            EnemyKind.OBSIDIAN_GOLEM -> Color(0xFFF97316)
            EnemyKind.DREAD_MALAKOR -> Color(0xFFEF4444)
            else -> null
        }
        if (moteColor != null && !isBroken) {
            for (m in 0..3) {
                val mPhase = (idlePhase + m * 0.25f) % 1f
                val mx = enemyPivot.x + cos(mPhase * 2f * PI.toFloat() + m * 1.5f) * drawSz * 0.40f
                val my = enemyPivot.y + sin(mPhase * 2f * PI.toFloat() + m * 1.5f) * drawSz * 0.25f - mPhase * drawSz * 0.20f
                drawCircle(color = moteColor.copy(alpha = (1f - mPhase) * 0.35f), radius = 8f, center = Offset(mx, my))
                drawCircle(color = Color.White.copy(alpha = (1f - mPhase) * 0.8f), radius = 3f, center = Offset(mx, my))
            }
        }

        if (isBroken) {
            val starR = drawSz * 0.36f
            for (s in 0..2) {
                val ang = idlePhase * 4f * PI.toFloat() + s * (2f * PI.toFloat() / 3f)
                val sx = center.x + cos(ang) * starR
                val sy = center.y - drawSz * 0.44f + sin(ang) * (starR * 0.28f)
                drawAnimeFourPointStar(Offset(sx, sy), 9f, Color(0xFFFDE047))
            }
        }
    }

    fun DrawScope.drawTimedStrikeRing(
        enemyCenter: Offset,
        progress: Float,
        unitSize: Float
    ) {
        val targetR = unitSize * 0.40f
        val ringR = unitSize * (0.95f - progress * 0.72f).coerceAtLeast(0.18f)
        val inSweetSpot = progress in 0.50f..0.86f
        drawCircle(
            color = if (inSweetSpot) Color(0xFFFDE047) else Color(0xAA38BDF8),
            radius = targetR,
            center = enemyCenter,
            style = Stroke(width = if (inSweetSpot) 6.5f else 4f)
        )
        drawCircle(
            color = if (inSweetSpot) Color(0xFF4ADE80) else Color(0xFFFFFFFF),
            radius = ringR,
            center = enemyCenter,
            style = Stroke(width = 5f)
        )
    }

    fun DrawScope.drawParryTelegraphRing(
        heroCenter: Offset,
        progress: Float,
        unitSize: Float
    ) {
        val targetR = unitSize * 0.42f
        val ringR = unitSize * (1.02f - progress * 0.78f).coerceAtLeast(0.18f)
        val inParryWindow = progress in 0.38f..0.95f
        drawCircle(
            color = if (inParryWindow) Color(0xFFFDE047) else Color(0xBBF43F5E),
            radius = targetR,
            center = heroCenter,
            style = Stroke(width = if (inParryWindow) 6.5f else 4f)
        )
        drawCircle(
            color = if (inParryWindow) Color(0xFF38BDF8) else Color(0xFFF43F5E),
            radius = ringR,
            center = heroCenter,
            style = Stroke(width = 5f)
        )
    }

    fun DrawScope.drawAmbientAnimeMotes(phase: Float) {
        for (i in 0 until 14) {
            val seed = i * 0.37f
            val xRatio = (seed + phase * (0.25f + (i % 3) * 0.08f)) % 1f
            val yRatio = (i * 0.19f + sin(phase * 2f * PI.toFloat() + i) * 0.05f) % 1f
            val pos = Offset(size.width * xRatio, size.height * ((yRatio + 1f) % 1f))
            val color = when (i % 3) {
                0 -> Color(0x88F472B6)
                1 -> Color(0x8838BDF8)
                else -> Color(0x88F6C453)
            }
            val r = 2.8f + (i % 2) * 1.4f
            drawCircle(color = color.copy(alpha = 0.25f), radius = r * 2.2f, center = pos)
            drawCircle(color = color, radius = r, center = pos)
        }
    }

    /**
     * Painterly cel-shaded anime combat VFX: tapered slash crescents, rotating arcane rune sigils,
     * radial shockwave rings, energy burst streaks, hexagonal guard shields, and impact sparkles.
     */
    fun DrawScope.drawBattleVfx(
        vfxType: VfxType,
        progress: Float,
        heroCenter: Offset,
        enemyCenter: Offset
    ) {
        if (vfxType == VfxType.NONE || progress <= 0f || progress >= 1f) return
        val alpha = (1f - progress * progress).coerceIn(0f, 1f)

        when (vfxType) {
            VfxType.SWORD_SLASH -> {
                drawShockwaveRing(enemyCenter, progress, Color(0xFF38BDF8), maxRadius = 115f, alpha = alpha)
                drawAnimeSlashArc(enemyCenter, progress, Color(0xFF38BDF8), Color.White, reverse = false, radius = 92f)
                drawRadialBurstStreaks(enemyCenter, progress, Color(0xFFFDE047), count = 10, maxDist = 110f, alpha = alpha)
            }

            VfxType.FIRE_BURST -> {
                drawShockwaveRing(enemyCenter, progress, Color(0xFFF97316), maxRadius = 132f, alpha = alpha)
                drawShockwaveRing(enemyCenter, (progress * 1.2f).coerceAtMost(1f), Color(0xFFFDE047), maxRadius = 92f, alpha = alpha)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = alpha * 0.9f), Color(0xFFF97316).copy(alpha = alpha * 0.55f), Color.Transparent),
                        center = enemyCenter,
                        radius = 48f + progress * 76f
                    ),
                    radius = 48f + progress * 76f,
                    center = enemyCenter
                )
                drawRadialBurstStreaks(enemyCenter, progress, Color(0xFFF97316), count = 14, maxDist = 128f, alpha = alpha)
            }

            VfxType.ARCANE_NOVA -> {
                drawMagicSigil(enemyCenter, progress, Color(0xFFA855F7), Color(0xFF38BDF8), radius = 84f + progress * 34f, alpha = alpha)
                drawShockwaveRing(enemyCenter, progress, Color(0xFF38BDF8), maxRadius = 130f, alpha = alpha)
                drawRadialBurstStreaks(enemyCenter, progress, Color(0xFF7DD3FC), count = 12, maxDist = 120f, alpha = alpha)
            }

            VfxType.HOLY_LIGHT -> {
                val beamW = 92f * (1.15f - progress * 0.45f)
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Color(0xFFF6C453).copy(alpha = alpha * 0.55f), Color.White.copy(alpha = alpha * 0.9f), Color(0xFFF6C453).copy(alpha = alpha * 0.55f), Color.Transparent),
                        startX = heroCenter.x - beamW,
                        endX = heroCenter.x + beamW
                    ),
                    topLeft = Offset(heroCenter.x - beamW, 0f),
                    size = Size(beamW * 2f, heroCenter.y + 52f)
                )
                drawMagicSigil(heroCenter, progress, Color(0xFFFDE047), Color.White, radius = 64f + progress * 24f, alpha = alpha)
                drawRadialBurstStreaks(heroCenter, progress, Color(0xFFF472B6), count = 10, maxDist = 96f, alpha = alpha)
            }

            VfxType.ECLIPSE_CLEAVE -> {
                drawShockwaveRing(enemyCenter, progress, Color(0xFFA855F7), maxRadius = 136f, alpha = alpha)
                drawAnimeSlashArc(enemyCenter, progress, Color(0xFFA855F7), Color.White, reverse = false, radius = 104f)
                drawAnimeSlashArc(enemyCenter, progress, Color(0xFFF43F5E), Color(0xFFFDE047), reverse = true, radius = 104f)
                drawRadialBurstStreaks(enemyCenter, progress, Color(0xFFF6C453), count = 14, maxDist = 130f, alpha = alpha)
            }

            VfxType.BURST_FINISHER -> {
                drawMagicSigil(enemyCenter, progress, Color(0xFFF6C453), Color(0xFFA855F7), radius = 100f + progress * 45f, alpha = alpha)
                drawShockwaveRing(enemyCenter, progress, Color(0xFFFDE047), maxRadius = 158f, alpha = alpha)
                drawAnimeSlashArc(enemyCenter, progress, Color(0xFFF6C453), Color.White, reverse = false, radius = 118f)
                drawAnimeSlashArc(enemyCenter, progress, Color(0xFF38BDF8), Color(0xFFF472B6), reverse = true, radius = 118f)
                drawRadialBurstStreaks(enemyCenter, progress, Color(0xFFFDE047), count = 18, maxDist = 152f, alpha = alpha)
            }

            VfxType.PARRY_COUNTER -> {
                drawHexShieldAura(heroCenter, radius = 78f + progress * 22f, phase = progress, color = Color(0xFFFDE047), alphaOverride = alpha)
                drawShockwaveRing(enemyCenter, progress, Color(0xFFFDE047), maxRadius = 120f, alpha = alpha)
                drawAnimeSlashArc(enemyCenter, progress, Color(0xFFF6C453), Color.White, reverse = false, radius = 98f)
                drawRadialBurstStreaks(heroCenter, progress, Color(0xFFFDE047), count = 12, maxDist = 95f, alpha = alpha)
            }

            VfxType.GUARD_BARRIER -> {
                drawHexShieldAura(heroCenter, radius = 72f + progress * 24f, phase = progress, color = Color(0xFF38BDF8), alphaOverride = alpha)
            }

            VfxType.ENEMY_STRIKE -> {
                drawShockwaveRing(heroCenter, progress, Color(0xFFF43F5E), maxRadius = 108f, alpha = alpha)
                drawAnimeSlashArc(heroCenter, progress, Color(0xFFF43F5E), Color.White, reverse = true, radius = 88f)
                drawRadialBurstStreaks(heroCenter, progress, Color(0xFFF43F5E), count = 10, maxDist = 98f, alpha = alpha)
            }

            VfxType.ENEMY_BREATH -> {
                drawShockwaveRing(heroCenter, progress, Color(0xFFE11D48), maxRadius = 135f, alpha = alpha)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFDE047).copy(alpha = alpha * 0.85f), Color(0xFFE11D48).copy(alpha = alpha * 0.55f), Color.Transparent),
                        center = heroCenter,
                        radius = 42f + progress * 82f
                    ),
                    radius = 42f + progress * 82f,
                    center = heroCenter
                )
                drawRadialBurstStreaks(heroCenter, progress, Color(0xFFF43F5E), count = 14, maxDist = 125f, alpha = alpha)
            }

            VfxType.NONE -> Unit
        }
    }

    private fun DrawScope.drawWindupChargeAura(center: Offset, radius: Float, phase: Float) {
        val p = (phase * 2f * PI.toFloat())
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x4438BDF8), Color(0x22FDE047), Color.Transparent),
                center = center,
                radius = radius * 1.15f
            ),
            radius = radius * 1.15f,
            center = center
        )
        for (i in 0 until 6) {
            val t = (phase * 2f + i / 6f) % 1f
            val ang = p + i * (PI.toFloat() / 3f)
            val rx = center.x + cos(ang) * radius * (1f - t * 0.45f)
            val ry = center.y + radius * 0.35f - t * radius * 0.95f
            drawCircle(
                color = Color(0xFFFDE047).copy(alpha = (1f - t) * 0.85f),
                radius = 4.2f,
                center = Offset(rx, ry)
            )
        }
    }

    private fun DrawScope.drawHexShieldAura(
        center: Offset,
        radius: Float,
        phase: Float,
        color: Color,
        alphaOverride: Float? = null
    ) {
        val alpha = alphaOverride ?: (0.55f + 0.25f * sin(phase * 4f * PI.toFloat()))
        val path = Path()
        for (i in 0 until 6) {
            val ang = i * (PI.toFloat() / 3f) - PI.toFloat() / 6f
            val pt = Offset(center.x + cos(ang) * radius, center.y + sin(ang) * radius)
            if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
        }
        path.close()
        drawPath(path = path, color = color.copy(alpha = alpha * 0.22f))
        drawPath(path = path, color = color.copy(alpha = alpha), style = Stroke(width = 4.5f))
    }

    private fun DrawScope.drawAnimeSlashArc(
        center: Offset,
        progress: Float,
        outer: Color,
        core: Color,
        reverse: Boolean,
        radius: Float
    ) {
        val alpha = (1f - progress * progress).coerceIn(0f, 1f)
        val sweep = (progress * 1.45f).coerceIn(0.05f, 1f)
        val dir = if (reverse) -1f else 1f
        val start = Offset(center.x - radius * 0.95f * dir, center.y - radius * 0.72f)
        val end = Offset(center.x + radius * 0.95f * dir, center.y + radius * 0.72f)
        val ctrl = Offset(center.x + radius * 0.52f * dir, center.y - radius * 0.58f)

        val currentEnd = Offset(
            x = start.x + (end.x - start.x) * sweep,
            y = start.y + (end.y - start.y) * sweep
        )
        val arcPath = Path().apply {
            moveTo(start.x, start.y)
            quadraticTo(ctrl.x, ctrl.y, currentEnd.x, currentEnd.y)
        }
        drawPath(
            path = arcPath,
            color = outer.copy(alpha = alpha * 0.45f),
            style = Stroke(width = 24f * (1f - progress * 0.45f), cap = StrokeCap.Round)
        )
        drawPath(
            path = arcPath,
            color = outer.copy(alpha = alpha * 0.92f),
            style = Stroke(width = 12f * (1f - progress * 0.45f), cap = StrokeCap.Round)
        )
        drawPath(
            path = arcPath,
            color = core.copy(alpha = alpha),
            style = Stroke(width = 5f * (1f - progress * 0.45f), cap = StrokeCap.Round)
        )
    }

    private fun DrawScope.drawMagicSigil(
        center: Offset,
        progress: Float,
        primary: Color,
        secondary: Color,
        radius: Float,
        alpha: Float
    ) {
        val rot = progress * 1.6f * PI.toFloat()
        drawCircle(
            color = primary.copy(alpha = alpha * 0.75f),
            radius = radius,
            center = center,
            style = Stroke(width = 4f)
        )
        drawCircle(
            color = secondary.copy(alpha = alpha * 0.65f),
            radius = radius * 0.70f,
            center = center,
            style = Stroke(width = 2.5f)
        )
        // Twin overlapping rotating triangles forming a 6-point arcane hexagram
        for (tri in 0..1) {
            val path = Path()
            for (v in 0..2) {
                val ang = rot + tri * (PI.toFloat() / 3f) + v * (2f * PI.toFloat() / 3f)
                val pt = Offset(center.x + cos(ang) * radius * 0.94f, center.y + sin(ang) * radius * 0.94f)
                if (v == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
            }
            path.close()
            drawPath(
                path = path,
                color = (if (tri == 0) primary else secondary).copy(alpha = alpha * 0.8f),
                style = Stroke(width = 2.8f)
            )
        }
    }

    private fun DrawScope.drawShockwaveRing(
        center: Offset,
        progress: Float,
        color: Color,
        maxRadius: Float,
        alpha: Float
    ) {
        val r = 18f + progress * maxRadius
        drawCircle(
            color = color.copy(alpha = alpha * 0.55f),
            radius = r,
            center = center,
            style = Stroke(width = (8f * (1f - progress)).coerceAtLeast(1.5f))
        )
    }

    private fun DrawScope.drawRadialBurstStreaks(
        center: Offset,
        progress: Float,
        color: Color,
        count: Int,
        maxDist: Float,
        alpha: Float
    ) {
        val inner = 14f + progress * maxDist * 0.52f
        val outer = inner + (24f * (1f - progress * 0.55f)).coerceAtLeast(6f)
        for (i in 0 until count) {
            val angle = i * (2f * PI.toFloat() / count) + progress * 0.4f
            val p1 = Offset(center.x + cos(angle) * inner, center.y + sin(angle) * inner)
            val p2 = Offset(center.x + cos(angle) * outer, center.y + sin(angle) * outer)
            drawLine(
                color = color.copy(alpha = alpha * 0.85f),
                start = p1,
                end = p2,
                strokeWidth = 4.2f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White.copy(alpha = alpha),
                start = p1,
                end = p2,
                strokeWidth = 1.8f,
                cap = StrokeCap.Round
            )
        }
    }

    private fun DrawScope.drawAnimeFourPointStar(center: Offset, radius: Float, color: Color) {
        val inner = radius * 0.32f
        val path = Path().apply {
            moveTo(center.x, center.y - radius)
            lineTo(center.x + inner, center.y - inner)
            lineTo(center.x + radius, center.y)
            lineTo(center.x + inner, center.y + inner)
            lineTo(center.x, center.y + radius)
            lineTo(center.x - inner, center.y + inner)
            lineTo(center.x - radius, center.y)
            lineTo(center.x - inner, center.y - inner)
            close()
        }
        drawPath(path = path, color = color)
    }
}
