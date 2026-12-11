package com.bachatgat.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bachatgat.app.R
import com.bachatgat.app.data.remote.GoogleAuthManager
import com.bachatgat.app.data.remote.GoogleSignInOutcome
import com.bachatgat.app.ui.components.GoogleGIcon
import com.bachatgat.app.ui.components.pressScaleFeedback
import com.bachatgat.app.ui.i18n.MarathiBankingStrings
import com.bachatgat.app.ui.theme.CrispInkPrimary
import com.bachatgat.app.ui.theme.CrispInkSecondary
import com.bachatgat.app.ui.theme.FreshBlueDeepText
import com.bachatgat.app.ui.theme.FreshBlueLightContainer
import com.bachatgat.app.ui.theme.FreshBluePrimary
import com.bachatgat.app.ui.theme.FreshGreenAccent
import com.bachatgat.app.ui.theme.FreshGreenContainer
import com.bachatgat.app.ui.theme.FreshOrangeContainer
import com.bachatgat.app.ui.theme.FreshOrangeDeepText
import com.bachatgat.app.ui.theme.FreshOrangeSecondary
import com.bachatgat.app.ui.theme.PureWhiteSurface
import com.bachatgat.app.ui.theme.SoftGoldBorder
import com.bachatgat.app.ui.theme.SoftWarmOutline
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

    // Silent auto sign-in for returning users with a previously authorized Google account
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
            .background(WarmWhiteGoldenBg)
    ) {
        // Curved Deep Royal Blue Fintech Hero Header Backdrop
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(225.dp)
                .align(Alignment.TopCenter)
        ) {
            val w = size.width
            val h = size.height
            val curveDepth = 38.dp.toPx()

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
            // Subtle decorative saffron-gold arc highlight
            drawCircle(
                color = WarmGoldAccent.copy(alpha = 0.14f),
                radius = w * 0.34f,
                center = Offset(w * 0.88f, h * 0.20f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = w * 0.26f,
                center = Offset(w * 0.12f, h * 0.35f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                // Welcome Header Text over Royal Blue Curve
                Text(
                    text = strings.organizationName,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(50),
                    color = WarmGoldAccent.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, WarmGoldAccent.copy(alpha = 0.7f))
                ) {
                    Text(
                        text = strings.splashMotto,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color(0xFFFEF3C7),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Elevated Circular Logo Badge overlapping curved header bottom
                Surface(
                    shape = CircleShape,
                    color = PureWhiteSurface,
                    border = BorderStroke(3.dp, WarmGoldAccent.copy(alpha = 0.75f)),
                    shadowElevation = 10.dp,
                    modifier = Modifier.size(104.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.maratha_seva_sangh_logo),
                        contentDescription = strings.organizationName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(5.dp)
                            .clip(CircleShape)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Main Fintech Auth Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
                    border = BorderStroke(1.dp, SoftGoldBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = null,
                                tint = FreshBluePrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.cloudSignInTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = CrispInkPrimary,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = strings.cloudSignInSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = CrispInkSecondary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // 3 Security Bullet Points as Lightweight Info-Cards / Pills
                        FeatureInfoPillCard(
                            icon = Icons.Outlined.CloudDone,
                            iconTint = FreshBluePrimary,
                            badgeContainer = FreshBlueLightContainer,
                            text = strings.cloudFeatureBackup
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FeatureInfoPillCard(
                            icon = Icons.Outlined.Savings,
                            iconTint = FreshGreenAccent,
                            badgeContainer = FreshGreenContainer,
                            text = strings.cloudFeatureQuotaSafe
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FeatureInfoPillCard(
                            icon = Icons.Outlined.Shield,
                            iconTint = FreshOrangeSecondary,
                            badgeContainer = FreshOrangeContainer,
                            text = strings.cloudFeatureRoleProtection
                        )

                        if (!errorMessage.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(14.dp))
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
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Sleek Standard Google Sign-In Android Pill Button
                        val signInInteraction = remember { MutableInteractionSource() }
                        ElevatedButton(
                            onClick = {
                                if (isSigningIn) return@ElevatedButton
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
                            interactionSource = signInInteraction,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.elevatedButtonColors(
                                containerColor = PureWhiteSurface,
                                contentColor = CrispInkPrimary,
                                disabledContainerColor = WarmWhiteGoldenBg,
                                disabledContentColor = CrispInkSecondary
                            ),
                            elevation = ButtonDefaults.elevatedButtonElevation(
                                defaultElevation = 4.dp,
                                pressedElevation = 1.dp
                            ),
                            border = BorderStroke(1.2.dp, SoftWarmOutline),
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .pressScaleFeedback(signInInteraction, enabled = !isSigningIn)
                                .testTag("google_sign_in_button")
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    color = FreshBluePrimary,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = strings.cloudSigningInStatus,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = FreshBluePrimary
                                )
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = PureWhiteSurface,
                                    border = BorderStroke(0.5.dp, SoftGoldBorder),
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        GoogleGIcon(modifier = Modifier.size(18.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = strings.googleSignInButton,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = CrispInkPrimary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FreshBlueLightContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, FreshBluePrimary.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.cloudPrivacyFooter,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = FreshBlueDeepText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun FeatureInfoPillCard(
    icon: ImageVector,
    iconTint: Color,
    badgeContainer: Color,
    text: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = WarmWhiteGoldenBg,
        border = BorderStroke(1.dp, SoftGoldBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = badgeContainer,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(11.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = CrispInkPrimary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
