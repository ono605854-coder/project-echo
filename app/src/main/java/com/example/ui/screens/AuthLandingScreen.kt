package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.attemptAutoSignIn
import com.example.core.onGoogleSignInClicked
import com.example.model.EchoOptions
import com.example.ui.components.AudioWaveformVisualizer
import com.example.ui.components.EchoBadge
import com.example.ui.components.EchoBrandLogo
import com.example.ui.components.EchoGradientButton
import com.example.ui.components.EchoSecondaryButton
import com.example.ui.components.GlassCard
import com.example.ui.components.HostAvatar
import com.example.ui.theme.LocalEchoColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthLandingScreen(onAuthSuccess: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val scrollState = rememberScrollState()
    val echo = LocalEchoColors.current

    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    fun launchSignIn() {
        isSigningIn = true
        authError = null
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isSigningIn = false
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isSigningIn = false
                authError = msg
            },
            scope = scope,
            onAuthCancelled = { isSigningIn = false }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(echo.secondaryBackground)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            // Minimal Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                EchoBrandLogo()
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = echo.glassCard,
                    border = BorderStroke(1.dp, echo.glassBorder),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("top_sign_in_button")
                        .clickable(enabled = !isSigningIn) { launchSignIn() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Login,
                            contentDescription = "Sign in",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Sign In",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Editorial Hero Card
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(28.dp)
            ) {
                EchoBadge(
                    text = "AI PODCAST & ANIMATED VIDEO",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    icon = Icons.Rounded.AutoAwesome
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    text = stringResource(R.string.hero_headline),
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.hero_subheadline),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (authError != null) {
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = authError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))
                if (isSigningIn) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onBackground,
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Connecting Google account...",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        EchoGradientButton(
                            text = stringResource(R.string.cta_create_first_episode),
                            icon = Icons.Rounded.PlayArrow,
                            onClick = { launchSignIn() },
                            testTag = "google_sign_in_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                        EchoSecondaryButton(
                            text = stringResource(R.string.cta_explore_how),
                            onClick = { scope.launch { scrollState.animateScrollTo(780) } },
                            testTag = "explore_how_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))
                HorizontalDivider(color = echo.glassBorder, thickness = 1.dp)
                Spacer(Modifier.height(18.dp))

                // Minimalist Live Studio Preview Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AudioWaveformVisualizer(
                        isPlaying = true,
                        primaryColor = MaterialTheme.colorScheme.onBackground,
                        secondaryColor = echo.mutedText,
                        modifier = Modifier
                            .weight(1f)
                            .height(28.dp),
                        barCount = 30
                    )
                    Text(
                        text = "04:12",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Dual AI Hosts Showcase (Monochrome Grayscale Portraits)
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(24.dp)
            ) {
                Text(
                    text = "Two distinct AI hosts",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Natural back-and-forth explanations instead of textbook narration.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(echo.secondaryBackground)
                            .border(1.dp, echo.glassBorder, RoundedCornerShape(12.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HostAvatar(
                            imageRes = R.drawable.img_host_nova,
                            name = "Dr. Nova",
                            accentColor = echo.hostAAccent,
                            isSpeaking = false,
                            size = 52.dp
                        )
                        Text("Dr. Nova", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Warm educator who unpacks complex ideas with accurate examples.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(echo.secondaryBackground)
                            .border(1.dp, echo.glassBorder, RoundedCornerShape(12.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HostAvatar(
                            imageRes = R.drawable.img_host_kai,
                            name = "Kai",
                            accentColor = echo.hostBAccent,
                            isSpeaking = false,
                            size = 52.dp
                        )
                        Text("Kai", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Curious co-host who asks sharp questions and simplifies jargon.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // How It Works
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "How it works",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(2.dp))
                FeatureStepCard(
                    step = "01",
                    title = "Upload & OCR anything",
                    desc = "Drop PDFs, scanned images, TXT files, or pasted notes. Multimodal Gemini preserves formulas and diagrams.",
                    icon = Icons.Rounded.UploadFile
                )
                FeatureStepCard(
                    step = "02",
                    title = "Two-host dialogue",
                    desc = "Review and edit the AI-generated script before synthesizing dual-voice audio with synchronized transcripts.",
                    icon = Icons.Rounded.GraphicEq
                )
                FeatureStepCard(
                    step = "03",
                    title = "Animated video studio",
                    desc = "Programmatic concept maps, flow diagrams, and formula spotlights synced to narration and subtitles.",
                    icon = Icons.Rounded.MovieCreation
                )
                FeatureStepCard(
                    step = "04",
                    title = "Learning center",
                    desc = "Flashcards, multiple-choice quizzes, and source-grounded Ask AI chat distinguishing facts from context.",
                    icon = Icons.Rounded.Quiz
                )
            }

            // Multilingual Support
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(22.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = "Multilingual learning",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("Multilingual learning", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EchoOptions.languages.forEach { lang ->
                        EchoBadge(text = lang, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Sample Testimonial
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = echo.cardAlt,
                contentPadding = PaddingValues(22.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Learner impressions", style = MaterialTheme.typography.titleMedium)
                    EchoBadge(text = "SAMPLE", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "\"Turning my 18-page thermodynamics PDF into a calm 5-minute conversation with formula diagrams cut my revision time in half.\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Maya R., Engineering Student (Sample)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // FAQ Accordion
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Frequently asked questions", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(2.dp))
                FaqItem(
                    q = "Does Project Echo fabricate facts outside my notes?",
                    a = "Every summary, script, quiz, and Q&A answer is grounded in your uploaded source material. Ambiguous or missing parts are flagged explicitly."
                )
                FaqItem(
                    q = "Which document types work on Android?",
                    a = "PDFs (rendered visually for OCR & formula accuracy), JPG/PNG images via the zero-permission Photo Picker, UTF-8 TXT/MD files, and pasted text."
                )
                FaqItem(
                    q = "How are the two podcast voices generated?",
                    a = "Project Echo assigns two distinct voices, pitches, and speaking cadences using Android's TextToSpeech engine with live turn-by-turn transcript sync."
                )
            }

            // Quiet Tier Note
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = echo.success,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("Studio Tier (Active Build)", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Includes Google Sign-In, synced Firestore library, multimodal Gemini analysis via Firebase AI Logic, dual-voice podcast studio, and animated video scene editor. Standard cloud free-tier quotas apply.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "Project Echo  •  Privacy-first AI learning platform",
                style = MaterialTheme.typography.bodySmall,
                color = echo.mutedText,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun FeatureStepCard(
    step: String,
    title: String,
    desc: String,
    icon: ImageVector
) {
    val echo = LocalEchoColors.current
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(echo.secondaryBackground)
                    .border(1.dp, echo.glassBorder, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    "STEP $step",
                    style = MaterialTheme.typography.labelSmall,
                    color = echo.mutedText
                )
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun FaqItem(q: String, a: String) {
    var expanded by remember { mutableStateOf(false) }
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = { expanded = !expanded },
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = q,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Collapse answer" else "Expand answer",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        AnimatedVisibility(visible = expanded) {
            Text(
                text = a,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}
