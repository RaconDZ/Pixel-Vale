package com.example.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.ImageBitmap
import com.example.R
import com.example.data.EnemyKind
import com.example.data.HeroClass
import com.example.data.VfxType
import com.example.data.WeaponStyle
import com.example.game.AnimePixelBuilder
import com.example.game.AnimePixelEnemies
import com.example.game.EnemyBattleStance
import com.example.game.HeroBattleStance
import kotlin.math.PI
import kotlin.math.abs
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
        center: Offset, unitSize: Float, heroClass: HeroClass, weaponStyle: WeaponStyle,
        classTier: Int, stance: HeroBattleStance, isDefending: Boolean, idlePhase: Float,
        alpha: Float = 1f, isAttackPose: Boolean = false, isWindupDash: Boolean = false,
        hitFlashAlpha: Float = 0f,
        classSprite: ImageBitmap? = null,
        gender: String = "Male",
        hairStyle: String = "Flow",
        hairColor: String = "Black",
        eyeColor: String = "Green"
    ) {
        val isHurt = stance == HeroBattleStance.HURT && hitFlashAlpha > 0.05f
        // A short blink beat replaces the previous long idle2 interval.
        val isBlinkFrame = idlePhase in 0.44f..0.50f
        val pose = when {
            isHurt -> "hurt"
            isDefending || stance == HeroBattleStance.GUARD_PARRY -> "defend"
            isAttackPose -> "attack"
            isWindupDash -> "run"
            else -> if (isBlinkFrame) "idle2" else "idle"
        }
        val frameCount = if (pose == "run") 6 else 4
        // idlePhase loops every 2.2 seconds: these clocks produce 8 fps action
        // frames and 12 fps run frames instead of the old slow, almost static cycle.
        val framesPerSecond = if (pose == "run") 12f else 8f
        val frame = (idlePhase * 2.2f * framesPerSecond).toInt() % frameCount
        // Keep the authored class illustration as the source of truth. Procedural
        // pixel sprites are a fallback only when no class artwork is available.
        val useClassSprite = gender.equals("Male", ignoreCase = true) && classSprite != null
        val useVanguardAtlas = useClassSprite && heroClass == HeroClass.BLADE_VANGUARD
        val atlasRow = when {
            isHurt || isDefending || stance == HeroBattleStance.GUARD_PARRY -> 0
            isAttackPose -> 3
            isWindupDash -> 2
            else -> 0
        }
        val atlasFrame = if (useVanguardAtlas) AnimeWorldArt.vanguardAnimationFrame(atlasRow, frame.coerceIn(0, 3)) else null
        // Original illustrated class art remains the fallback; never replace it with blocky procedural art.
        val sprite = atlasFrame ?: if (useClassSprite) classSprite!! else AnimePixelBuilder.battleHeroSprite(
            pose, heroClass, classTier, weaponStyle, frame, gender, hairStyle, hairColor, eyeColor
        )
        if (alpha > 0.9f) {
            drawOval(Color(0x660D0908), Offset(center.x - unitSize * 0.32f, center.y + unitSize * 0.38f),
                Size(unitSize * 0.64f, unitSize * 0.16f))
            if (isDefending || stance == HeroBattleStance.GUARD_PARRY) {
                drawCircle(Color(0x4438BDF8), unitSize * 0.58f, center)
            }
        }
        val drawHeight = (unitSize * 1.25f).coerceAtLeast(16f)
        val drawWidth = drawHeight * sprite.width.toFloat() / sprite.height.toFloat()
        val dstOffset = IntOffset((center.x - drawWidth * 0.5f).roundToInt(), (center.y - drawHeight * 0.5f).roundToInt())
        val dstSize = IntSize(drawWidth.roundToInt().coerceAtLeast(1), drawHeight.roundToInt().coerceAtLeast(1))
        // Animate the complete class illustration as a single layer; no detached limbs.
        val phase = idlePhase * 2f * PI.toFloat()
        val bodyBob = when {
            isHurt -> 0f
            isAttackPose -> -unitSize * 0.045f
            isWindupDash -> -unitSize * 0.025f
            else -> sin(phase) * unitSize * 0.012f
        }
        // Never wobble/tilt the full illustrated class sprite. Keep that artwork
        // stable until genuine frame sheets are connected to its animation states.
        val bodyTilt = if (useClassSprite) 0f else when {
            isHurt -> -7f * hitFlashAlpha.coerceIn(0f, 1f)
            isDefending || stance == HeroBattleStance.GUARD_PARRY -> -3f
            isAttackPose -> 5f
            isWindupDash -> 3f
            else -> sin(phase) * 0.8f
        }
        val bodyScaleX = if (!useClassSprite && isAttackPose) 1.045f else 1f
        val bodyScaleY = if (useClassSprite) 1f else when {
            isHurt -> 0.97f
            isAttackPose -> 0.96f
            else -> 1f + sin(phase) * 0.008f
        }
        val bodyPivot = Offset(center.x, center.y + unitSize * 0.20f)
        withTransform({
            translate(left = if (!useClassSprite && isAttackPose) unitSize * 0.075f else 0f, top = if (useClassSprite) 0f else bodyBob)
            rotate(bodyTilt, pivot = bodyPivot)
            scale(scaleX = bodyScaleX, scaleY = bodyScaleY, pivot = bodyPivot)
        }) {
            drawImage(image = sprite, dstOffset = dstOffset, dstSize = dstSize, alpha = alpha, filterQuality = FilterQuality.None)
            if (hitFlashAlpha > 0.05f) {
                drawImage(
                    image = sprite, dstOffset = dstOffset, dstSize = dstSize,
                    alpha = hitFlashAlpha.coerceIn(0f, 0.85f),
                    colorFilter = ColorFilter.tint(Color.White), filterQuality = FilterQuality.None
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
        alpha: Float = 1f,
        hitFlashAlpha: Float = 0f
    ) {
        val frame = when {
            isBroken -> 0
            stance == EnemyBattleStance.TELEGRAPH_CHARGE -> if ((idlePhase * 12f).toInt() % 2 == 0) 1 else 0
            idlePhase < 0.5f -> 0
            else -> 1
        }
        val bmp = AnimePixelEnemies.enemySprite(kind, frame)
        val drawSz = (unitSize * 1.35f).roundToInt().coerceAtLeast(1)

        // Dynamic breathing heave and charge crouch
        val breatheY = if (!isBroken) sin(idlePhase * 2f * PI.toFloat()) * (drawSz * 0.028f) else 0f
        val chargeTremor = if (stance == EnemyBattleStance.TELEGRAPH_CHARGE) sin(idlePhase * 20f * PI.toFloat()) * (drawSz * 0.03f) else 0f
        val brokenTilt = if (isBroken) -12f else 0f
        val hurtTilt = if (hitFlashAlpha > 0.05f) 14f * hitFlashAlpha else 0f
        val brokenOffset = if (isBroken) unitSize * 0.08f else 0f

        val enemyPivot = Offset(center.x + chargeTremor, center.y + breatheY + brokenOffset)

        if (alpha > 0.9f) {
            drawOval(
                color = Color(0x660D0908),
                topLeft = Offset(center.x - drawSz * 0.32f, center.y + drawSz * 0.38f),
                size = Size(drawSz * 0.64f, drawSz * 0.16f)
            )
            if (stance == EnemyBattleStance.TELEGRAPH_CHARGE) {
                val pulse = 0.30f + 0.30f * sin(idlePhase * 10f * PI.toFloat())
                drawCircle(
                    color = Color(0xFFE11D48).copy(alpha = pulse),
                    radius = drawSz * 0.62f,
                    center = enemyPivot
                )
            }
        }

        val ox = (enemyPivot.x - drawSz * 0.5f).roundToInt()
        val oy = (enemyPivot.y - drawSz * 0.5f).roundToInt()

        withTransform({
            if (brokenTilt != 0f) rotate(brokenTilt, pivot = enemyPivot)
            if (hurtTilt != 0f) rotate(hurtTilt, pivot = enemyPivot)
        }) {
            drawImage(
                image = bmp,
                dstOffset = IntOffset(ox, oy),
                dstSize = IntSize(drawSz, drawSz),
                alpha = if (isBroken) alpha * 0.85f else alpha,
                filterQuality = FilterQuality.None
            )
            if (hitFlashAlpha > 0.05f) {
                drawImage(
                    image = bmp,
                    dstOffset = IntOffset(ox, oy),
                    dstSize = IntSize(drawSz, drawSz),
                    alpha = hitFlashAlpha.coerceIn(0f, 0.92f),
                    colorFilter = ColorFilter.tint(Color.White),
                    filterQuality = FilterQuality.None
                )
            }
        }

        // Ambient unique elemental monster aura motes
        val moteColor = when (kind) {
            EnemyKind.THORN_TREANT -> Color(0xFF34D399)
            EnemyKind.CRYPT_SKELETON -> Color(0xFFA855F7)
            EnemyKind.SHADOW_WISP -> Color(0xFF38BDF8)
            EnemyKind.OBSIDIAN_GOLEM -> Color(0xFFF97316)
            EnemyKind.DREAD_MALAKOR -> Color(0xFFEF4444)
            else -> null
        }
        if (moteColor != null && !isBroken) {
            for (m in 0..2) {
                val mPhase = (idlePhase + m * 0.33f) % 1f
                val mx = enemyPivot.x + cos(mPhase * 2f * PI.toFloat() + m) * drawSz * 0.38f
                val my = enemyPivot.y + sin(mPhase * 2f * PI.toFloat() + m) * drawSz * 0.28f - mPhase * drawSz * 0.15f
                drawCircle(color = moteColor.copy(alpha = (1f - mPhase) * 0.75f), radius = 3.5f, center = Offset(mx, my))
            }
        }

        // Orbiting stun stars over broken enemy
        if (isBroken) {
            val starR = drawSz * 0.36f
            for (s in 0..2) {
                val ang = idlePhase * 4f * PI.toFloat() + s * (2f * PI.toFloat() / 3f)
                val sx = center.x + cos(ang) * starR
                val sy = center.y - drawSz * 0.44f + sin(ang) * (starR * 0.28f)
                drawPixelBlock(Offset(sx, sy), 10f, Color(0xFFFDE047))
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
        // Fixed golden target zone ring
        drawCircle(
            color = if (inSweetSpot) Color(0xFFFDE047) else Color(0xAA38BDF8),
            radius = targetR,
            center = enemyCenter,
            style = Stroke(width = if (inSweetSpot) 6f else 4f)
        )
        // Converging timing ring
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
            val xRatio = ((seed + phase * (0.25f + (i % 3) * 0.08f)) % 1f)
            val yRatio = ((i * 0.19f + sin(phase * 2f * PI.toFloat() + i) * 0.05f) % 1f)
            val pos = Offset(size.width * xRatio, size.height * ((yRatio + 1f) % 1f))
            val color = when (i % 3) {
                0 -> Color(0x88F472B6)
                1 -> Color(0x8838BDF8)
                else -> Color(0x88F6C453)
            }
            val px = 4f + (i % 2) * 2f
            drawRect(color = color, topLeft = pos, size = Size(px, px))
        }
    }

    /**
     * Crisp retro-anime pixel-art special effects (pixel slash arcs, pixel fireballs,
     * pixel arcane rune grids, pixel holy beams, parry sparks, and Burst finisher explosions).
     */
    fun DrawScope.drawBattleVfx(
        vfxType: VfxType,
        progress: Float,
        heroCenter: Offset,
        enemyCenter: Offset,
        heroClass: HeroClass = HeroClass.BLADE_VANGUARD
    ) {
        if (vfxType == VfxType.NONE || progress <= 0f || progress >= 1f) return
        val alpha = (1f - progress).coerceIn(0f, 1f)
        val px = 7f

        // A readable impact beat anchors every hit before the smaller pixel particles spread.
        val impactCenter = if (vfxType == VfxType.GUARD_BARRIER || vfxType == VfxType.HOLY_LIGHT ||
            vfxType == VfxType.PARRY_COUNTER) heroCenter else enemyCenter
        val classSlashColor = when (heroClass) {
            HeroClass.BLADE_VANGUARD -> Color(0xFFF6C453)
            HeroClass.SPELLBLADE -> Color(0xFF38BDF8)
            HeroClass.ARCANE_WEAVER -> Color(0xFFA855F7)
        }
        val impactColor = when (vfxType) {
            VfxType.SWORD_SLASH -> classSlashColor
            VfxType.FIRE_BURST, VfxType.ENEMY_BREATH, VfxType.ENEMY_STRIKE -> Color(0xFFF97316)
            VfxType.ARCANE_NOVA -> Color(0xFFA855F7)
            VfxType.HOLY_LIGHT, VfxType.PARRY_COUNTER -> Color(0xFFFDE047)
            VfxType.GUARD_BARRIER -> Color(0xFF38BDF8)
            VfxType.ECLIPSE_CLEAVE -> Color(0xFFDB2777)
            else -> Color(0xFF7DD3FC)
        }
        if (vfxType != VfxType.NONE) {
            val ringRadius = 16f + progress * 74f
            drawCircle(
                color = impactColor.copy(alpha = alpha * 0.78f),
                radius = ringRadius,
                center = impactCenter,
                style = Stroke(width = (8f * (1f - progress)).coerceAtLeast(1.5f))
            )
            if (progress < 0.16f) {
                drawCircle(
                    color = Color.White.copy(alpha = (1f - progress / 0.16f) * 0.62f),
                    radius = 10f + progress * 24f,
                    center = impactCenter
                )
            }
        }

        when (vfxType) {
            VfxType.SWORD_SLASH -> {
                // The basic strike now carries the equipped class identity instead of a
                // one-color generic slash: gold Vanguard, cyan Spellblade, violet Weaver.
                drawPixelSlash(enemyCenter, progress, classSlashColor, Color.White, px, alpha, reverse = false)
                drawPixelSlash(
                    enemyCenter, (progress + 0.08f).coerceAtMost(0.99f),
                    classSlashColor.copy(alpha = 0.72f), Color.White, px * 0.62f, alpha * 0.78f,
                    reverse = true
                )
                drawPixelSparks(enemyCenter, progress, classSlashColor, 12, px, alpha)
            }

            VfxType.FIRE_BURST -> {
                val r = 20f + progress * 75f
                for (i in 0 until 14) {
                    val ang = i * (2f * PI.toFloat() / 14f) + progress * 2f
                    val pos = Offset(enemyCenter.x + cos(ang) * r * (0.4f + (i % 3) * 0.25f), enemyCenter.y + sin(ang) * r * (0.4f + (i % 3) * 0.25f))
                    val c = when (i % 3) {
                        0 -> Color.White
                        1 -> Color(0xFFFDE047)
                        else -> Color(0xFFF97316)
                    }
                    drawPixelBlock(pos, px * 2.2f, c.copy(alpha = alpha))
                }
                drawPixelSparks(enemyCenter, progress, Color(0xFFF43F5E), 12, px, alpha)
            }

            VfxType.ARCANE_NOVA -> {
                val r = 28f + progress * 72f
                for (i in 0 until 12) {
                    val ang = i * (2f * PI.toFloat() / 12f) + progress * 3.5f
                    val p1 = Offset(enemyCenter.x + cos(ang) * r, enemyCenter.y + sin(ang) * r)
                    val p2 = Offset(enemyCenter.x + cos(-ang) * r * 0.55f, enemyCenter.y + sin(-ang) * r * 0.55f)
                    drawPixelBlock(p1, px * 1.6f, Color(0xFFA855F7).copy(alpha = alpha))
                    drawPixelBlock(p2, px * 1.3f, Color(0xFF38BDF8).copy(alpha = alpha))
                }
                drawPixelSparks(enemyCenter, progress, Color(0xFF7DD3FC), 12, px, alpha)
            }

            VfxType.HOLY_LIGHT -> {
                val w = px * 7f * (1.2f - progress * 0.4f)
                val step = px * 2.2f
                var y = 0f
                while (y < heroCenter.y + 36f) {
                    drawRect(
                        color = Color(0xFFF6C453).copy(alpha = alpha * 0.7f),
                        topLeft = Offset(heroCenter.x - w * 0.5f, y),
                        size = Size(w, px * 1.6f)
                    )
                    drawRect(
                        color = Color.White.copy(alpha = alpha),
                        topLeft = Offset(heroCenter.x - w * 0.22f, y),
                        size = Size(w * 0.44f, px * 1.6f)
                    )
                    y += step
                }
                drawPixelSparks(heroCenter, progress, Color(0xFFF472B6), 10, px, alpha)
            }

            VfxType.ECLIPSE_CLEAVE -> {
                drawPixelSlash(enemyCenter, progress, Color(0xFFA855F7), Color.White, px * 1.15f, alpha, reverse = false)
                drawPixelSlash(enemyCenter, progress, Color(0xFFF43F5E), Color(0xFFFDE047), px * 1.15f, alpha, reverse = true)
                drawPixelSparks(enemyCenter, progress, Color(0xFFF6C453), 14, px, alpha)
            }

            VfxType.BURST_FINISHER -> {
                drawPixelSlash(enemyCenter, progress, Color(0xFFF6C453), Color.White, px * 1.35f, alpha, reverse = false)
                drawPixelSlash(enemyCenter, progress, Color(0xFFA855F7), Color(0xFF38BDF8), px * 1.35f, alpha, reverse = true)
                drawPixelSparks(enemyCenter, progress, Color(0xFFFDE047), 18, px * 1.2f, alpha)
                val r = 24f + progress * 92f
                for (i in 0 until 16) {
                    val ang = i * (2f * PI.toFloat() / 16f) + progress * 4f
                    drawPixelBlock(
                        Offset(enemyCenter.x + cos(ang) * r, enemyCenter.y + sin(ang) * r),
                        px * 1.8f,
                        if (i % 2 == 0) Color(0xFFFDE047).copy(alpha = alpha) else Color(0xFFF472B6).copy(alpha = alpha)
                    )
                }
            }

            VfxType.PARRY_COUNTER -> {
                val shieldR = 46f + progress * 20f
                for (i in 0 until 10) {
                    val ang = i * (2f * PI.toFloat() / 10f)
                    drawPixelBlock(
                        Offset(heroCenter.x + cos(ang) * shieldR, heroCenter.y + sin(ang) * shieldR),
                        px * 1.4f,
                        Color(0xFFFDE047).copy(alpha = alpha)
                    )
                }
                drawPixelSparks(heroCenter, progress, Color(0xFFFDE047), 12, px, alpha)
                drawPixelSlash(enemyCenter, progress, Color(0xFFF6C453), Color.White, px * 1.1f, alpha, reverse = false)
            }

            VfxType.GUARD_BARRIER -> {
                val r = 52f + progress * 24f
                for (i in 0 until 12) {
                    val ang = i * (2f * PI.toFloat() / 12f)
                    drawPixelBlock(Offset(heroCenter.x + cos(ang) * r, heroCenter.y + sin(ang) * r), px * 1.5f, Color(0xFF38BDF8).copy(alpha = alpha))
                }
            }

            VfxType.ENEMY_STRIKE -> {
                drawPixelSlash(heroCenter, progress, Color(0xFFF43F5E), Color.White, px, alpha, reverse = true)
                drawPixelSparks(heroCenter, progress, Color(0xFFF43F5E), 8, px, alpha)
            }

            VfxType.ENEMY_BREATH -> {
                val r = 24f + progress * 76f
                for (i in 0 until 12) {
                    val ang = i * (2f * PI.toFloat() / 12f) - progress * 2.5f
                    drawPixelBlock(
                        Offset(heroCenter.x + cos(ang) * r * 0.7f, heroCenter.y + sin(ang) * r * 0.7f),
                        px * 2.0f,
                        if (i % 2 == 0) Color(0xFFE11D48).copy(alpha = alpha) else Color(0xFFFDE047).copy(alpha = alpha)
                    )
                }
                drawPixelSparks(heroCenter, progress, Color(0xFFF43F5E), 12, px, alpha)
            }

            VfxType.NONE -> Unit
        }
    }

    private fun DrawScope.drawPixelSlash(
        center: Offset,
        progress: Float,
        outer: Color,
        core: Color,
        px: Float,
        alpha: Float,
        reverse: Boolean
    ) {
        val steps = 12
        val maxIdx = ((progress * 1.35f).coerceAtMost(1f) * steps).toInt()
        val dir = if (reverse) -1f else 1f
        for (i in 0..maxIdx) {
            val t = i / steps.toFloat() - 0.5f
            val x = center.x + t * 120f * dir
            val y = center.y + t * 96f - sin((t + 0.5f) * PI.toFloat()) * 24f
            drawPixelBlock(Offset(x, y), px * 2.1f, outer.copy(alpha = alpha))
            drawPixelBlock(Offset(x, y), px * 1.0f, core.copy(alpha = alpha))
        }
    }

    private fun DrawScope.drawPixelSparks(
        center: Offset,
        progress: Float,
        color: Color,
        count: Int,
        px: Float,
        alpha: Float
    ) {
        val dist = 18f + progress * 88f
        for (i in 0 until count) {
            val angle = i * (2f * PI.toFloat() / count)
            val pos = Offset(center.x + cos(angle) * dist, center.y + sin(angle) * dist)
            drawPixelBlock(pos, px * (1.3f - progress * 0.5f), color.copy(alpha = alpha))
        }
    }

    private fun DrawScope.drawPixelBlock(center: Offset, sizePx: Float, color: Color) {
        val snappedX = (center.x / 4f).roundToInt() * 4f
        val snappedY = (center.y / 4f).roundToInt() * 4f
        drawRect(
            color = color,
            topLeft = Offset(snappedX - sizePx * 0.5f, snappedY - sizePx * 0.5f),
            size = Size(sizePx, sizePx)
        )
    }
}
