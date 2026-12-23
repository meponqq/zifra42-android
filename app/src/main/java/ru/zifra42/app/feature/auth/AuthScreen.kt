package ru.zifra42.app.feature.auth

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.zifra42.app.BuildConfig
import ru.zifra42.app.core.auth.AuthRepository
import ru.zifra42.app.core.auth.AuthResult
import ru.zifra42.app.core.auth.fixRussianLayout
import ru.zifra42.app.core.auth.hasCyrillic
import ru.zifra42.app.core.designsystem.LocalZifraAnimationsEnabled
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.ZifraBrandLogo
import ru.zifra42.app.core.designsystem.ZifraButton
import ru.zifra42.app.core.designsystem.ZifraButtonStyle
import ru.zifra42.app.core.designsystem.ZifraIconButton
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraShapes
import ru.zifra42.app.core.designsystem.ZifraSpacing

private val TelegramBlue = Color(0xFF2AABEE)

@Composable
fun AuthRoute(
    authRepository: AuthRepository,
    onAuthenticated: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    mandatory: Boolean = false,
    onReplayOnboarding: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val waitingToken by authRepository.waitingForTelegram.collectAsStateWithLifecycle()
    var busy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var lastTelegramUri by remember { mutableStateOf<Uri?>(null) }

    LaunchedEffect(authRepository) {
        authRepository.authEvents.collect { result ->
            busy = false
            lastTelegramUri = null
            when (result) {
                is AuthResult.Success -> onAuthenticated()
                AuthResult.ServerNotReady -> {
                    errorMessage = null
                    infoMessage = "Сервер ещё не активировал нативный вход (app-auth). Используйте Telegram Mini App или демо-режим."
                }
                is AuthResult.Error -> errorMessage = result.message
            }
        }
    }

    AuthScreen(
        waitingForTelegram = waitingToken != null,
        busy = busy,
        errorMessage = errorMessage,
        infoMessage = infoMessage,
        modifier = modifier,
        mandatory = mandatory,
        onReplayOnboarding = onReplayOnboarding,
        onClose = {
            lastTelegramUri = null
            scope.launch { authRepository.cancelTelegramWaitAndClear() }
            onClose()
        },
        onTelegramLogin = {
            errorMessage = null
            infoMessage = null
            scope.launch {
                val uri = lastTelegramUri ?: authRepository.createAndPersistTelegramBotAuthUri().also { lastTelegramUri = it }
                if (!openTelegramUri(context, uri)) {
                    lastTelegramUri = null
                    authRepository.cancelTelegramWaitAndClear()
                    errorMessage = "Не удалось открыть Telegram. Проверьте, что приложение установлено."
                }
            }
        },
        onCancelTelegramWait = {
            lastTelegramUri = null
            scope.launch { authRepository.cancelTelegramWaitAndClear() }
        },
        onEiosLogin = { login, password ->
            errorMessage = null
            infoMessage = null
            busy = true
            scope.launch {
                val result = authRepository.loginWithEios(login, password)
                busy = false
                when (result) {
                    is AuthResult.Success -> onAuthenticated()
                    AuthResult.ServerNotReady -> {
                        infoMessage = "Сервер ещё не активировал эндпоинт /api/app-auth/eios/login. Вход станет доступен после обновления сервера."
                    }
                    is AuthResult.Error -> errorMessage = result.message
                }
            }
        },
        onDemoLogin = if (BuildConfig.DEBUG) {
            {
                scope.launch {
                    val result = authRepository.signInDemo()
                    if (result is AuthResult.Success) onAuthenticated()
                }
            }
        } else {
            null
        },
        onClearMessage = {
            errorMessage = null
            infoMessage = null
        },
    )
}

/**
 * Экран гибридного входа: Telegram-бот (deep-link подтверждение) либо логин и
 * пароль ЭИОС. Дизайн и поведение формы портированы из EiosLoginForm.svelte
 * (исправление русской раскладки в логине, авто-скрытие пароля в фоне).
 */
