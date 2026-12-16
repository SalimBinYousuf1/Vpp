package com.example.ui.splash

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.ProgressRing
import com.example.ui.icons.PheranGlassLogoMark
import com.example.ui.theme.PheranBackgroundArt
import com.example.ui.theme.PheranThemeTokens
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onInitialize: suspend () -> Unit,
    onFinished: () -> Unit
) {
    val colors = PheranThemeTokens.colors
    val typo = PheranThemeTokens.typography

    LaunchedEffect(Unit) {
        val start = System.currentTimeMillis()
        onInitialize()
        val elapsed = System.currentTimeMillis() - start
        if (elapsed < 1200L) {
            delay(1200L - elapsed)
        }
        onFinished()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        PheranBackgroundArt()
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            val h = maxHeight
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Spacer(modifier = Modifier.height((h * 0.24f).coerceAtLeast(48.dp)))
                PheranGlassLogoMark(size = 120.dp)
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = typo.display,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.app_subtitle),
                    style = typo.body,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(40.dp))
                Text(
                    text = stringResource(R.string.splash_tagline),
                    style = typo.caption.copy(letterSpacing = 2.sp),
                    color = colors.textTertiary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height((h * 0.14f).coerceAtLeast(36.dp)))
                ProgressRing(
                    size = 28.dp,
                    strokeWidth = 3.dp,
                    modifier = Modifier.testTag("splash_progress_ring")
                )
            }
        }
    }
}

@Composable
fun PermissionOnboardingScreen(
    onPermissionResult: (Boolean) -> Unit,
    onFolderSelected: (Uri) -> Unit
) {
    val colors = PheranThemeTokens.colors
    val typo = PheranThemeTokens.typography

    val mediaPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_VIDEO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onPermissionResult(granted)
    }

    val folderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            onFolderSelected(uri)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        PheranBackgroundArt()
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
        ) {
            PheranGlassLogoMark(size = 96.dp)
            Spacer(modifier = Modifier.height(28.dp))
            Text(
                text = stringResource(R.string.permission_title),
                style = typo.title1,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.permission_body),
                style = typo.body,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(36.dp))
            GlassPrimaryButton(
                label = stringResource(R.string.permission_allow),
                onClick = { permissionLauncher.launch(mediaPermission) },
                filledAccent = true,
                modifier = Modifier.fillMaxWidth(),
                testTag = "permission_allow_button"
            )
            Spacer(modifier = Modifier.height(12.dp))
            GlassPrimaryButton(
                label = stringResource(R.string.permission_choose_folder),
                onClick = { folderLauncher.launch(null) },
                filledAccent = false,
                modifier = Modifier.fillMaxWidth(),
                testTag = "permission_folder_button"
            )
        }
    }
}
