package com.bachatgat.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bachatgat.app.R
import com.bachatgat.app.data.export.ReportGenerator
import com.bachatgat.app.data.local.SavingGroupEntity
import com.bachatgat.app.data.model.OfficerRole
import com.bachatgat.app.ui.components.pressScaleFeedback
import com.bachatgat.app.ui.i18n.LocalAppStrings
import com.bachatgat.app.ui.theme.FreshBlueDeepText
import com.bachatgat.app.ui.theme.FreshBlueLightContainer
import com.bachatgat.app.ui.theme.FreshBluePrimary
import com.bachatgat.app.ui.theme.FreshGreenAccent
import com.bachatgat.app.ui.theme.FreshGreenContainer
import com.bachatgat.app.ui.theme.FreshGreenDeepText
import com.bachatgat.app.ui.theme.FreshOrangeContainer
import com.bachatgat.app.ui.theme.FreshOrangeDeepText
import com.bachatgat.app.ui.theme.FreshOrangeSecondary
import com.bachatgat.app.ui.theme.FreshSkyBlue
import com.bachatgat.app.ui.theme.FreshSkyContainer
import com.bachatgat.app.ui.theme.FreshSkyDeepText
import com.bachatgat.app.ui.theme.PureWhiteSurface
import com.bachatgat.app.ui.theme.SoftGoldBorder
import com.bachatgat.app.ui.theme.SoftGoldChampagne

