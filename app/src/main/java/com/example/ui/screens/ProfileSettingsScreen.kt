package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.EchoOptions
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.EchoBadge
import com.example.ui.components.EchoGradientButton
import com.example.ui.components.GlassCard
import com.example.ui.components.echoMonochromeChipColors
import com.example.ui.theme.LocalEchoColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSettingsScreen(
    profileState: UiState<UserProfile?>,
    episodesCount: Int,
    foldersCount: Int,
    currentThemeMode: String,
    onThemeChange: (String) -> Unit,
    onUpdateDisplayName: (String) -> Unit,
    onSaveDefaults: (String, String, Long) -> Unit,
    onSignOut: () -> Unit
) {
    val echo = LocalEchoColors.current
    val profile = (profileState as? UiState.Success)?.data
    var displayName by remember(profile?.displayName) { mutableStateOf(profile?.displayName.orEmpty()) }
    var lang by remember(profile?.defaultLanguage) { mutableStateOf(profile?.defaultLanguage ?: "English") }
    var diff by remember(profile?.defaultDifficulty) { mutableStateOf(profile?.defaultDifficulty ?: "Intermediate") }
    var dur by remember(profile?.defaultDurationMinutes) { mutableLongStateOf(profile?.defaultDurationMinutes ?: 5L) }
    val chipColors = echoMonochromeChipColors()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(echo.secondaryBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "PROFILE & SETTINGS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Account & Studio",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            // Account Header Card
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(echo.primaryButtonBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Person,
                                contentDescription = "User avatar",
                                tint = echo.primaryButtonContent,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                profile?.displayName?.ifBlank { "Learner" } ?: "Learner",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                profile?.email.orEmpty().ifBlank { "Signed in with Google" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            EchoBadge(
                                text = "GOOGLE AUTH VERIFIED",
                                color = echo.success,
                                icon = Icons.Rounded.Verified
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = echo.glassBorder)
                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it.take(60) },
                            label = { Text("Display Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = echo.glassCard,
                                unfocusedContainerColor = echo.glassCard,
                                focusedBorderColor = MaterialTheme.colorScheme.onBackground,
                                unfocusedBorderColor = echo.glassBorder
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        EchoGradientButton(
                            text = "Save",
                            onClick = { onUpdateDisplayName(displayName) },
                            enabled = displayName.isNotBlank(),
                            modifier = Modifier.width(96.dp)
                        )
                    }
                }
            }

            // Appearance Theme Switcher
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Appearance", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Switch between light grey-and-white and complementary charcoal dark mode.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple("LIGHT", "Light", Icons.Outlined.LightMode),
                            Triple("DARK", "Dark", Icons.Outlined.DarkMode),
                            Triple("SYSTEM", "System", Icons.Outlined.SettingsBrightness)
                        ).forEach { (mode, label, icon) ->
                            val selected = currentThemeMode.equals(mode, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                onClick = { onThemeChange(mode) },
                                colors = chipColors,
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = echo.glassBorder,
                                    selectedBorderColor = echo.primaryButtonBg
                                ),
                                leadingIcon = {
                                    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(label) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_${mode.lowercase()}_chip")
                            )
                        }
                    }
                }
            }

            // Studio Default Preferences
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Default Studio Preferences", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "DEFAULT LANGUAGE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EchoOptions.languages.forEach { l ->
                            val selected = lang == l
                            FilterChip(
                                selected = selected,
                                onClick = { lang = l },
                                colors = chipColors,
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = echo.glassBorder,
                                    selectedBorderColor = echo.primaryButtonBg
                                ),
                                label = { Text(l) }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "DIFFICULTY & LENGTH",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EchoOptions.difficulties.forEach { d ->
                            val selected = diff == d
                            FilterChip(
                                selected = selected,
                                onClick = { diff = d },
                                colors = chipColors,
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = echo.glassBorder,
                                    selectedBorderColor = echo.primaryButtonBg
                                ),
                                label = { Text(d) }
                            )
                        }
                        EchoOptions.durations.forEach { m ->
                            val selected = dur == m.toLong()
                            FilterChip(
                                selected = selected,
                                onClick = { dur = m.toLong() },
                                colors = chipColors,
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = echo.glassBorder,
                                    selectedBorderColor = echo.primaryButtonBg
                                ),
                                label = { Text("${m}m") }
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    EchoGradientButton(
                        text = "Save Studio Defaults",
                        onClick = { onSaveDefaults(lang, diff, dur) },
                        testTag = "save_defaults_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Usage & Plan Transparency
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Usage & Cloud Plan", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "$episodesCount",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Episodes Saved",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "${profile?.totalStudyMinutes ?: 0L}m",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Audio Minutes",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "$foldersCount",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Folders",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = echo.glassBorder)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Powered by Firebase AI Logic, Cloud Firestore, and Credential Manager Google Sign-In. API keys are never exposed in client code. Standard Firebase Spark free-tier quotas apply.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Sign Out
            item {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, echo.glassBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = echo.glassCard,
                        contentColor = echo.danger
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        tint = echo.danger,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out", color = echo.danger, style = MaterialTheme.typography.labelLarge)
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
