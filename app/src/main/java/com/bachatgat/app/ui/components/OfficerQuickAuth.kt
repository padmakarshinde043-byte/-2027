package com.bachatgat.app.ui.components

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.bachatgat.app.data.model.OfficerRole
import kotlinx.coroutines.launch
import com.bachatgat.app.ui.theme.CrispInkSecondary
import com.bachatgat.app.ui.theme.FreshBlueDeepText
import com.bachatgat.app.ui.theme.FreshBlueLightContainer
import com.bachatgat.app.ui.theme.FreshBluePrimary
import com.bachatgat.app.ui.theme.FreshGreenAccent
import com.bachatgat.app.ui.theme.FreshOrangeDeepText
import com.bachatgat.app.ui.theme.PureWhiteSurface
import com.bachatgat.app.ui.theme.SoftGoldBorder

object OfficerBiometricHelper {
    fun canUseBiometric(context: Context): Boolean {
        val manager = BiometricManager.from(context)
        return manager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun showPrompt(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON
                    ) {
                        onError(errString.toString())
                    }
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText("पिन वापरा")
            .build()
        prompt.authenticate(info)
    }
}

@Composable
fun OfficerSetPinDialog(
    officerRole: OfficerRole,
    initialBiometricEnabled: Boolean,
    onSavePin: (pin: String, biometricEnabled: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val biometricSupported = remember(context) { OfficerBiometricHelper.canUseBiometric(context) }
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var biometricEnabled by remember { mutableStateOf(initialBiometricEnabled && biometricSupported) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val roleLabel = if (officerRole == OfficerRole.PRESIDENT) "अध्यक्ष" else "सचिव"

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = PureWhiteSurface,
        icon = {
            Icon(
                imageVector = Icons.Outlined.Pin,
                contentDescription = "४ अंकी पिन",
                tint = FreshBluePrimary,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "४ अंकी जलद पिन सेट करा ($roleLabel)",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = FreshBlueDeepText
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "पुढच्या वेळी पूर्ण पासवर्ड न टाकता ४ अंकी पिन किंवा फिंगरप्रिंटने लगेच लॉगिन करता येईल.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CrispInkSecondary
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { raw ->
                        pin = raw.filter { it.isDigit() }.take(4)
                        errorMsg = null
                    },
                    label = { Text("नवीन ४ अंकी पिन") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    colors = fintechTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("officer_set_pin_input")
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { raw ->
                        confirmPin = raw.filter { it.isDigit() }.take(4)
                        errorMsg = null
                    },
                    label = { Text("पिन पुन्हा टाका") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    colors = fintechTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("officer_confirm_pin_input")
                )
                if (biometricSupported) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = FreshBlueLightContainer.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, SoftGoldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Fingerprint,
                                    contentDescription = "बायोमेट्रिक लॉक",
                                    tint = FreshBluePrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "बायोमेट्रिक / फिंगरप्रिंट सुरू करा",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = FreshBlueDeepText
                                )
                            }
                            Switch(
                                checked = biometricEnabled,
                                onCheckedChange = { biometricEnabled = it }
                            )
                        }
                    }
                }
                errorMsg?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = FreshOrangeDeepText
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        pin.length != 4 -> errorMsg = "कृपया बरोबर ४ अंकी पिन टाका."
                        pin != confirmPin -> errorMsg = "दोन्ही पिन सारखे नाहीत."
                        else -> onSavePin(pin, biometricEnabled)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FreshGreenAccent,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("officer_save_pin_button")
            ) {
                Text("पिन जतन करा", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("नंतर")
            }
        }
    )
}

@Composable
fun OfficerPinUnlockDialog(
    officerRole: OfficerRole,
    biometricEnabled: Boolean,
    onVerifyPin: suspend (String) -> Boolean,
    onBiometricSuccess: () -> Unit,
    onUsePasswordInstead: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val biometricReady = remember(context, biometricEnabled) {
        biometricEnabled && activity != null && OfficerBiometricHelper.canUseBiometric(context)
    }
    var pin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }

    val roleLabel = if (officerRole == OfficerRole.PRESIDENT) "अध्यक्ष" else "सचिव"
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = PureWhiteSurface,
        icon = {
            Icon(
                imageVector = Icons.Outlined.Pin,
                contentDescription = "पिन अनलॉक",
                tint = FreshBluePrimary,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "पिन टाकून लॉगिन करा ($roleLabel)",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = FreshBlueDeepText
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { raw ->
                        pin = raw.filter { it.isDigit() }.take(4)
                        errorMsg = null
                    },
                    label = { Text("४ अंकी पिन") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    colors = fintechTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("officer_unlock_pin_input")
                )
                if (biometricReady) {
                    OutlinedButton(
                        onClick = {
                            activity?.let { act ->
                                OfficerBiometricHelper.showPrompt(
                                    activity = act,
                                    title = "संचय समृद्धी ($roleLabel)",
                                    subtitle = "लॉगिन करण्यासाठी फिंगरप्रिंट वापरा",
                                    onSuccess = onBiometricSuccess,
                                    onError = { msg -> errorMsg = msg }
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, FreshBluePrimary.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Fingerprint,
                            contentDescription = "फिंगरप्रिंट",
                            tint = FreshBluePrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("फिंगरप्रिंटने उघडा", color = FreshBluePrimary, fontWeight = FontWeight.Bold)
                    }
                }
                errorMsg?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = FreshOrangeDeepText
                    )
                }
                TextButton(
                    onClick = onUsePasswordInstead,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("पासवर्डने लॉगिन करा", color = FreshBluePrimary)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = pin.length == 4 && !checking,
                onClick = {
                    scope.launch {
                        checking = true
                        val ok = onVerifyPin(pin)
                        checking = false
                        if (!ok) {
                            errorMsg = "चुकीचा पिन. कृपया पुन्हा प्रयत्न करा."
                            pin = ""
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FreshBluePrimary),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("officer_unlock_pin_submit")
            ) {
                Text("लॉगिन")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("रद्द करा")
            }
        }
    )
}