@Composable
fun GroupsToolsScreen(
    activeGroup: SavingGroupEntity,
    loggedInOfficer: OfficerRole?,
    hasPresidentPassword: Boolean,
    hasSecretaryPassword: Boolean,
    googleUserName: String,
    googleUserEmail: String,
    isCloudSyncing: Boolean,
    hasPendingLocalSync: Boolean,
    cloudSyncVersion: Long,
    cloudSyncError: String?,
    onManualCloudSyncClick: () -> Unit,
    onGoogleSignOutClick: () -> Unit,
    onOpenOfficerAuth: (OfficerRole) -> Unit,
    onChangePasswordClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onEditGroupSettingsClick: () -> Unit,
    onOpenMasterRegisterClick: () -> Unit,
    onExportPdfClick: () -> Unit,
    onSharePdfClick: () -> Unit,
    onExportExcelClick: () -> Unit,
    onBackupClick: () -> Unit,
    onRestoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val canEdit = loggedInOfficer != null

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Section 0: Quota-Safe Firebase Cloud Sync & Google Account
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
                border = BorderStroke(1.dp, SoftGoldBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isCloudSyncing) Icons.Outlined.CloudSync else Icons.Outlined.CloudDone,
                            contentDescription = strings.cloudSectionTitle,
                            tint = FreshBluePrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.cloudSectionTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.cloudSectionSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    val statusContainer = if (hasPendingLocalSync) FreshOrangeContainer else FreshGreenContainer
                    val statusBorder = if (hasPendingLocalSync) FreshOrangeSecondary else FreshGreenAccent
                    val statusTextColor = if (hasPendingLocalSync) FreshOrangeDeepText else FreshGreenDeepText
                    val statusText = if (hasPendingLocalSync) strings.cloudPendingPushStatus else strings.cloudQuotaSafeBadge

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = statusContainer,
                        border = BorderStroke(1.dp, statusBorder.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = statusTextColor,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${strings.cloudVersionPrefix} v$cloudSyncVersion",
                                style = MaterialTheme.typography.labelSmall,
                                color = statusTextColor.copy(alpha = 0.85f)
                            )
                        }
                    }

                    if (googleUserEmail.isNotBlank() || googleUserName.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = FreshSkyContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                if (googleUserName.isNotBlank()) {
                                    Text(
                                        text = googleUserName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = FreshBlueDeepText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (googleUserEmail.isNotBlank()) {
                                    Text(
                                        text = googleUserEmail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = FreshSkyDeepText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (!cloudSyncError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = FreshOrangeContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = cloudSyncError,
                                style = MaterialTheme.typography.bodySmall,
                                color = FreshOrangeDeepText,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val syncInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = onManualCloudSyncClick,
                            enabled = !isCloudSyncing,
                            interactionSource = syncInteraction,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FreshBluePrimary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .pressScaleFeedback(syncInteraction, enabled = !isCloudSyncing)
                                .testTag("tools_cloud_sync_button")
                        ) {
                            if (isCloudSyncing) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.CloudSync,
                                    contentDescription = strings.cloudSyncNowButton,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isCloudSyncing) strings.cloudSyncingStatus else strings.cloudSyncNowButton,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val signOutInteraction = remember { MutableInteractionSource() }
                        OutlinedButton(
                            onClick = onGoogleSignOutClick,
                            interactionSource = signOutInteraction,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, FreshOrangeSecondary.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = FreshOrangeDeepText
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .pressScaleFeedback(signOutInteraction)
                                .testTag("tools_google_signout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Logout,
                                contentDescription = strings.googleSignOutButton,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.logoutAction.substringBefore(" "),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Section 1: President & Secretary Login and Password Security
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
                border = BorderStroke(1.dp, SoftGoldBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (canEdit) Icons.Outlined.VerifiedUser else Icons.Outlined.AdminPanelSettings,
                            contentDescription = strings.officerSectionTitle,
                            tint = if (canEdit) FreshGreenAccent else FreshBluePrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.officerSectionTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.officerSectionSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Officer Role Status Tiles (tap to setup password or log in)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OfficerStatusCard(
                            roleTitle = strings.rolePresident,
                            isConfigured = hasPresidentPassword,
                            isActive = loggedInOfficer == OfficerRole.PRESIDENT,
                            onClick = { onOpenOfficerAuth(OfficerRole.PRESIDENT) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tools_president_auth_card")
                        )
                        OfficerStatusCard(
                            roleTitle = strings.roleSecretary,
                            isConfigured = hasSecretaryPassword,
                            isActive = loggedInOfficer == OfficerRole.SECRETARY,
                            onClick = { onOpenOfficerAuth(OfficerRole.SECRETARY) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tools_secretary_auth_card")
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (canEdit) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val changePwdInteraction = remember { MutableInteractionSource() }
                            OutlinedButton(
                                onClick = onChangePasswordClick,
                                interactionSource = changePwdInteraction,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, FreshBluePrimary.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .pressScaleFeedback(changePwdInteraction)
                                    .testTag("tools_change_password_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Key,
                                    contentDescription = strings.changePasswordAction,
                                    tint = FreshBluePrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.changePasswordAction,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            val logoutInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = onLogoutClick,
                                interactionSource = logoutInteraction,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FreshOrangeSecondary,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .pressScaleFeedback(logoutInteraction)
                                    .testTag("tools_logout_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                                    contentDescription = strings.logoutAction,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.logoutAction,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        val officerLoginInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = { onOpenOfficerAuth(OfficerRole.PRESIDENT) },
                            interactionSource = officerLoginInteraction,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FreshBluePrimary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .pressScaleFeedback(officerLoginInteraction)
                                .testTag("tools_officer_login_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = strings.officerLoginButton,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.officerLoginButton)
                        }
                    }
                }
            }
        }

        // Section 2: Dedicated Single Group Rules & Settings
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
                border = BorderStroke(1.dp, SoftGoldBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.maratha_seva_sangh_logo),
                            contentDescription = activeGroup.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.groupSettingsSection,
                                style = MaterialTheme.typography.labelMedium,
                                color = FreshBluePrimary
                            )
                            Text(
                                text = activeGroup.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = SoftGoldBorder.copy(alpha = 0.6f))
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RuleInfoChip(
                            label = strings.monthlySavingDefault,
                            value = ReportGenerator.formatRupees(activeGroup.monthlySavingAmount),
                            bgColor = FreshGreenContainer,
                            textColor = FreshGreenDeepText,
                            modifier = Modifier.weight(1f)
                        )
                        RuleInfoChip(
                            label = "${strings.colInterestRate} (${strings.regularRateLabel}/${strings.extraRateLabel})",
                            value = "${activeGroup.interestRatePercent.toInt()}% / ${activeGroup.secondaryInterestRatePercent.toInt()}%",
                            bgColor = FreshSkyContainer,
                            textColor = FreshSkyDeepText,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RuleInfoChip(
                            label = strings.dueDayOfMonthLabel,
                            value = "${activeGroup.dueDayOfMonth} ${strings.dayOfMonthSuffix}",
                            bgColor = FreshBlueLightContainer,
                            textColor = FreshBlueDeepText,
                            modifier = Modifier.weight(1f)
                        )
                        RuleInfoChip(
                            label = strings.dailyFineLabel,
                            value = "${ReportGenerator.formatRupees(activeGroup.dailyFineAmount)}/दिवस",
                            bgColor = FreshOrangeContainer,
                            textColor = FreshOrangeDeepText,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (activeGroup.bankName.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SoftGoldChampagne.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AccountBalance,
                                    contentDescription = strings.bankNameOptional,
                                    tint = FreshSkyBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = activeGroup.bankName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val editSettingsInteraction = remember { MutableInteractionSource() }
                    FilledTonalButton(
                        onClick = onEditGroupSettingsClick,
                        interactionSource = editSettingsInteraction,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = FreshBlueLightContainer,
                            contentColor = FreshBlueDeepText
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .pressScaleFeedback(editSettingsInteraction)
                            .testTag("edit_group_settings_button")
                    ) {
                        Icon(
                            imageVector = if (canEdit) Icons.Outlined.Edit else Icons.Outlined.Lock,
                            contentDescription = strings.editGroupSettings,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.editGroupSettings)
                    }
                }
            }
        }

        // Section 3: Export Reports (PDF & Excel)
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
                border = BorderStroke(1.dp, SoftGoldBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = strings.reportsSection,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.reportsSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    val masterRegInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = onOpenMasterRegisterClick,
                        interactionSource = masterRegInteraction,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FreshBluePrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .pressScaleFeedback(masterRegInteraction)
                            .testTag("tools_open_master_register_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TableChart,
                            contentDescription = strings.masterRegisterOpenAction,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.masterRegisterOpenAction,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val exportPdfInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = onExportPdfClick,
                            interactionSource = exportPdfInteraction,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FreshOrangeSecondary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .pressScaleFeedback(exportPdfInteraction)
                                .testTag("tools_export_pdf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PictureAsPdf,
                                contentDescription = strings.exportPdf,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.exportPdf,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val sharePdfInteraction = remember { MutableInteractionSource() }
                        FilledTonalButton(
                            onClick = onSharePdfClick,
                            interactionSource = sharePdfInteraction,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = FreshSkyContainer,
                                contentColor = FreshSkyDeepText
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .pressScaleFeedback(sharePdfInteraction)
                                .testTag("tools_share_pdf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = strings.sharePdf,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val exportExcelInteraction = remember { MutableInteractionSource() }
                    OutlinedButton(
                        onClick = onExportExcelClick,
                        interactionSource = exportExcelInteraction,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = FreshGreenDeepText
                        ),
                        border = BorderStroke(1.dp, FreshGreenAccent.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .pressScaleFeedback(exportExcelInteraction)
                            .testTag("tools_export_excel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TableChart,
                            contentDescription = strings.exportExcel,
                            tint = FreshGreenAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.exportExcel)
                    }
                }
            }
        }

        // Section 4: Backup & Restore
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
                border = BorderStroke(1.dp, SoftGoldBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = strings.backupSection,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.backupSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val backupInteraction = remember { MutableInteractionSource() }
                        FilledTonalButton(
                            onClick = onBackupClick,
                            interactionSource = backupInteraction,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = FreshSkyContainer,
                                contentColor = FreshSkyDeepText
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .pressScaleFeedback(backupInteraction)
                                .testTag("tools_backup_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Backup,
                                contentDescription = strings.backupData,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.backupData,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        val restoreInteraction = remember { MutableInteractionSource() }
                        OutlinedButton(
                            onClick = onRestoreClick,
                            interactionSource = restoreInteraction,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, FreshBluePrimary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .pressScaleFeedback(restoreInteraction)
                                .testTag("tools_restore_button")
                        ) {
                            Icon(
                                imageVector = if (canEdit) Icons.Outlined.Restore else Icons.Outlined.Lock,
                                contentDescription = strings.restoreData,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.restoreData,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfficerStatusCard(
    roleTitle: String,
    isConfigured: Boolean,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val bg = when {
        isActive -> FreshGreenContainer
        isConfigured -> FreshSkyContainer
        else -> FreshOrangeContainer
    }
    val accent = when {
        isActive -> FreshGreenAccent
        isConfigured -> FreshSkyBlue
        else -> FreshOrangeSecondary
    }
    val textColor = when {
        isActive -> FreshGreenDeepText
        isConfigured -> FreshSkyDeepText
        else -> FreshOrangeDeepText
    }
    val statusText = when {
        isActive -> strings.loggedInAsPrefix.removeSuffix(":")
        isConfigured -> strings.passwordSetStatus
        else -> strings.passwordNotSetStatus
    }

    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(if (isActive) 1.5.dp else 1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isActive) Icons.Outlined.VerifiedUser else if (isConfigured) Icons.Outlined.Lock else Icons.Outlined.Key,
                    contentDescription = roleTitle,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = roleTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = textColor
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = textColor.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RuleInfoChip(
    label: String,
    value: String,
    bgColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = bgColor
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = textColor,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = textColor.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