@Composable
fun AuthScreen(
    waitingForTelegram: Boolean,
    busy: Boolean,
    errorMessage: String?,
    infoMessage: String?,
    modifier: Modifier = Modifier,
    mandatory: Boolean = false,
    onReplayOnboarding: (() -> Unit)? = null,
    onClose: () -> Unit = {},
    onTelegramLogin: () -> Unit = {},
    onCancelTelegramWait: () -> Unit = {},
    onEiosLogin: (String, String) -> Unit = { _, _ -> },
    onDemoLogin: (() -> Unit)? = null,
    onClearMessage: () -> Unit = {},
) {
    val colors = LocalZifraColors.current
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val focusManager = LocalFocusManager.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var username by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    val showLayoutFix = hasCyrillic(username)

    // Автоматически скрываем пароль, когда приложение уходит в фон.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP || event == Lifecycle.Event.ON_PAUSE) {
                showPassword = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(busy) {
        if (!busy) {
            elapsedSeconds = 0
            return@LaunchedEffect
        }
        showPassword = false
        while (true) {
            delay(1000)
            elapsedSeconds += 1
        }
    }

    val isGraphite = colors.accent == ru.zifra42.app.core.designsystem.GraphiteDark.accent ||
        colors.accent == ru.zifra42.app.core.designsystem.GraphiteLight.accent
    val glowColor = if (isGraphite) Color.Transparent else colors.scheduleAccent.copy(alpha = 0.16f)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .drawWithCache {
                val center = Offset(size.width * 0.5f, size.height * 0.14f)
                val radius = size.width * 0.72f
                val glowBrush = if (glowColor.alpha > 0f) {
                    Brush.radialGradient(
                        colors = listOf(glowColor, Color.Transparent),
                        center = center,
                        radius = radius,
                    )
                } else {
                    null
                }
                onDrawBehind {
                    if (glowBrush != null) {
                        drawCircle(brush = glowBrush, radius = radius, center = center)
                    }
                }
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ZifraSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = ZifraSpacing.sm),
                horizontalArrangement = Arrangement.End,
            ) {
                if (mandatory) {
                    if (onReplayOnboarding != null) {
                        Surface(
                            onClick = onReplayOnboarding,
                            shape = ZifraShapes.full,
                            color = colors.surfaceElevated,
                            border = BorderStroke(1.dp, colors.border),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = ZifraIcons.Sparkle,
                                    contentDescription = null,
                                    tint = colors.scheduleAccent,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "Знакомство",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary,
                                )
                            }
                        }
                    }
                } else {
                    ZifraIconButton(
                        icon = ZifraIcons.Close,
                        contentDescription = "Закрыть экран входа",
                        onClick = onClose,
                        tint = colors.textSecondary,
                    )
                }
            }

            Spacer(Modifier.height(ZifraSpacing.sm))
            ZifraBrandLogo(size = 58.dp, cornerRadius = 16.dp)
            Spacer(Modifier.height(ZifraSpacing.lg))
            Text(
                text = "Вход в Zifra 42",
                style = MaterialTheme.typography.headlineLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(ZifraSpacing.xs))
            Text(
                text = "Единый учебный профиль для расписания, оценок и уведомлений.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(ZifraSpacing.md))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf("Расписание", "ЭИОС", "Пуши").forEach { tag ->
                    Box(
                        modifier = Modifier
                            .clip(ZifraShapes.full)
                            .background(colors.surfaceElevated)
                            .border(1.dp, colors.border, ZifraShapes.full)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = colors.textSecondary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(ZifraSpacing.xxl))

            // Способ 1: Вход через Telegram-бота.
            Surface(
                onClick = onTelegramLogin,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
                shape = ZifraShapes.card,
                color = TelegramBlue.copy(alpha = if (colors.isLight) 0.11f else 0.16f),
                contentColor = colors.textPrimary,
                border = BorderStroke(1.dp, TelegramBlue.copy(alpha = 0.48f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = ZifraSpacing.lg, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(TelegramBlue),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = ZifraIcons.Send,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (waitingForTelegram) "Открыть Telegram снова" else "Войти через Telegram-бота",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = if (waitingForTelegram) {
                                "Подтвердите вход в боте и вернитесь сюда"
                            } else {
                                "Быстрый вход без ввода пароля"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                    if (waitingForTelegram) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = TelegramBlue,
                        )
                    } else {
                        Icon(
                            imageVector = ZifraIcons.ArrowForward,
                            contentDescription = null,
                            tint = TelegramBlue,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = waitingForTelegram,
                enter = if (animationsEnabled) fadeIn(tween(160)) + expandVertically(tween(180)) else EnterTransition.None,
                exit = if (animationsEnabled) fadeOut(tween(120)) + shrinkVertically(tween(160)) else ExitTransition.None,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = ZifraSpacing.sm),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onCancelTelegramWait) {
                        Text("Отменить ожидание", color = colors.textSecondary)
                    }
                }
            }

            Spacer(Modifier.height(ZifraSpacing.xl))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = colors.divider)
                Text(
                    text = "или через аккаунт ЭИОС",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = colors.divider)
            }
            Spacer(Modifier.height(ZifraSpacing.xl))

            // Способ 2: Объединённая форма логина и пароля ЭИОС.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surface)
                    .border(
                        1.dp,
                        if (errorMessage != null) colors.error.copy(alpha = 0.55f) else colors.border,
                        RoundedCornerShape(18.dp),
                    ),
            ) {
                AuthFieldRow(
                    value = username,
                    onValueChange = {
                        username = it
                        onClearMessage()
                    },
                    placeholder = "Логин ЭИОС",
                    icon = ZifraIcons.Profile,
                    enabled = !busy,
                    isPassword = false,
                    showPassword = false,
                    imeAction = ImeAction.Next,
                    onImeAction = { focusManager.moveFocus(FocusDirection.Down) },
                    trailing = if (showLayoutFix && !busy) {
                        {
                            Surface(
                                onClick = {
                                    username = fixRussianLayout(username)
                                    onClearMessage()
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = colors.scheduleAccent.copy(alpha = 0.16f),
                                contentColor = colors.scheduleAccent,
                            ) {
                                Text(
                                    text = "В латиницу",
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    } else null,
                )
                HorizontalDivider(
                    color = colors.divider,
                    modifier = Modifier.padding(start = 48.dp, end = ZifraSpacing.md),
                )
                AuthFieldRow(
                    value = password,
                    onValueChange = {
                        password = it
                        onClearMessage()
                    },
                    placeholder = "Пароль от портала",
                    icon = ZifraIcons.Lock,
                    enabled = !busy,
                    isPassword = true,
                    showPassword = showPassword,
                    imeAction = ImeAction.Go,
                    onImeAction = {
                        if (!busy && username.isNotBlank() && password.isNotBlank()) {
                            focusManager.clearFocus()
                            onEiosLogin(username, password)
                        }
                    },
                    trailing = {
                        ZifraIconButton(
                            icon = if (showPassword) ZifraIcons.VisibilityOff else ZifraIcons.Visibility,
                            contentDescription = if (showPassword) "Скрыть пароль" else "Показать пароль",
                            onClick = { showPassword = !showPassword },
                            tint = colors.textSecondary,
                            enabled = !busy,
                        )
                    },
                )
            }

            AnimatedVisibility(
                visible = errorMessage != null,
                enter = if (animationsEnabled) fadeIn(tween(180)) + expandVertically(tween(200)) else EnterTransition.None,
                exit = if (animationsEnabled) fadeOut(tween(120)) + shrinkVertically(tween(160)) else ExitTransition.None,
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(top = ZifraSpacing.md),
                    shape = ZifraShapes.control,
                    color = colors.error.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, colors.error.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = ZifraSpacing.md, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                    ) {
                        Icon(ZifraIcons.Warning, contentDescription = null, tint = colors.error, modifier = Modifier.size(18.dp))
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary,
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = infoMessage != null,
                enter = if (animationsEnabled) fadeIn(tween(180)) + expandVertically(tween(200)) else EnterTransition.None,
                exit = if (animationsEnabled) fadeOut(tween(120)) + shrinkVertically(tween(160)) else ExitTransition.None,
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(top = ZifraSpacing.md),
                    shape = ZifraShapes.control,
                    color = colors.scheduleAccent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, colors.scheduleAccent.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = ZifraSpacing.md, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                    ) {
                        Icon(ZifraIcons.Info, contentDescription = null, tint = colors.scheduleAccent, modifier = Modifier.size(18.dp))
                        Text(
                            text = infoMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(ZifraSpacing.lg))
            ZifraButton(
                text = if (busy) {
                    if (elapsedSeconds >= 3) "Проверяем ЭИОС… $elapsedSeconds с" else "Проверяем ЭИОС…"
                } else {
                    "Войти в ЭИОС"
                },
                onClick = {
                    focusManager.clearFocus()
                    onEiosLogin(username, password)
                },
                modifier = Modifier.fillMaxWidth(),
                loading = busy,
                enabled = !busy && username.isNotBlank() && password.isNotBlank(),
            )

            if (onDemoLogin != null) {
                Spacer(Modifier.height(ZifraSpacing.sm))
                ZifraButton(
                    text = "Войти как демо-студент (debug)",
                    onClick = onDemoLogin,
                    modifier = Modifier.fillMaxWidth(),
                    style = ZifraButtonStyle.GHOST,
                    enabled = !busy,
                )
            }

            Spacer(Modifier.height(ZifraSpacing.xl))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(ZifraIcons.Key, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(14.dp))
                Text(
                    text = "Пароль ЭИОС не хранится на телефоне. Сессия шифруется в Android Keystore.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                )
            }
            Spacer(Modifier.height(ZifraSpacing.xxl))
        }
    }
}

@Composable
private fun AuthFieldRow(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    isPassword: Boolean,
    showPassword: Boolean,
    imeAction: ImeAction,
    onImeAction: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = LocalZifraColors.current
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .padding(start = ZifraSpacing.md, end = ZifraSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (focused) colors.scheduleAccent else colors.textSecondary,
            modifier = Modifier.size(20.dp),
        )
        Box(modifier = Modifier.weight(1f).padding(vertical = 14.dp)) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textSecondary.copy(alpha = 0.72f),
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused }
                    .semantics { contentDescription = placeholder },
                enabled = enabled,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(colors.scheduleAccent),
                visualTransformation = if (isPassword && !showPassword) {
                    PasswordVisualTransformation()
                } else {
                    VisualTransformation.None
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = if (isPassword) KeyboardType.Password else KeyboardType.Text,
                    imeAction = imeAction,
                ),
                keyboardActions = KeyboardActions(
                    onNext = { onImeAction() },
                    onGo = { onImeAction() },
                    onDone = { onImeAction() },
                ),
            )
        }
        trailing?.invoke()
    }
}

private fun openTelegramUri(context: Context, uri: Uri): Boolean = try {
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
    true
} catch (_: ActivityNotFoundException) {
    false
}
