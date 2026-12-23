package com.bachatgat.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ContactSupport
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bachatgat.app.R
import com.bachatgat.app.ui.components.GoldenGlowLogoBadge
import com.bachatgat.app.ui.components.fintechTextFieldColors
import com.bachatgat.app.ui.i18n.LocalAppStrings
import com.bachatgat.app.ui.theme.CrispInkPrimary
import com.bachatgat.app.ui.theme.CrispInkSecondary
import com.bachatgat.app.ui.theme.FreshBlueDeepText
import com.bachatgat.app.ui.theme.FreshBlueLightContainer
import com.bachatgat.app.ui.theme.FreshBluePrimary
import com.bachatgat.app.ui.theme.FreshGreenAccent
import com.bachatgat.app.ui.theme.FreshGreenContainer
import com.bachatgat.app.ui.theme.FreshGreenDeepText
import com.bachatgat.app.ui.theme.FreshOrangeContainer
import com.bachatgat.app.ui.theme.FreshOrangeDeepText
import com.bachatgat.app.ui.theme.FreshOrangeSecondary
import com.bachatgat.app.ui.theme.GoldenGlowCore
import com.bachatgat.app.ui.theme.PureWhiteSurface
import com.bachatgat.app.ui.theme.RoyalMaroonAccent
import com.bachatgat.app.ui.theme.SoftGoldBorder
import com.bachatgat.app.ui.theme.SoftGoldChampagne
import com.bachatgat.app.ui.theme.WarmGoldAccent
import com.bachatgat.app.ui.theme.WarmWhiteGoldenBg
import com.bachatgat.app.ui.viewmodel.BachatGatUiState
import com.bachatgat.app.ui.viewmodel.OfficerAuthResult
import kotlinx.coroutines.launch

