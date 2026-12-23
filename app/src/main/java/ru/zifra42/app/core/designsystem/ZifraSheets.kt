package ru.zifra42.app.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * Единый контейнер нижней шторки. Свайп вниз и Back закрывают её штатно;
 * содержимое получает отступ от системной навигации и клавиатуры.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZifraBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalZifraColors.current
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = state,
        shape = ZifraShapes.sheet,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
        scrimColor = Color.Black.copy(alpha = 0.56f),
        tonalElevation = 0.dp,
        dragHandle = {
            Box(
                modifier = Modifier.padding(top = 10.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 4.dp)
                        .background(colors.surfacePressed, RoundedCornerShape(50)),
                )
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithCache {
                    val topRim = if (colors.isLight) colors.border else Color.White.copy(alpha = 0.14f)
                    val rimBrush = Brush.verticalGradient(
                        colors = listOf(topRim, Color.Transparent),
                        endY = 42.dp.toPx(),
                    )
                    val stroke = Stroke(width = 1.dp.toPx())
                    val radius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
                    onDrawBehind {
                        drawRoundRect(
                            brush = rimBrush,
                            cornerRadius = radius,
                            style = stroke,
                        )
                    }
                }
                .imePadding()
                .navigationBarsPadding()
                .padding(start = ZifraSpacing.xl, end = ZifraSpacing.xl, bottom = ZifraSpacing.xl),
            content = content,
        )
    }
}

/** Имя из библиотеки компонентов: интерактивная нижняя шторка Zifra. */
@Composable
fun InteractiveBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) = ZifraBottomSheet(onDismissRequest = onDismissRequest, modifier = modifier, content = content)
