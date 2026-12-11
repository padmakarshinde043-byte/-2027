package com.bachatgat.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.bachatgat.app.data.model.OfficerRole
import com.bachatgat.app.ui.components.fintechTextFieldColors
import com.bachatgat.app.ui.i18n.LocalAppStrings
import com.bachatgat.app.ui.theme.FreshBlueLightContainer
import com.bachatgat.app.ui.theme.FreshBluePrimary
import com.bachatgat.app.ui.theme.FreshGreenAccent
import com.bachatgat.app.ui.theme.FreshGreenContainer
import com.bachatgat.app.ui.theme.FreshGreenDeepText
import com.bachatgat.app.ui.theme.FreshOrangeContainer
import com.bachatgat.app.ui.theme.FreshOrangeDeepText
import com.bachatgat.app.ui.theme.FreshOrangeSecondary
import com.bachatgat.app.ui.theme.PureWhiteSurface
import com.bachatgat.app.ui.theme.SoftGoldBorder
import com.bachatgat.app.ui.viewmodel.OfficerAuthResult
import kotlinx.coroutines.launch

@Composable
fun OfficerAuthDialog(
    initialRole: OfficerRole = OfficerRole.PRESIDENT,
    hasPresidentPassword: Boolean,
    hasSecretaryPassword: Boolean,
    onSetupPassword: suspend (OfficerRole, String, String) -> OfficerAuthResult,
    onLogin: suspend (OfficerRole, String) -> OfficerAuthResult,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var selectedRole by remember { mutableStateOf(initialRole) }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val isPasswordConfigured = when (selectedRole) {
        OfficerRole.PRESIDENT -> hasPresidentPassword
        OfficerRole.SECRETARY -> hasSecretaryPassword
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        shape = RoundedCornerShape(20.dp),
        containerColor = PureWhiteSurface,
        icon = {
            Icon(
                imageVector = if (isPasswordConfigured) Icons.Outlined.Lock else Icons.Outlined.Key,
                contentDescription = strings.officerLoginTitle,
                tint = FreshBluePrimary,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = if (isPasswordConfigured) strings.officerLoginTitle else strings.officerSetupPasswordTitle,
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.officerRoleSelectLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OfficerRole.entries.forEach { role ->
                        val selected = selectedRole == role
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedRole = role
                                password = ""
                                confirmPassword = ""
                                errorMessage = null
                            },
                            shape = RoundedCornerShape(12.dp),
                            label = {
                                Text(
                                    text = strings.officerRoleLabel(role),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FreshBlueLightContainer,
                                selectedLabelColor = FreshBluePrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = SoftGoldBorder,
                                selectedBorderColor = FreshBluePrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("officer_role_${role.name.lowercase()}")
                        )
                    }
                }

                if (!isPasswordConfigured) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = FreshOrangeContainer,
                        border = BorderStroke(1.dp, FreshOrangeSecondary.copy(alpha = 0.3f))
                    ) {
                        Text(
                            text = strings.passwordSetupHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = FreshOrangeDeepText,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        errorMessage = null
                    },
                    label = {
                        Text(if (isPasswordConfigured) strings.passwordLabel else strings.newPasswordLabel)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = fintechTextFieldColors(),
                    singleLine = true,
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) {
                                    Icons.Outlined.VisibilityOff
                                } else {
                                    Icons.Outlined.Visibility
                                },
                                contentDescription = strings.passwordLabel
                            )
                        }
                    },
                    supportingText = if (!isPasswordConfigured && errorMessage == null) {
                        { Text(strings.passwordRuleHint) }
                    } else null,
                    isError = errorMessage != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("officer_password_input")
                )

                if (!isPasswordConfigured) {
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            errorMessage = null
                        },
                        label = { Text(strings.confirmPasswordLabel) },
                        shape = RoundedCornerShape(12.dp),
                        colors = fintechTextFieldColors(),
                        singleLine = true,
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        isError = errorMessage != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("officer_confirm_password_input")
                    )
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = FreshOrangeDeepText
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    scope.launch {
                        isSubmitting = true
                        val result = if (isPasswordConfigured) {
                            onLogin(selectedRole, password)
                        } else {
                            onSetupPassword(selectedRole, password, confirmPassword)
                        }
                        isSubmitting = false
                        when (result) {
                            is OfficerAuthResult.Success -> onDismiss()
                            is OfficerAuthResult.Error -> errorMessage = result.message
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isPasswordConfigured) FreshBluePrimary else FreshGreenAccent,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("officer_auth_submit_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = if (isPasswordConfigured) strings.loginAction else strings.createPasswordAction
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSubmitting,
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(strings.cancel)
            }
        }
    )
}

