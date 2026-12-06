package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.R
import com.example.data.HeroClass
import com.example.game.PortraitKind
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

private data class FaceCropSpec(
    val resId: Int,
    val leftFrac: Float,
    val topFrac: Float,
    val widthFrac: Float,
    val heightFrac: Float
)

/**
 * Provides crisp, high-resolution, face-centered anime character portraits for every Hero class,
 * Oakhaven NPC (Elder Rowan, Blacksmith Gareth, Innkeeper Mira), and Story Landmark/Boss.
 */
object AnimePortraitProvider {
    private val cropCache = ConcurrentHashMap<String, ImageBitmap>()

    private fun specFor(kind: PortraitKind, heroClass: HeroClass): FaceCropSpec = when (kind) {
        PortraitKind.HERO -> when (heroClass) {
            HeroClass.BLADE_VANGUARD -> FaceCropSpec(
                resId = R.drawable.img_class_vanguard_1796373266346,
                leftFrac = 0.28f,
                topFrac = 0.04f,
                widthFrac = 0.42f,
                heightFrac = 0.42f
            )
            HeroClass.ARCANE_WEAVER -> FaceCropSpec(
                resId = R.drawable.img_class_weaver_1796373267690,
                leftFrac = 0.30f,
                topFrac = 0.05f,
                widthFrac = 0.38f,
                heightFrac = 0.38f
            )
            HeroClass.SPELLBLADE -> FaceCropSpec(
                resId = R.drawable.img_class_spellblade_1796373268791,
                leftFrac = 0.39f,
                topFrac = 0.03f,
                widthFrac = 0.32f,
                heightFrac = 0.32f
            )
        }
        PortraitKind.ELDER_ROWAN -> FaceCropSpec(
            resId = R.drawable.npc_elder_rowan_1796478215476,
            leftFrac = 0.14f,
            topFrac = 0.04f,
            widthFrac = 0.72f,
            heightFrac = 0.72f
        )
        PortraitKind.BLACKSMITH_GARETH -> FaceCropSpec(
            resId = R.drawable.npc_smith_gareth_1796478217510,
            leftFrac = 0.14f,
            topFrac = 0.03f,
            widthFrac = 0.72f,
            heightFrac = 0.72f
        )
        PortraitKind.INNKEEPER_MIRA -> FaceCropSpec(
            resId = R.drawable.npc_innkeeper_mira_1796478216868,
            leftFrac = 0.14f,
            topFrac = 0.03f,
            widthFrac = 0.72f,
            heightFrac = 0.72f
        )
        PortraitKind.THORN_TREANT -> FaceCropSpec(
            resId = R.drawable.img_anime_battle_forest_1796372158046,
            leftFrac = 0.40f,
            topFrac = 0.08f,
            widthFrac = 0.34f,
            heightFrac = 0.60f
        )
        PortraitKind.DREAD_MALAKOR -> FaceCropSpec(
            resId = R.drawable.img_anime_battle_crypt_1796372157263,
            leftFrac = 0.25f,
            topFrac = 0.06f,
            widthFrac = 0.50f,
            heightFrac = 0.72f
        )
        PortraitKind.LORE_STONE -> FaceCropSpec(
            resId = R.drawable.img_prologue_crown_1796478240367,
            leftFrac = 0.08f,
            topFrac = 0.04f,
            widthFrac = 0.44f,
            heightFrac = 0.74f
        )
    }

    @androidx.compose.runtime.Composable
    fun rememberPortraitBitmap(
        kind: PortraitKind,
        heroClass: HeroClass
    ): ImageBitmap? {
        val context = androidx.compose.ui.platform.LocalContext.current
        val key = "${kind.name}_${if (kind == PortraitKind.HERO) heroClass.name else "FIXED"}"
        val cached = cropCache[key]
        val state = androidx.compose.runtime.produceState(initialValue = cached, key) {
            if (value == null) {
                value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    resolvePortraitBitmap(context, kind, heroClass)
                }
            }
        }
        return state.value
    }

    fun resolvePortraitBitmap(
        context: Context,
        kind: PortraitKind,
        heroClass: HeroClass
    ): ImageBitmap? {
        val key = "${kind.name}_${if (kind == PortraitKind.HERO) heroClass.name else "FIXED"}"
        cropCache[key]?.let { return it }

        val spec = specFor(kind, heroClass)
        val decoded = runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, spec.resId, boundsOpts)
            val maxSrc = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            var sample = 1
            while (maxSrc / (sample * 2) >= 512) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inScaled = false
            }
            BitmapFactory.decodeResource(context.resources, spec.resId, decodeOpts)
        }.getOrNull() ?: return null

        val w = decoded.width
        val h = decoded.height
        val x = (w * spec.leftFrac).roundToInt().coerceIn(0, (w - 2).coerceAtLeast(0))
        val y = (h * spec.topFrac).roundToInt().coerceIn(0, (h - 2).coerceAtLeast(0))
        val cropW = (w * spec.widthFrac).roundToInt().coerceIn(1, w - x)
        val cropH = (h * spec.heightFrac).roundToInt().coerceIn(1, h - y)

        val cropped = runCatching {
            val sub = Bitmap.createBitmap(decoded, x, y, cropW, cropH)
            if (sub !== decoded) decoded.recycle()
            Bitmap.createScaledBitmap(sub, 256, 256, true).also { scaled ->
                if (scaled !== sub) sub.recycle()
            }.asImageBitmap()
        }.getOrNull() ?: decoded.asImageBitmap()

        cropCache[key] = cropped
        return cropped
    }
}