private enum class LoginFooterDestination { HOME, ABOUT, CONTACT }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupLoginScreen(
    uiState: BachatGatUiState,
    snackbarHostState: SnackbarHostState,
    onSearchGroup: (String, () -> Unit) -> Unit,
    onLoginMember: suspend (groupCode: String, memberId: String, password: String) -> OfficerAuthResult,
    onOpenSuperAdminDialog: () -> Unit = {},
    onUnlockSuperAdminPin: suspend (pin: String, confirmPin: String?, setupKey: String?) -> OfficerAuthResult,
    onShareApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var footerDestination by remember { mutableStateOf(LoginFooterDestination.HOME) }

    var groupCodeInput by remember { mutableStateOf("") }
    var selectedMemberId by remember { mutableStateOf<String?>(null) }
    var memberDropdownExpanded by remember { mutableStateOf(false) }
    var memberPassword by remember { mutableStateOf("") }
    var showMemberPassword by remember { mutableStateOf(false) }

    var loginError by remember { mutableStateOf<String?>(null) }
    var isLoggingIn by remember { mutableStateOf(false) }

    var showGroupFoundDialog by remember { mutableStateOf(false) }
    var showForgotCodeDialog by remember { mutableStateOf(false) }

    // Hidden Super Admin multi-tap gesture state (completely invisible to regular users)
    var secretTapCount by remember { mutableIntStateOf(0) }
    var lastSecretTapMillis by remember { mutableLongStateOf(0L) }
    var showSuperAdminPinDialog by remember { mutableStateOf(false) }

    val preview = uiState.searchedGroupPreview
    val membersInPreview = remember(preview?.group?.id, preview?.members) {
        com.bachatgat.app.ui.viewmodel.BachatGatViewModel.sortMembersCanonically(
            preview?.members.orEmpty()
        )
    }

    LaunchedEffect(preview?.group?.id, membersInPreview.size) {
        if (preview != null && selectedMemberId != null && membersInPreview.none { it.id == selectedMemberId }) {
            selectedMemberId = null
        }
    }

    val isBusy = uiState.isSearchingGroup || isLoggingIn

    if (footerDestination == LoginFooterDestination.ABOUT) {
        AboutUsScreen(
            onBack = { footerDestination = LoginFooterDestination.HOME }
        )
        return
    }
    if (footerDestination == LoginFooterDestination.CONTACT) {
        ContactUsScreen(
            onShareApp = onShareApp,
            onBack = { footerDestination = LoginFooterDestination.HOME }
        )
        return
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = WarmWhiteGoldenBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Surface(
                color = PureWhiteSurface,
                shadowElevation = 6.dp
            ) {
                Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                    HorizontalDivider(color = SoftGoldBorder, thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LoginBottomBarButton(
                            icon = Icons.Outlined.Home,
                            label = strings.summaryTab,
                            selected = footerDestination == LoginFooterDestination.HOME,
                            onClick = { footerDestination = LoginFooterDestination.HOME },
                            testTag = "login_footer_home"
                        )
                        LoginBottomBarButton(
                            icon = Icons.Outlined.Info,
                            label = strings.aboutUsTitle,
                            selected = false,
                            onClick = { footerDestination = LoginFooterDestination.ABOUT },
                            testTag = "login_footer_about"
                        )
                        LoginBottomBarButton(
                            icon = Icons.AutoMirrored.Outlined.ContactSupport,
                            label = strings.contactUsTitle,
                            selected = false,
                            onClick = { footerDestination = LoginFooterDestination.CONTACT },
                            testTag = "login_footer_contact"
                        )
                        LoginBottomBarButton(
                            icon = Icons.Outlined.Share,
                            label = strings.shareAppTitle,
                            selected = false,
                            onClick = onShareApp,
                            testTag = "login_footer_share"
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .statusBarsPadding(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. संचय समृद्धी Hero Card with Golden-Glow Logo & Prosperity Ribbon
                item(key = "login_hero") {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = FreshBluePrimary),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(FreshBlueDeepText, FreshBluePrimary)
                                    )
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                GoldenGlowCore,
                                                FreshOrangeSecondary,
                                                RoyalMaroonAccent,
                                                GoldenGlowCore
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                            AnimatedBusyLogo(
                                isBusy = isBusy,
                                contentDescription = strings.appDisplayName,
                                onTap = {
                                    val now = System.currentTimeMillis()
                                    if (now - lastSecretTapMillis > 2500L) {
                                        secretTapCount = 1
                                    } else {
                                        secretTapCount++
                                    }
                                    lastSecretTapMillis = now
                                    if (secretTapCount >= 5) {
                                        secretTapCount = 0
                                        onOpenSuperAdminDialog()
                                        showSuperAdminPinDialog = true
                                    }
                                }
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = strings.appDisplayName,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 24.sp
                                ),
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, WarmGoldAccent.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = strings.splashMotto,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = FreshOrangeContainer,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                                )
                            }
                            }
                        }
                    }
                }

                // 2. Single Unified Login Card (Group Code -> Search -> Select Name -> Password -> Login)
                item(key = "unified_login_card") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
                        border = BorderStroke(1.dp, SoftGoldBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = strings.memberLoginButton,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = FreshBlueDeepText
                            )

                            // Group Code + Search Button Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = groupCodeInput,
                                    onValueChange = {
                                        groupCodeInput = it.uppercase()
                                        loginError = null
                                    },
                                    label = { Text(strings.groupCodeInputLabel) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Characters
                                    ),
                                    colors = fintechTextFieldColors(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("login_group_code_input")
                                )

                                Button(
                                    onClick = {
                                        loginError = null
                                        onSearchGroup(groupCodeInput) {
                                            showGroupFoundDialog = true
                                        }
                                    },
                                    enabled = groupCodeInput.isNotBlank() && !uiState.isSearchingGroup,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = FreshBluePrimary,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .height(54.dp)
                                        .testTag("login_group_search_button")
                                ) {
                                    if (uiState.isSearchingGroup) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.Search,
                                            contentDescription = strings.groupSearchAction,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = strings.groupSearchAction,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // Found Group Name Display
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (preview != null) FreshGreenContainer else SoftGoldChampagne.copy(alpha = 0.7f),
                                border = BorderStroke(
                                    1.dp,
                                    if (preview != null) FreshGreenAccent.copy(alpha = 0.45f) else SoftGoldBorder
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (preview != null) Icons.Outlined.CheckCircle else Icons.Outlined.Info,
                                        contentDescription = strings.groupNameLabel,
                                        tint = if (preview != null) FreshGreenAccent else CrispInkSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = preview?.group?.name ?: strings.groupNameHintPlaceholder,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (preview != null) FreshGreenDeepText else CrispInkSecondary
                                        )
                                        if (preview != null) {
                                            Text(
                                                text = "[ ${strings.groupCodeBadgePrefix} ${preview.group.id} ] • ${membersInPreview.size} ${strings.membersCountSuffix}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = FreshGreenDeepText.copy(alpha = 0.85f)
                                            )
                                        }
                                    }
                                }
                            }

                            if (!uiState.groupSearchError.isNullOrBlank()) {
                                Text(
                                    text = uiState.groupSearchError,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = FreshOrangeDeepText
                                )
                            }

                            // Unified Member Name Dropdown (automatically includes President & Secretary)
                            val selectedMember = membersInPreview.firstOrNull { it.id == selectedMemberId }
                            ExposedDropdownMenuBox(
                                expanded = memberDropdownExpanded,
                                onExpandedChange = {
                                    if (membersInPreview.isNotEmpty()) {
                                        memberDropdownExpanded = !memberDropdownExpanded
                                    }
                                }
                            ) {
                                OutlinedTextField(
                                    value = selectedMember?.name ?: "",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(strings.selectMemberPlaceholder) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Person,
                                            contentDescription = strings.selectMemberPlaceholder,
                                            tint = FreshBluePrimary
                                        )
                                    },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = memberDropdownExpanded)
                                    },
                                    colors = fintechTextFieldColors(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .testTag("login_member_dropdown")
                                )
                                ExposedDropdownMenu(
                                    expanded = memberDropdownExpanded,
                                    onDismissRequest = { memberDropdownExpanded = false }
                                ) {
                                    membersInPreview.forEach { member ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = member.name,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            },
                                            onClick = {
                                                selectedMemberId = member.id
                                                memberDropdownExpanded = false
                                                loginError = null
                                            }
                                        )
                                    }
                                }
                            }

                            // Password Field (NO password hint or placeholder)
                            OutlinedTextField(
                                value = memberPassword,
                                onValueChange = {
                                    memberPassword = it
                                    loginError = null
                                },
                                label = { Text(strings.passwordLabel) },
                                singleLine = true,
                                visualTransformation = if (showMemberPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = strings.passwordLabel,
                                        tint = FreshBluePrimary
                                    )
                                },
                                trailingIcon = {
                                    IconButton(onClick = { showMemberPassword = !showMemberPassword }) {
                                        Icon(
                                            imageVector = if (showMemberPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                            contentDescription = strings.passwordLabel
                                        )
                                    }
                                },
                                colors = fintechTextFieldColors(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_member_password_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { showForgotCodeDialog = true },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                                        contentDescription = strings.forgotGroupCodeLabel,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = strings.forgotGroupCodeLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = FreshOrangeDeepText
                                    )
                                }
                            }

                            AnimatedVisibility(visible = !loginError.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = FreshOrangeContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = loginError.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = FreshOrangeDeepText,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    val mId = selectedMemberId
                                    if (mId.isNullOrBlank()) {
                                        loginError = strings.selectMemberPlaceholder
                                        return@Button
                                    }
                                    scope.launch {
                                        isLoggingIn = true
                                        loginError = null
                                        when (val res = onLoginMember(groupCodeInput, mId, memberPassword)) {
                                            is OfficerAuthResult.Success -> Unit
                                            is OfficerAuthResult.Error -> loginError = res.message
                                        }
                                        isLoggingIn = false
                                    }
                                },
                                enabled = !isLoggingIn && groupCodeInput.isNotBlank() && selectedMemberId != null && memberPassword.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FreshGreenAccent,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("login_submit_button")
                            ) {
                                if (isLoggingIn) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Text(
                                        text = strings.memberLoginButton,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGroupFoundDialog && preview != null) {
        AlertDialog(
            onDismissRequest = { showGroupFoundDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = strings.groupFoundTitle,
                    tint = FreshGreenAccent,
                    modifier = Modifier.size(44.dp)
                )
            },
            title = {
                Text(
                    text = strings.groupFoundTitle,
                    fontWeight = FontWeight.ExtraBold,
                    color = FreshBlueDeepText,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = preview.group.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = FreshGreenDeepText,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = strings.groupFoundBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CrispInkSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showGroupFoundDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = FreshBluePrimary)
                ) {
                    Text("OK")
                }
            }
        )
    }

    if (showForgotCodeDialog) {
        AlertDialog(
            onDismissRequest = { showForgotCodeDialog = false },
            title = {
                Text(
                    text = strings.forgotGroupCodeLabel,
                    fontWeight = FontWeight.ExtraBold,
                    color = FreshBlueDeepText
                )
            },
            text = {
                Text(
                    text = strings.forgotGroupCodeHelp,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CrispInkPrimary
                )
            },
            confirmButton = {
                TextButton(onClick = { showForgotCodeDialog = false }) {
                    Text("OK")
                }
            }
        )
    }

    if (showSuperAdminPinDialog) {
        SuperAdminPinDialog(
            hasPinConfigured = uiState.hasSuperAdminPinConfigured,
            onVerifyOrCreatePin = { pin, confirm, setupKey ->
                val res = onUnlockSuperAdminPin(pin, confirm, setupKey)
                if (res is OfficerAuthResult.Success) {
                    showSuperAdminPinDialog = false
                }
                res
            },
            onDismiss = { showSuperAdminPinDialog = false }
        )
    }
}

