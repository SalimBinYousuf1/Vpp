package com.example.ui.lock

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.lock.AppLockManager
import com.example.ui.components.ConfirmSheetDialog
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassRoundButton
import com.example.ui.components.PatternGrid
import com.example.ui.components.PatternVisualState
import com.example.ui.icons.PheranGlassPadlock
import com.example.ui.icons.PheranIcons
import com.example.ui.theme.PheranThemeTokens

private tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}

@Composable
fun AppLockScreen(
    viewModel: AppLockViewModel,
    canNavigateBack: Boolean,
    onBack: () -> Unit,
    onUnlocked: () -> Unit,
    onPatternSaved: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val colors = PheranThemeTokens.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var showForgotConfirm by remember { mutableStateOf(false) }

    if (canNavigateBack) {
        BackHandler(onBack = onBack)
    } else {
        // Prevent bypassing App Lock screen via back press when locked
        BackHandler(enabled = true) {}
    }

    val isSetup = state.mode != AppLockMode.UNLOCK
    val visualState = when {
        state.statusMessage != null && state.enteredCount == 0 -> PatternVisualState.ERROR
        state.enteredCount > 0 -> PatternVisualState.DRAWING
        else -> PatternVisualState.IDLE
    }

    val subtitleText = when (state.statusMessage) {
        LockStatusMessage.MIN_DOTS -> stringResource(R.string.app_lock_min_dots)
        LockStatusMessage.WRONG_PATTERN -> stringResource(R.string.app_lock_wrong_pattern)
        LockStatusMessage.MISMATCH -> stringResource(R.string.app_lock_mismatch)
        LockStatusMessage.LOCKED_OUT -> {
            val sec = state.lockoutSeconds
            val formatted = if (sec >= 60) {
                val m = sec / 60
                val s = sec % 60
                "${m}m ${s}s"
            } else {
                "${sec}s"
            }
            stringResource(R.string.app_lock_lockout, formatted)
        }
        null -> when (state.mode) {
            AppLockMode.UNLOCK -> stringResource(R.string.app_lock_draw_pattern)
            AppLockMode.SETUP_NEW -> stringResource(R.string.app_lock_set_pattern)
            AppLockMode.CONFIRM_NEW -> stringResource(R.string.app_lock_confirm_pattern)
        }
    }

    val isErrorStatus = state.statusMessage != null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        if (canNavigateBack) {
            GlassRoundButton(
                icon = PheranIcons.BackChevron,
                contentDescription = stringResource(R.string.back),
                onClick = onBack,
                testTag = "app_lock_back_button",
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .widthIn(max = 460.dp)
                .align(Alignment.Center)
        ) {
            PheranGlassPadlock(size = 96.dp)

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = stringResource(R.string.app_lock_title),
                style = PheranThemeTokens.typography.title1,
                color = colors.textPrimary
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = subtitleText,
                style = PheranThemeTokens.typography.subhead,
                color = if (isErrorStatus) colors.danger else colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("app_lock_status_text")
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 4 minimum-node indicator dots (matching Reference 4 middle)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (idx in 0 until AppLockManager.MIN_PATTERN_NODES) {
                    val lit = idx < state.enteredCount
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (lit) colors.accent else Color.Transparent)
                            .border(
                                width = 1.2.dp,
                                color = if (lit) colors.accent else colors.textTertiary,
                                shape = CircleShape
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            PatternGrid(
                enabled = state.lockoutSeconds <= 0L && !state.isVerifying,
                visualState = visualState,
                onPatternProgress = { viewModel.onPatternProgress(it) },
                onPatternComplete = { nodes ->
                    viewModel.onPatternComplete(
                        nodes = nodes,
                        onUnlocked = onUnlocked,
                        onPatternSaved = {
                            onToast(context.getString(R.string.app_lock_enabled_toast))
                            onPatternSaved()
                        }
                    )
                }
            )

            if (!isSetup) {
                Spacer(modifier = Modifier.height(24.dp))
                GlassPill(
                    label = stringResource(R.string.app_lock_forgot_pattern),
                    selected = false,
                    onClick = { showForgotConfirm = true },
                    testTag = "app_lock_forgot_button"
                )
            }
        }

        if (showForgotConfirm) {
            ConfirmSheetDialog(
                title = stringResource(R.string.app_lock_remove_title),
                body = stringResource(R.string.app_lock_remove_body),
                primaryLabel = stringResource(R.string.confirm),
                onPrimary = {
                    showForgotConfirm = false
                    val act = context.findFragmentActivity()
                    if (act == null) {
                        onToast(context.getString(R.string.app_lock_no_device_credential))
                        return@ConfirmSheetDialog
                    }
                    val bm = BiometricManager.from(act)
                    val canAuth = bm.canAuthenticate(BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                    if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
                        onToast(context.getString(R.string.app_lock_no_device_credential))
                        return@ConfirmSheetDialog
                    }
                    val executor = ContextCompat.getMainExecutor(act)
                    val prompt = BiometricPrompt(
                        act,
                        executor,
                        object : BiometricPrompt.AuthenticationCallback() {
                            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                                super.onAuthenticationSucceeded(result)
                                viewModel.recoverAndRemoveLock(onUnlocked)
                            }
                        }
                    )
                    val info = BiometricPrompt.PromptInfo.Builder()
                        .setTitle(context.getString(R.string.app_lock_title))
                        .setSubtitle(context.getString(R.string.app_lock_verify_device))
                        .setAllowedAuthenticators(BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                        .build()
                    prompt.authenticate(info)
                },
                secondaryLabel = stringResource(R.string.cancel),
                onDismiss = { showForgotConfirm = false },
                isDanger = true
            )
        }
    }
}
