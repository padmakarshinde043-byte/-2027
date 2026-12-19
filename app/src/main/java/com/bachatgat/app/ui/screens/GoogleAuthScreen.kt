package com.bachatgat.app.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bachatgat.app.R
import com.bachatgat.app.data.remote.GoogleAuthManager
import com.bachatgat.app.data.remote.GoogleSignInOutcome
import com.bachatgat.app.ui.components.pressScaleFeedback
import com.bachatgat.app.ui.i18n.MarathiBankingStrings
import com.bachatgat.app.ui.theme.FreshBlueDeepText
import com.bachatgat.app.ui.theme.FreshBluePrimary
import com.bachatgat.app.ui.theme.FreshOrangeContainer
import com.bachatgat.app.ui.theme.FreshOrangeDeepText
import com.bachatgat.app.ui.theme.FreshOrangeSecondary
import com.bachatgat.app.ui.theme.SoftGoldChampagne
import com.bachatgat.app.ui.theme.WarmGoldAccent
import com.bachatgat.app.ui.theme.WarmWhiteGoldenBg
import kotlinx.coroutines.launch

@Composable
fun GoogleAuthScreen(
    authManager: GoogleAuthManager,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = MarathiBankingStrings

    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Silent auto sign-in for returning devices so they open straight into GroupLoginScreen.
    LaunchedEffect(Unit) {
        isSigningIn = true
        when (val outcome = authManager.attemptAutoSignIn(context)) {
            is GoogleSignInOutcome.Success -> Unit
            is GoogleSignInOutcome.Cancelled,
            is GoogleSignInOutcome.NoSavedCredential -> Unit
            is GoogleSignInOutcome.Error -> errorMessage = outcome.message
        }
        isSigningIn = false
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(WarmWhiteGoldenBg, SoftGoldChampagne)
                )
            )
    ) {
        // Curved Deep Royal Blue Hero Backdrop
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .align(Alignment.TopCenter)
        ) {
            val w = size.width
            val h = size.height
            val curveDepth = 48.dp.toPx()

            val headerPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h - curveDepth)
                quadraticTo(w * 0.5f, h + curveDepth * 0.55f, 0f, h - curveDepth)
                close()
            }
            drawPath(
                path = headerPath,
                brush = Brush.verticalGradient(
                    colors = listOf(FreshBlueDeepText, FreshBluePrimary)
                )
            )
            drawCircle(
                color = WarmGoldAccent.copy(alpha = 0.14f),
                radius = w * 0.36f,
                center = Offset(w * 0.88f, h * 0.22f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = w * 0.28f,
                center = Offset(w * 0.12f, h * 0.38f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 400.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedEntryLogo(
                    isSigningIn = isSigningIn,
                    contentDescription = strings.appDisplayName
                )

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = strings.appDisplayName,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 28.sp
                    ),
                    color = FreshBlueDeepText,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(50),
                    color = FreshBluePrimary.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, WarmGoldAccent.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = strings.splashMotto,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = FreshBlueDeepText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                    )
                }

                Spacer(modifier = Modifier.height(42.dp))

                val enterInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = {
                        if (isSigningIn) return@Button
                        errorMessage = null
                        isSigningIn = true
                        scope.launch {
                            when (val outcome = authManager.signInInteractive(context)) {
                                is GoogleSignInOutcome.Success -> Unit
                                is GoogleSignInOutcome.Cancelled,
                                is GoogleSignInOutcome.NoSavedCredential -> Unit
                                is GoogleSignInOutcome.Error -> errorMessage = outcome.message
                            }
                            isSigningIn = false
                        }
                    },
                    enabled = !isSigningIn,
                    interactionSource = enterInteraction,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FreshBluePrimary,
                        contentColor = Color.White,
                        disabledContainerColor = FreshBluePrimary.copy(alpha = 0.65f),
                        disabledContentColor = Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 5.dp,
                        pressedElevation = 2.dp
                    ),
                    contentPadding = PaddingValues(horizontal = 28.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .pressScaleFeedback(enterInteraction, enabled = !isSigningIn)
                        .testTag("google_sign_in_button")
                ) {
                    if (isSigningIn) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = strings.cloudSigningInStatus,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    } else {
                        Text(
                            text = strings.googleSignInButton,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = strings.googleSignInButton,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = FreshOrangeContainer,
                        border = BorderStroke(1.dp, FreshOrangeSecondary.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = FreshOrangeDeepText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedEntryLogo(
    isSigningIn: Boolean,
    contentDescription: String
) {
    val logoModifier = if (isSigningIn) {
        val logoTransition = rememberInfiniteTransition(label = "entry_logo_anim")
        val logoRotation by logoTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "entry_logo_spin"
        )
        val logoPulse by logoTransition.animateFloat(
            initialValue = 0.97f,
            targetValue = 1.03f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100),
                repeatMode = RepeatMode.Reverse
            ),
            label = "entry_logo_pulse"
        )
        Modifier
            .size(128.dp)
            .graphicsLayer {
                scaleX = logoPulse
                scaleY = logoPulse
                rotationZ = logoRotation
            }
    } else {
        Modifier.size(128.dp)
    }

    Surface(
        shape = RoundedCornerShape(30.dp),
        color = FreshBluePrimary,
        border = BorderStroke(3.dp, WarmGoldAccent.copy(alpha = 0.9f)),
        shadowElevation = 12.dp,
        modifier = logoModifier
    ) {
        Image(
            painter = painterResource(id = R.drawable.smart_bachat_logo),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(30.dp))
        )
    }
}
