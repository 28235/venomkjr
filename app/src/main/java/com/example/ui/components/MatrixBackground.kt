package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

private data class MatrixColumn(
    var yPos: Float,
    var speed: Float,
    val characters: List<String>
)

@Composable
fun MatrixBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val textMeasurer = rememberTextMeasurer()
    var frameTime by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(50L)
            frameTime += 1
        }
    }

    val matrixChars = remember {
        listOf("0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "X", "Y", "Z", "А", "Б", "В", "Г", "Δ", "Ω", "#", "$", "%", "&")
    }

    val columnCount = 18
    val columns = remember {
        List(columnCount) {
            MatrixColumn(
                yPos = Random.nextFloat() * 1000f,
                speed = Random.nextFloat() * 20f + 12f,
                characters = List(15) { matrixChars.random() }
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF000800))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val colWidth = width / columnCount

            columns.forEachIndexed { index, col ->
                col.yPos += col.speed
                if (col.yPos > height + 300) {
                    col.yPos = -Random.nextFloat() * 200f
                }

                val x = index * colWidth + 8f

                col.characters.forEachIndexed { charIdx, charStr ->
                    val y = col.yPos - (charIdx * 28f)
                    if (y in -30f..height + 30f) {
                        val isHead = charIdx == 0
                        val alpha = (1f - (charIdx.toFloat() / col.characters.size)).coerceIn(0.1f, 1f)
                        val textColor = if (isHead) Color(0xFFC0FFC0) else Color(0xFF00FF41).copy(alpha = alpha)

                        drawText(
                            textMeasurer = textMeasurer,
                            text = charStr,
                            style = TextStyle(
                                color = textColor,
                                fontSize = 18.sp,
                                fontWeight = if (isHead) FontWeight.ExtraBold else FontWeight.Normal,
                                fontFamily = FontFamily.Monospace
                            ),
                            topLeft = androidx.compose.ui.geometry.Offset(x, y)
                        )
                    }
                }
            }
        }

        // Content overlay
        content()
    }
}