@Composable
fun OfficerAccountDialog(
    loggedInOfficer: OfficerRole,
    onChangePasswordClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = PureWhiteSurface,
        icon = {
            Icon(
                imageVector = Icons.Outlined.VerifiedUser,
                contentDescription = strings.officerAccountTitle,
                tint = FreshGreenAccent,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = strings.officerAccountTitle,
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = FreshGreenContainer,
                    border = BorderStroke(1.dp, FreshGreenAccent.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AdminPanelSettings,
                            contentDescription = strings.officerRoleLabel(loggedInOfficer),
                            tint = FreshGreenAccent
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.loggedInAsPrefix,
                                style = MaterialTheme.typography.labelSmall,
                                color = FreshGreenDeepText
                            )
                            Text(
                                text = strings.officerRoleLabel(loggedInOfficer),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = FreshGreenDeepText
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onChangePasswordClick()
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, FreshBluePrimary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("officer_change_password_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Key,
                        contentDescription = strings.changePasswordAction,
                        tint = FreshBluePrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.changePasswordAction)
                }

                Button(
                    onClick = {
                        onLogoutClick()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FreshOrangeSecondary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("officer_logout_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Logout,
                        contentDescription = strings.logoutAction,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.logoutAction)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(strings.cancel)
            }
        }
    )
}

@Composable
fun ChangePasswordDialog(
    officerRole: OfficerRole,
    onChangePassword: suspend (String, String, String) -> OfficerAuthResult,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        shape = RoundedCornerShape(20.dp),
        containerColor = PureWhiteSurface,
        title = {
            Text(
                text = "${strings.changePasswordAction} (${strings.officerRoleLabel(officerRole)})",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = currentPassword,
                    onValueChange = {
                        currentPassword = it
                        errorMessage = null
                    },
                    label = { Text(strings.currentPasswordLabel) },
                    shape = RoundedCornerShape(12.dp),
                    colors = fintechTextFieldColors(),
                    singleLine = true,
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                imageVector = if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = strings.passwordLabel
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_current_password_input")
                )

                OutlinedTextField(
                    value = newPassword,
                    onValueChange = {
                        newPassword = it
                        errorMessage = null
                    },
                    label = { Text(strings.newPasswordLabel) },
                    shape = RoundedCornerShape(12.dp),
                    colors = fintechTextFieldColors(),
                    singleLine = true,
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    supportingText = { Text(strings.passwordRuleHint) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_new_password_input")
                )

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                        errorMessage = null
                    },
                    label = { Text(strings.confirmPasswordLabel) },
                    shape = RoundedCornerShape(12.dp),
                    colors = fintechTextFieldColors(),
                    singleLine = true,
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_confirm_password_input")
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = FreshOrangeDeepText
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    scope.launch {
                        isSubmitting = true
                        val result = onChangePassword(currentPassword, newPassword, confirmPassword)
                        isSubmitting = false
                        when (result) {
                            is OfficerAuthResult.Success -> onDismiss()
                            is OfficerAuthResult.Error -> errorMessage = result.message
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FreshBluePrimary),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("change_password_save_button")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSubmitting,
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(strings.cancel)
            }
        }
    )
}
