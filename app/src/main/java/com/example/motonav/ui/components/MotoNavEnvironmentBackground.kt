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
import com.example.motonav.ui.theme.MotoDarkBackground
import com.example.motonav.ui.theme.MotoDarkGreyElevated
import com.example.motonav.ui.theme.MotoDarkGreySurface
import com.example.motonav.ui.theme.MotoLightGreyGlow
import com.example.motonav.ui.theme.MotoThemeState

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
    val topBg = MotoDarkGreyElevated
    val midBg = MotoDarkBackground
    val botBg = MotoDarkGreySurface
    val silhouette = if (MotoThemeState.isDarkMode) Color(0xFFD1D5DB) else Color(0xFF4B5563)

    Crossfade(
        targetState = environment,
        animationSpec = tween(durationMillis = 600),
        modifier = modifier
    ) { env ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(topBg, midBg, botBg)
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
                        drawPath(roadPath, color = silhouette.copy(alpha = 0.08f))

                        val dashPath = Path().apply {
                            moveTo(width * 0.50f, height * 0.6f)
                            lineTo(width * 0.50f, height)
                        }
                        drawPath(
                            dashPath,
                            color = MotoLightGreyGlow.copy(alpha = 0.12f),
                            style = Stroke(width = 3f)
                        )
                    }
                    MotoEnvironment.CITY -> {
                        val buildingColor = silhouette.copy(alpha = 0.08f)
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
                        drawPath(housePath, color = silhouette.copy(alpha = 0.07f))
                    }
                    MotoEnvironment.FOREST, MotoEnvironment.HILLS -> {
                        val path1 = Path().apply {
                            moveTo(0f, height)
                            lineTo(0f, height * 0.72f)
                            quadraticTo(width * 0.3f, height * 0.55f, width * 0.6f, height * 0.68f)
                            quadraticTo(width * 0.8f, height * 0.58f, width, height * 0.70f)
                            lineTo(width, height)
                            close()
                        }
                        drawPath(path1, color = silhouette.copy(alpha = 0.08f))
                    }
                    MotoEnvironment.COASTAL -> {
                        val wavePath = Path().apply {
                            moveTo(0f, height)
                            lineTo(0f, height * 0.82f)
                            quadraticTo(width * 0.3f, height * 0.78f, width * 0.6f, height * 0.82f)
                            quadraticTo(width * 0.85f, height * 0.85f, width, height * 0.80f)
                            lineTo(width, height)
                            close()
                        }
                        drawPath(wavePath, color = silhouette.copy(alpha = 0.08f))
                    }
                    MotoEnvironment.UNKNOWN -> {
                        drawCircle(
                            color = MotoLightGreyGlow.copy(alpha = 0.05f),
                            radius = width * 0.42f,
                            center = Offset(width * 0.5f, height * 0.28f)
                        )
                    }
                }
            }

            content()
        }
    }
}
