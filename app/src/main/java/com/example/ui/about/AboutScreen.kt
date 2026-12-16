package com.example.ui.about

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.components.GlassLevel
import com.example.ui.components.GlassRoundButton
import com.example.ui.components.GlassSurface
import com.example.ui.components.SettingsDivider
import com.example.ui.components.SettingsGroup
import com.example.ui.components.SettingsGroupRow
import com.example.ui.icons.PheranIcons
import com.example.ui.icons.PheranOrangePlayMark
import com.example.ui.theme.PheranThemeTokens

@Composable
fun AboutScreen(
    bottomInsetPadding: Dp,
    onBack: () -> Unit,
    onCheckLibrary: () -> Unit,
    onOpenLicences: () -> Unit
) {
    val context = LocalContext.current
    val colors = PheranThemeTokens.colors

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // Top bar matching Reference 4, left
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            GlassRoundButton(
                icon = PheranIcons.BackChevron,
                contentDescription = stringResource(R.string.back),
                onClick = onBack,
                testTag = "about_back_button"
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = stringResource(R.string.about_title),
                    style = PheranThemeTokens.typography.title1,
                    color = colors.textPrimary
                )
            }
            GlassRoundButton(
                icon = PheranIcons.ScanCheck,
                contentDescription = stringResource(R.string.check_library),
                onClick = onCheckLibrary,
                testTag = "about_check_library_button"
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 8.dp,
                bottom = bottomInsetPadding + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            // Large Identity Card
            item {
                GlassSurface(
                    level = GlassLevel.HIGH,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp)
                    ) {
                        PheranOrangePlayMark(size = 84.dp)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.app_name),
                            style = PheranThemeTokens.typography.largeTitle,
                            color = colors.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.app_subtitle),
                            style = PheranThemeTokens.typography.body,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.about_tagline),
                            style = PheranThemeTokens.typography.subhead,
                            color = colors.textTertiary
                        )
                    }
                }
            }

            // Version & Build Card
            item {
                SettingsGroup(modifier = Modifier.widthIn(max = 600.dp)) {
                    SettingsGroupRow(
                        title = stringResource(R.string.version_label),
                        value = BuildConfig.VERSION_NAME
                    )
                    SettingsDivider()
                    SettingsGroupRow(
                        title = stringResource(R.string.build_label),
                        value = BuildConfig.BUILD_NUMBER.toString()
                    )
                }
            }

            // Action Links Card
            item {
                val supportEmail = stringResource(R.string.support_email)
                val shareAppText = stringResource(R.string.share_app_text)
                val privacyUrl = stringResource(R.string.privacy_policy_url)
                val termsUrl = stringResource(R.string.terms_url)

                SettingsGroup(modifier = Modifier.widthIn(max = 600.dp)) {
                    SettingsGroupRow(
                        title = stringResource(R.string.rate_us),
                        leadingIcon = PheranIcons.Star,
                        onClick = {
                            val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${context.packageName}"))
                            val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}"))
                            runCatching { context.startActivity(market) }.onFailure {
                                runCatching { context.startActivity(web) }
                            }
                        }
                    )
                    SettingsDivider()
                    SettingsGroupRow(
                        title = stringResource(R.string.share_app),
                        leadingIcon = PheranIcons.Share,
                        onClick = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareAppText)
                            }
                            runCatching { context.startActivity(Intent.createChooser(share, shareAppText)) }
                        }
                    )
                    SettingsDivider()
                    SettingsGroupRow(
                        title = stringResource(R.string.feedback),
                        leadingIcon = PheranIcons.Feedback,
                        onClick = {
                            val mail = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:$supportEmail")
                                putExtra(Intent.EXTRA_SUBJECT, "Pheran Feedback (v${BuildConfig.VERSION_NAME})")
                            }
                            runCatching { context.startActivity(mail) }
                        }
                    )
                    SettingsDivider()
                    SettingsGroupRow(
                        title = stringResource(R.string.privacy_policy),
                        leadingIcon = PheranIcons.Shield,
                        onClick = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(privacyUrl))) }
                        }
                    )
                    SettingsDivider()
                    SettingsGroupRow(
                        title = stringResource(R.string.terms_of_service),
                        leadingIcon = PheranIcons.Terms,
                        onClick = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(termsUrl))) }
                        }
                    )
                    SettingsDivider()
                    SettingsGroupRow(
                        title = stringResource(R.string.open_source_licences),
                        leadingIcon = PheranIcons.Info,
                        onClick = onOpenLicences,
                        testTag = "about_licences_row"
                    )
                }
            }

            // Footer pill
            item {
                val footerText = stringResource(R.string.made_with_love)
                GlassSurface(
                    level = GlassLevel.LOW,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp, horizontal = 20.dp)
                    ) {
                        val heartIdx = footerText.indexOf('♥')
                        if (heartIdx >= 0) {
                            Text(
                                text = buildAnnotatedString {
                                    append(footerText.substring(0, heartIdx))
                                    withStyle(SpanStyle(color = colors.accentText)) {
                                        append("♥")
                                    }
                                    append(footerText.substring(heartIdx + 1))
                                },
                                style = PheranThemeTokens.typography.subhead,
                                color = colors.textSecondary
                            )
                        } else {
                            Text(
                                text = footerText,
                                style = PheranThemeTokens.typography.subhead,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OpenSourceLicencesScreen(
    bottomInsetPadding: Dp,
    onBack: () -> Unit
) {
    val colors = PheranThemeTokens.colors
    BackHandler(onBack = onBack)

    val libraries = listOf(
        "AndroidX Media3 (ExoPlayer, Session, UI)" to "Apache License 2.0",
        "AndroidX Jetpack Compose & Material 3" to "Apache License 2.0",
        "AndroidX Room, Navigation, DataStore, Lifecycle, Biometric, Window" to "Apache License 2.0",
        "Kotlin & Kotlinx Coroutines / Serialization" to "Apache License 2.0",
        "Coil Image Loading" to "Apache License 2.0",
        "Inter Typeface (Rasmus Andersson)" to "SIL Open Font License 1.1"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            GlassRoundButton(
                icon = PheranIcons.BackChevron,
                contentDescription = stringResource(R.string.back),
                onClick = onBack
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.open_source_licences),
                style = PheranThemeTokens.typography.title1,
                color = colors.textPrimary
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 8.dp,
                bottom = bottomInsetPadding + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                SettingsGroup(modifier = Modifier.widthIn(max = 600.dp)) {
                    libraries.forEachIndexed { idx, (name, licence) ->
                        if (idx > 0) SettingsDivider()
                        SettingsGroupRow(title = name, subtitle = licence)
                    }
                }
            }
        }
    }
}
