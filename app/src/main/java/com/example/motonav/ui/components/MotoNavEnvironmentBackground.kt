package com.example.motonav.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke

enum class MotoEnvironment {
    HIGHWAY,
    CITY,
    TOWN,
    FOREST,
    HILLS,
    COASTAL,
    UNKNOWN
}

object EnvironmentDetector {
    fun detect(
        locationName: String = "",
        destinationName: String = "",
        routeName: String = "",
        speedKmh: Int = 0
    ): MotoEnvironment {
        val combined = "$locationName $destinationName $routeName".lowercase()

        return when {
            combined.contains("highway") || combined.contains("expressway") || combined.contains("nh-") ||
            combined.contains("sh-") || combined.contains("corridor") || combined.contains("freeway") ||
            combined.contains("bypass") || (speedKmh > 75 && !combined.contains("city") && !combined.contains("town")) -> {
                MotoEnvironment.HIGHWAY
            }
            combined.contains("forest") || combined.contains("reserve") || combined.contains("jungle") ||
            combined.contains("woods") || combined.contains("wildlife") || combined.contains("sanctuary") ||
            combined.contains("ghats") -> {
                MotoEnvironment.FOREST
            }
            combined.contains("hill") || combined.contains("mountain") || combined.contains("peak") ||
            combined.contains("range") || combined.contains("valley") || combined.contains("lavasa") ||
            combined.contains("himalayan") || combined.contains("ladakh") || combined.contains("gurudongmar") ||
            combined.contains("khardung") || combined.contains("umling") || combined.contains("pass") -> {
                MotoEnvironment.HILLS
            }
            combined.contains("coastal") || combined.contains("beach") || combined.contains("sea") ||
            combined.contains("ocean") || combined.contains("coast") || combined.contains("shore") ||
            combined.contains("bay") || combined.contains("marine") || combined.contains("pondicherry") ||
            combined.contains("goa") || combined.contains("chennai") -> {
                MotoEnvironment.COASTAL
            }
            combined.contains("city") || combined.contains("downtown") || combined.contains("metropolis") ||
            combined.contains("capital") || combined.contains("urban") || combined.contains("pune") ||
            combined.contains("mumbai") || combined.contains("bengaluru") || combined.contains("delhi") ||
            combined.contains("hyderabad") -> {
                MotoEnvironment.CITY
            }
            combined.contains("town") || combined.contains("village") || combined.contains("suburb") ||
            combined.contains("settlement") || combined.contains("taluka") -> {
                MotoEnvironment.TOWN
            }
            else -> MotoEnvironment.UNKNOWN
        }
    }
}

