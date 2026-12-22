package ru.zifra42.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Стартовый экран альфы. Показывает заголовок, описание проекта, реальную
 * проверку сервера и список того, что уже готово. Все строки находятся рядом
 * с компоновкой: при начале локализации их нужно перенести в strings.xml.
 *
 * @param viewModel состояние и health-check, создается фабрикой в ZifraApp
 * @param onOpenSettings навигационный callback, без собственной логики
 */
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenSettings: () -> Unit,
) {
    val health by viewModel.health.collectAsStateWithLifecycle()

    // Один автоматический запрос при первом входе. Повторный запуск после
    // поворота не нужен: состояние уже сохранено в ViewModel.
    LaunchedEffect(viewModel) {
        if (viewModel.health.value is HealthUiState.Idle) viewModel.checkHealth()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ZIFRA 42",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Сегодня",
                        style = MaterialTheme.typography.headlineLarge,
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Filled.Settings, contentDescription = "Настройки")
                }
            }
        }

        item(key = "hero") { HeroPanel() }
        item(key = "connection") {
            ConnectionPanel(health = health, onCheck = viewModel::checkHealth)
        }
        item(key = "roadmap") { FoundationPanel() }
    }
}

/** Декоративная верхняя карточка продукта. Не отвечает за данные. */
@Composable
private fun HeroPanel() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
            ) {
                Text(
                    text = "ANDROID ALPHA",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = "Учёба без лишних движений",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Нативный клиент Zifra 42. Расписание, дедлайны и ЭИОС в одном приложении.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f),
            )
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FeaturePill("Расписание")
                FeaturePill("Дедлайны")
                FeaturePill("ЭИОС")
            }
        }
    }
}

/** Маленькая полупрозрачная плашка с названием будущей функции. */
@Composable
private fun FeaturePill(label: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/**
 * Карточка публичного health-check.
 *
 * Кнопка показывает загрузку и отключается во время запроса. После ошибки
 * текст кнопки меняется на «Проверить снова», а не просто исчезает.
 */
@Composable
private fun ConnectionPanel(
    health: HealthUiState,
    onCheck: () -> Unit,
) {
    val loading = health is HealthUiState.Loading
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatusDot(health)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (health) {
                            HealthUiState.Idle -> "Готов к проверке"
                            HealthUiState.Loading -> "Соединяемся с сервером…"
                            is HealthUiState.Online -> "Сервер на связи"
                            HealthUiState.Error -> "Сервер не ответил"
                        },
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = when (health) {
                            HealthUiState.Idle -> "Нажмите «Проверить связь»."
                            HealthUiState.Loading -> "Public health-check"
                            is HealthUiState.Online -> listOf(
                                health.engine.ifBlank { "engine" },
                                health.serverTime.replace("T", " ").take(19),
                            ).filter { it.isNotBlank() }.joinToString(" · ")
                            HealthUiState.Error -> "Проверьте интернет и повторите."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onCheck,
                enabled = !loading,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.size(8.dp))
                } else {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                }
                Text(if (health is HealthUiState.Error) "Проверить снова" else "Проверить связь")
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Запрос идёт на публичный https://zifra42.dpdns.org/api/health. Авторизация и личные данные здесь не используются.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Цветная точка статуса. Смысл дублируется текстом рядом для a11y. */
@Composable
private fun StatusDot(health: HealthUiState) {
    val color = when (health) {
        HealthUiState.Idle -> MaterialTheme.colorScheme.outline
        HealthUiState.Loading -> MaterialTheme.colorScheme.tertiary
        is HealthUiState.Online -> MaterialTheme.colorScheme.primary
        HealthUiState.Error -> MaterialTheme.colorScheme.error
    }
    Box(
        modifier = Modifier
            .size(12.dp)
            .padding(1.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.size(10.dp),
            shape = CircleShape,
            color = color,
            content = {},
        )
    }
}

/**
 * Статическая памятка, что реально работает в текущей альфе. Эти строки
 * нужно обновлять при появлении новых экранов, иначе интерфейс будет врать.
 */
@Composable
private fun FoundationPanel() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("Что уже в каркасе", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(14.dp))
            RoadmapRow(
                icon = Icons.Filled.CheckCircle,
                title = "Каркас, темы, навигация",
                subtitle = "Kotlin · Compose · Material 3 Expressive",
                accent = MaterialTheme.colorScheme.primary,
            )
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )
            RoadmapRow(
                icon = Icons.Filled.Build,
                title = "Расписание и дедлайны",
                subtitle = "Следующий шаг после контракта входа",
                accent = MaterialTheme.colorScheme.tertiary,
            )
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )
            RoadmapRow(
                icon = Icons.Filled.Info,
                title = "Вход через Telegram Login SDK",
                subtitle = "ID token проверит Rust-сервер; ЭИОС - только источник данных",
                accent = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

/** Строка списка возможностей: иконка, заголовок и короткое пояснение. */
@Composable
private fun RoadmapRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