@Composable
private fun AnimatedBusyLogo(
    isBusy: Boolean,
    contentDescription: String,
    onTap: () -> Unit
) {
    GoldenGlowLogoBadge(
        contentDescription = contentDescription,
        size = 86.dp,
        cornerRadius = 20.dp,
        borderWidth = if (isBusy) 3.dp else 2.2.dp,
        glowPadding = if (isBusy) 14.dp else 10.dp,
        isIntense = isBusy,
        modifier = Modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTap
            )
            .testTag("login_brand_logo")
    )
}

@Composable
private fun LoginBottomBarButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) FreshBlueLightContainer else Color.Transparent,
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) FreshBluePrimary else CrispInkSecondary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold
                ),
                color = if (selected) FreshBlueDeepText else CrispInkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SuperAdminPinDialog(
    hasPinConfigured: Boolean,
    onVerifyOrCreatePin: suspend (pin: String, confirmPin: String?, setupKey: String?) -> OfficerAuthResult,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var setupKey by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (hasPinConfigured) strings.superAdminPinPrompt else strings.superAdminSetPinTitle,
                fontWeight = FontWeight.ExtraBold,
                color = FreshBlueDeepText
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it
                        errorMsg = null
                    },
                    label = { Text("PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    colors = fintechTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!hasPinConfigured) {
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = {
                            confirmPin = it
                            errorMsg = null
                        },
                        label = { Text(strings.confirmPasswordLabel) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        colors = fintechTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = setupKey,
                        onValueChange = {
                            setupKey = it
                            errorMsg = null
                        },
                        label = { Text("Setup Key") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        colors = fintechTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = FreshOrangeDeepText
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        val res = onVerifyOrCreatePin(
                            pin,
                            if (hasPinConfigured) null else confirmPin,
                            if (hasPinConfigured) null else setupKey
                        )
                        when (res) {
                            is OfficerAuthResult.Success -> Unit
                            is OfficerAuthResult.Error -> errorMsg = res.message
                        }
                        busy = false
                    }
                },
                enabled = !busy && pin.length >= 4 && (hasPinConfigured || (confirmPin.length >= 4 && setupKey.isNotBlank()))
            ) {
                Text(strings.unlockAction)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelAction)
            }
        }
    )
}