@Composable
fun MotoNavEnvironmentBackground(
    modifier: Modifier = Modifier,
    environment: MotoEnvironment = MotoEnvironment.UNKNOWN,
    content: @Composable () -> Unit
) {
    Crossfade(
        targetState = environment,
        animationSpec = tween(durationMillis = 800),
        modifier = modifier
    ) { env ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = when (env) {
                            MotoEnvironment.HIGHWAY -> listOf(
                                Color(0xFF0F172A),
                                Color(0xFF121418),
                                Color(0xFF0D1117)
                            )
                            MotoEnvironment.CITY -> listOf(
                                Color(0xFF172033),
                                Color(0xFF121418),
                                Color(0xFF10141C)
                            )
                            MotoEnvironment.TOWN -> listOf(
                                Color(0xFF151C2C),
                                Color(0xFF121418),
                                Color(0xFF0F1218)
                            )
                            MotoEnvironment.FOREST -> listOf(
                                Color(0xFF0E221E),
                                Color(0xFF121418),
                                Color(0xFF0A1412)
                            )
                            MotoEnvironment.HILLS -> listOf(
                                Color(0xFF162238),
                                Color(0xFF121418),
                                Color(0xFF0F1420)
                            )
                            MotoEnvironment.COASTAL -> listOf(
                                Color(0xFF132238),
                                Color(0xFF121418),
                                Color(0xFF0D1726)
                            )
                            MotoEnvironment.UNKNOWN -> listOf(
                                Color(0xFF131F33),
                                Color(0xFF121418),
                                Color(0xFF0D1524)
                            )
                        }
                    )
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val width = size.width
                val height = size.height

                when (env) {
                    MotoEnvironment.HIGHWAY -> {
                        val roadPath = Path().apply {
                            moveTo(width * 0.45f, height * 0.6f)
                            lineTo(width * 0.55f, height * 0.6f)
                            lineTo(width * 0.85f, height)
                            lineTo(width * 0.15f, height)
                            close()
                        }
                        drawPath(roadPath, color = Color(0xFF1E293B).copy(alpha = 0.25f))

                        val dashPath = Path().apply {
                            moveTo(width * 0.50f, height * 0.6f)
                            lineTo(width * 0.50f, height)
                        }
                        drawPath(
                            dashPath,
                            color = Color(0xFF60A5FA).copy(alpha = 0.15f),
                            style = Stroke(width = 3f)
                        )
                    }
                    MotoEnvironment.CITY -> {
                        val buildingColor = Color(0xFF1E3A8A).copy(alpha = 0.12f)
                        val widths = listOf(0.12f, 0.08f, 0.15f, 0.10f, 0.14f, 0.09f, 0.16f)
                        val heights = listOf(0.25f, 0.35f, 0.20f, 0.40f, 0.30f, 0.45f, 0.22f)
                        var currentX = 0f
                        for (i in widths.indices) {
                            val w = width * widths[i]
                            val h = height * heights[i]
                            drawRect(
                                color = buildingColor,
                                topLeft = Offset(currentX, height - h),
                                size = Size(w, h)
                            )
                            currentX += w + 8f
                        }
                    }
                    MotoEnvironment.TOWN -> {
                        val houseColor = Color(0xFF1D4ED8).copy(alpha = 0.10f)
                        val housePath = Path().apply {
                            moveTo(0f, height)
                            lineTo(0f, height * 0.85f)
                            lineTo(width * 0.15f, height * 0.75f)
                            lineTo(width * 0.3f, height * 0.85f)
                            lineTo(width * 0.45f, height * 0.70f)
                            lineTo(width * 0.6f, height * 0.85f)
                            lineTo(width * 0.8f, height * 0.78f)
                            lineTo(width, height * 0.88f)
                            lineTo(width, height)
                            close()
                        }
                        drawPath(housePath, color = houseColor)
                    }
                    MotoEnvironment.FOREST -> {
                        val treeColor = Color(0xFF059669).copy(alpha = 0.10f)
                        val treeColor2 = Color(0xFF10B981).copy(alpha = 0.08f)
                        
                        val path1 = Path().apply {
                            moveTo(0f, height)
                            var x = 0f
                            while (x < width) {
                                lineTo(x + 30f, height * 0.75f)
                                lineTo(x + 60f, height)
                                x += 50f
                            }
                            lineTo(width, height)
                            close()
                        }
                        drawPath(path1, color = treeColor)

                        val path2 = Path().apply {
                            moveTo(0f, height)
                            var x = 20f
                            while (x < width) {
                                lineTo(x + 40f, height * 0.82f)
                                lineTo(x + 80f, height)
                                x += 70f
                            }
                            lineTo(width, height)
                            close()
                        }
                        drawPath(path2, color = treeColor2)
                    }
                    MotoEnvironment.HILLS -> {
                        val mountainColor = Color(0xFF3B82F6).copy(alpha = 0.12f)
                        val mountainColor2 = Color(0xFF1D4ED8).copy(alpha = 0.15f)

                        val mountainPath1 = Path().apply {
                            moveTo(0f, height)
                            lineTo(0f, height * 0.7f)
                            quadraticTo(width * 0.3f, height * 0.5f, width * 0.6f, height * 0.65f)
                            quadraticTo(width * 0.8f, height * 0.55f, width, height * 0.68f)
                            lineTo(width, height)
                            close()
                        }
                        drawPath(mountainPath1, color = mountainColor)

                        val mountainPath2 = Path().apply {
                            moveTo(0f, height)
                            lineTo(0f, height * 0.8f)
                            quadraticTo(width * 0.25f, height * 0.65f, width * 0.5f, height * 0.75f)
                            quadraticTo(width * 0.75f, height * 0.62f, width, height * 0.78f)
                            lineTo(width, height)
                            close()
                        }
                        drawPath(mountainPath2, color = mountainColor2)
                    }
                    MotoEnvironment.COASTAL -> {
                        val oceanColor = Color(0xFF2563EB).copy(alpha = 0.12f)
                        val wavePath = Path().apply {
                            moveTo(0f, height)
                            lineTo(0f, height * 0.82f)
                            quadraticTo(width * 0.3f, height * 0.78f, width * 0.6f, height * 0.82f)
                            quadraticTo(width * 0.85f, height * 0.85f, width, height * 0.80f)
                            lineTo(width, height)
                            close()
                        }
                        drawPath(wavePath, color = oceanColor)
                    }
                    MotoEnvironment.UNKNOWN -> {
                        val glowColor = Color(0xFF3B82F6).copy(alpha = 0.08f)
                        drawCircle(
                            color = glowColor,
                            radius = width * 0.4f,
                            center = Offset(width * 0.5f, height * 0.3f)
                        )
                    }
                }
            }

            content()
        }
    }
}
