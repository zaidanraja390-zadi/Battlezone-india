package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.LocalArtImage
import com.example.ui.components.TacticalPrimaryButton
import com.example.ui.components.TacticalTopBar
import com.example.ui.components.TagBadge
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.TacticalBlue
import com.example.ui.theme.TacticalOrange
import com.example.ui.theme.TacticalRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val pulse by rememberInfiniteTransition(label = "splash").animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "alpha",
    )
    LaunchedEffect(Unit) {
        delay(1250L)
        onFinished()
    }
    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        LocalArtImage(
            resId = R.drawable.img_map_kaveri,
            contentDescription = stringResource(R.string.cd_hero_art),
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ObsidianBg.copy(alpha = 0.45f),
                            ObsidianBg.copy(alpha = 0.30f),
                            ObsidianBg.copy(alpha = 0.90f),
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 32.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LocalArtImage(
                resId = R.drawable.img_brand_logo,
                contentDescription = stringResource(R.string.cd_hero_art),
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                modifier = Modifier
                    .size(180.dp)
                    .alpha(pulse),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "INITIALIZING COMBAT SYSTEMS...",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
        }
    }
}

@Composable
fun LoadingScreen(
    title: String = "LOADING BATTLEFIELD",
    subtitle: String = "Preparing terrain, shaders, and tactical AI...",
    onFinished: () -> Unit,
) {
    var progress by remember { mutableFloatStateOf(0.08f) }
    val tips = listOf(
        "Stay inside the electric-blue safe zone to avoid bleed damage.",
        "Aim down sights (ADS) to tighten weapon spread for long-range fights.",
        "Bridges cross the river safely — watch for ridges on both banks.",
        "Swap between Assault, SMG, and Shotgun based on cover distance.",
    )
    val tip = remember { tips.random() }

    LaunchedEffect(Unit) {
        val steps = 18
        for (i in 1..steps) {
            progress = i.toFloat() / steps
            delay(55L)
        }
        delay(100L)
        onFinished()
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        LocalArtImage(
            resId = R.drawable.img_map_kaveri,
            contentDescription = stringResource(R.string.cd_map_preview),
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg.copy(alpha = 0.72f))
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(title, style = MaterialTheme.typography.displayMedium, color = TextPrimary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = TextSecondary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(28.dp))
            Box(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(SlateCard)
                    .border(1.dp, SteelBorder, RoundedCornerShape(5.dp)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(10.dp)
                        .background(Brush.horizontalGradient(listOf(TacticalOrange, TacticalBlue))),
                )
            }
            Spacer(Modifier.height(10.dp))
            Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = TacticalOrange)
            Spacer(Modifier.height(26.dp))
            Text(
                text = "TIP: $tip",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 440.dp),
            )
        }
    }
}

@Composable
fun WelcomeScreen(
    onGuestPlay: () -> Unit,
    onLogin: () -> Unit,
    onRegister: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        LocalArtImage(
            resId = R.drawable.img_map_thar,
            contentDescription = stringResource(R.string.cd_hero_art),
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            ObsidianBg.copy(alpha = 0.90f),
                            ObsidianBg.copy(alpha = 0.55f),
                            ObsidianBg.copy(alpha = 0.85f),
                        )
                    )
                )
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 28.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Column(
                modifier = Modifier.weight(1.1f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start,
            ) {
                LocalArtImage(
                    resId = R.drawable.img_brand_logo,
                    contentDescription = stringResource(R.string.cd_hero_art),
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                    modifier = Modifier.size(132.dp),
                )
                Spacer(Modifier.height(6.dp))
                TagBadge("Offline Ready • 3D Survival", TacticalBlue)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Explore valleys, desert forts, and snowy ridges. Gear up, outsmart tactical AI, and survive the shrinking zone.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                )
            }
            Column(
                modifier = Modifier.weight(0.9f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TacticalPrimaryButton(
                    text = "Play as Guest",
                    icon = Icons.Default.PlayArrow,
                    onClick = onGuestPlay,
                    modifier = Modifier.fillMaxWidth().testTag("welcome_guest_button"),
                )
                OutlinedButton(
                    onClick = onLogin,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("welcome_login_button"),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    androidx.compose.material3.Icon(Icons.Default.Login, contentDescription = null, tint = TacticalBlue)
                    Spacer(Modifier.size(6.dp))
                    Text("LOGIN", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                }
                OutlinedButton(
                    onClick = onRegister,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("welcome_register_button"),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    androidx.compose.material3.Icon(Icons.Default.PersonAdd, contentDescription = null, tint = TacticalOrange)
                    Spacer(Modifier.size(6.dp))
                    Text("REGISTER", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                }
            }
        }
    }
}

