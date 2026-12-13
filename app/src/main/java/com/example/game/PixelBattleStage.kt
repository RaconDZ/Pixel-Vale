package com.example.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.data.MapZone
import kotlin.math.roundToInt
import kotlin.math.sin

object PixelBattleStage {

    fun DrawScope.drawPixelBattleStage(zone: MapZone, backdropBitmap: ImageBitmap?, timeSec: Float) {
        if (backdropBitmap != null) {
            val dstW = size.width.coerceAtLeast(1f)
            val dstH = size.height.coerceAtLeast(1f)
            val srcW = backdropBitmap.width.toFloat().coerceAtLeast(1f)
            val srcH = backdropBitmap.height.toFloat().coerceAtLeast(1f)
            val dstAspect = dstW / dstH
            val srcAspect = srcW / srcH

            val cropW: Int
            val cropH: Int
            val cropX: Int
            val cropY: Int
            if (srcAspect > dstAspect) {
                cropH = backdropBitmap.height
                cropW = (srcH * dstAspect).roundToInt().coerceIn(1, backdropBitmap.width)
                cropX = ((backdropBitmap.width - cropW) / 2).coerceAtLeast(0)
                cropY = 0
            } else {
                cropW = backdropBitmap.width
                cropH = (srcW / dstAspect).roundToInt().coerceIn(1, backdropBitmap.height)
                cropX = 0
                cropY = ((backdropBitmap.height - cropH) / 2).coerceAtLeast(0)
            }

            drawImage(
                image = backdropBitmap,
                srcOffset = IntOffset(cropX, cropY),
                srcSize = IntSize(cropW, cropH),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(dstW.roundToInt(), dstH.roundToInt()),
                filterQuality = FilterQuality.Medium
            )
            // Subtle bottom ground depth scrim so hero & enemy silhouettes pop cleanly
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Transparent, Color(0x55090D16)),
                    startY = dstH * 0.52f,
                    endY = dstH
                )
            )
            return
        }

        val isCrypt = zone == MapZone.OBSIDIAN_CRYPT
        val isWoods = zone == MapZone.WHISPERING_WOODS

        // Sky / ceiling gradient
        val skyColors = if (isCrypt) {
            listOf(Color(0xFF090A14), Color(0xFF15162C), Color(0xFF231B42))
        } else if (isWoods) {
            listOf(Color(0xFF0F2922), Color(0xFF1B4D41), Color(0xFF2E7D68))
        } else {
            listOf(Color(0xFF1E3A8A), Color(0xFF3B82F6), Color(0xFF93C5FD))
        }
        drawRect(brush = Brush.verticalGradient(skyColors))

        // Parallax background architecture / trees
        if (isCrypt) {
            // Vaulted crypt arches and hanging crystals
            for (i in 0 until 5) {
                val cx = size.width * (0.15f + i * 0.18f)
                val cy = size.height * 0.35f
                drawRect(
                    color = Color(0xFF18182B),
                    topLeft = Offset(cx - 28f, cy - 80f),
                    size = Size(56f, 160f)
                )
                // Hanging crystal glow
                val pulse = 0.4f + 0.3f * sin(timeSec * 3f + i)
                drawCircle(
                    color = Color(0xFFA855F7).copy(alpha = pulse),
                    radius = 8f,
                    center = Offset(cx, cy - 40f)
                )
            }
        } else if (isWoods) {
            // Ancient mossy forest trees and ruined stone arch in background
            for (i in 0 until 4) {
                val tx = size.width * (0.1f + i * 0.28f)
                drawRect(
                    color = Color(0xFF12352B),
                    topLeft = Offset(tx - 22f, size.height * 0.15f),
                    size = Size(44f, size.height * 0.55f)
                )
            }
            // Background ruin arch center
            val archX = size.width * 0.5f
            val archY = size.height * 0.45f
            drawRect(
                color = Color(0xFF234E44),
                topLeft = Offset(archX - 55f, archY - 70f),
                size = Size(110f, 110f)
            )
            drawRect(
                color = Color(0xFF1B4D41),
                topLeft = Offset(archX - 38f, archY - 50f),
                size = Size(76f, 90f)
            )
        } else {
            // Oakhaven sunlit village background
            for (i in 0 until 3) {
                val hx = size.width * (0.2f + i * 0.3f)
                drawRect(
                    color = Color(0xFF365314),
                    topLeft = Offset(hx - 40f, size.height * 0.25f),
                    size = Size(80f, size.height * 0.45f)
                )
            }
        }

        // Ground floor plane (spanning bottom 28% of height)
        val groundTop = size.height * 0.72f
        val groundColors = if (isCrypt) {
            listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF090D16))
        } else if (isWoods) {
            listOf(Color(0xFF166534), Color(0xFF14532D), Color(0xFF052E16))
        } else {
            listOf(Color(0xFF854D0E), Color(0xFF713F12), Color(0xFF422006))
        }
        drawRect(
            brush = Brush.verticalGradient(groundColors),
            topLeft = Offset(0f, groundTop),
            size = Size(size.width, size.height - groundTop)
        )

        // Ground surface top edge line
        drawRect(
            color = if (isCrypt) Color(0xFF38BDF8) else if (isWoods) Color(0xFF4ADE80) else Color(0xFFFDE047),
            topLeft = Offset(0f, groundTop),
            size = Size(size.width, 4f)
        )

        // Ground stone/turf texture accents
        for (i in 0 until 10) {
            val px = (i * 0.11f * size.width + (timeSec * 15f) % size.width) % size.width
            val py = groundTop + 14f + (i % 3) * 16f
            drawRect(
                color = Color.Black.copy(alpha = 0.25f),
                topLeft = Offset(px, py),
                size = Size(18f, 6f)
            )
        }
    }
}