@Composable
fun LoginScreen(
    onBack: () -> Unit,
    onLoginSubmit: (String, String) -> String?,
    onGoRegister: () -> Unit,
    onSuccess: () -> Unit,
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0C1424), ObsidianBg)))
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TacticalTopBar(title = "Sign In", subtitle = "Local profile account", onBack = onBack)
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                androidx.compose.material3.Icon(Icons.Default.Shield, contentDescription = null, tint = TacticalBlue)
                Text("Local storage sign-in — no cloud account required yet.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            OutlinedTextField(
                value = email,
                onValueChange = { email = it; errorMsg = null },
                label = { Text("Email") },
                singleLine = true,
                colors = textFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("login_email_input"),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it; errorMsg = null },
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                colors = textFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("login_password_input"),
            )
            if (errorMsg != null) {
                Text(errorMsg!!, color = TacticalRed, style = MaterialTheme.typography.bodyMedium)
            }
            TacticalPrimaryButton(
                text = "Enter Lobby",
                icon = Icons.Default.Login,
                onClick = {
                    val err = onLoginSubmit(email, password)
                    if (err != null) errorMsg = err else onSuccess()
                },
                modifier = Modifier.fillMaxWidth().testTag("login_submit_button"),
            )
            OutlinedButton(
                onClick = onGoRegister,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(8.dp),
            ) {
                Text("CREATE NEW ACCOUNT", color = TacticalBlue, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun RegisterScreen(
    onBack: () -> Unit,
    onRegisterSubmit: (String, String, String) -> String?,
    onSuccess: () -> Unit,
) {
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0C1424), ObsidianBg)))
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TacticalTopBar(title = "Register", subtitle = "Create your operative profile", onBack = onBack)
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            OutlinedTextField(
                value = username,
                onValueChange = { username = it; errorMsg = null },
                label = { Text("Operative Username") },
                singleLine = true,
                colors = textFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("register_username_input"),
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it; errorMsg = null },
                label = { Text("Email") },
                singleLine = true,
                colors = textFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("register_email_input"),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it; errorMsg = null },
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                colors = textFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("register_password_input"),
            )
            if (errorMsg != null) {
                Text(errorMsg!!, color = TacticalRed, style = MaterialTheme.typography.bodyMedium)
            }
            TacticalPrimaryButton(
                text = "Create Operative",
                icon = Icons.Default.PersonAdd,
                onClick = {
                    val err = onRegisterSubmit(username, email, password)
                    if (err != null) errorMsg = err else onSuccess()
                },
                modifier = Modifier.fillMaxWidth().testTag("register_submit_button"),
            )
        }
    }
}

@Composable
private fun textFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedBorderColor = TacticalOrange,
    unfocusedBorderColor = SteelBorder,
    focusedLabelColor = TacticalOrange,
    unfocusedLabelColor = TextSecondary,
    cursorColor = TacticalOrange,
    focusedContainerColor = SlateCard.copy(alpha = 0.7f),
    unfocusedContainerColor = SlateCard.copy(alpha = 0.5f),
)
