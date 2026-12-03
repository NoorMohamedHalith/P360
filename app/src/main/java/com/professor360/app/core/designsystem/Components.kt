package com.professor360.app.core.designsystem

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.professor360.app.core.model.AcademicStatus
import com.professor360.app.core.model.EvidenceDocumentDto
import com.professor360.app.core.model.SubscriptionStatus
import com.professor360.app.core.model.UserRole

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun P360TopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    unreadCount: Int = 0,
    onNotificationsClick: (() -> Unit)? = null,
    onProfileClick: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val themeController = LocalThemeController.current
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface
        ),
        navigationIcon = {
            if (onBack != null) {
                val isDark = LocalThemeController.current?.isDark == true
                IconButton(onClick = onBack) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0xFF25302A) else Color(0xFFF4F6F3)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = if (isDark) Color(0xFFF2F5F3) else Color(0xFF151A17),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        },
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        actions = {
            actions()
            if (themeController != null) {
                IconButton(onClick = themeController.toggle) {
                    Icon(
                        imageVector = if (themeController.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = if (themeController.isDark) "Switch to Light Mode" else "Switch to Dark Mode",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            if (onNotificationsClick != null) {
                IconButton(onClick = onNotificationsClick) {
                    BadgedBox(
                        badge = {
                            if (unreadCount > 0) {
                                Badge(containerColor = ErrorRose) {
                                    Text(if (unreadCount > 99) "99+" else unreadCount.toString())
                                }
                            }
                        }
                    ) {
                        Icon(
                            Icons.Rounded.Notifications,
                            contentDescription = "Notifications",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    )
}

@Composable
fun P360Card(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    content: @Composable ColumnScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.985f else 1f,
        animationSpec = if (isPressed) tween(90) else spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "mdbCardScale"
    )
    val cardModifier = modifier
        .fillMaxWidth()
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = ripple(),
                    onClick = onClick
                )
            } else Modifier
        )
    Surface(
        modifier = cardModifier,
        shape = RoundedCornerShape(P360Spacing.cardRadius),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(P360Spacing.lg),
            content = content
        )
    }
}

@Composable
fun KpiSummaryCard(
    title: String,
    value: String,
    icon: ImageVector,
    tint: Color = MaterialTheme.colorScheme.primary,
    containerTint: Color = MaterialTheme.colorScheme.primaryContainer,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    P360Card(modifier = modifier, onClick = onClick) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(P360Spacing.md)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(containerTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                val numeric = value.toIntOrNull()
                if (numeric != null) {
                    MdbCountUp(
                        targetValue = numeric,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                } else {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun AcademicStatusBadge(statusString: String, modifier: Modifier = Modifier) {
    val status = AcademicStatus.fromApi(statusString)
    val isPending = status == AcademicStatus.PENDING_INCHARGE ||
        status == AcademicStatus.PENDING_HOD ||
        status == AcademicStatus.PENDING_IQAC ||
        status == AcademicStatus.SUBMITTED ||
        status == AcademicStatus.RESUBMITTED
    val (bg, border, fg, icon) = when {
        status.isApproved -> Quadruple(SuccessGreenSoft, SuccessGreenBorder, SuccessGreen, Icons.Rounded.Verified)
        status.isCorrectionRequired -> Quadruple(ErrorRoseSoft, ErrorRoseBorder, ErrorRose, Icons.Rounded.ErrorOutline)
        status == AcademicStatus.PENDING_INCHARGE -> Quadruple(WarningAmberSoft, WarningAmberBorder, WarningAmber, Icons.Rounded.Schedule)
        status == AcademicStatus.INCHARGE_VERIFIED -> Quadruple(InfoBlueSoft, InfoBlueBorder, InfoBlue, Icons.Rounded.CheckCircleOutline)
        status == AcademicStatus.PENDING_HOD -> Quadruple(PurpleHodSoft, PurpleHodBorder, PurpleHod, Icons.Rounded.HourglassTop)
        status == AcademicStatus.HOD_APPROVED -> Quadruple(IndigoSoft, IndigoSoft, IndigoAccent, Icons.Rounded.TaskAlt)
        status == AcademicStatus.PENDING_IQAC -> Quadruple(OrangeIqacSoft, OrangeIqacBorder, OrangeIqac, Icons.Rounded.PendingActions)
        status == AcademicStatus.SUBMITTED || status == AcademicStatus.RESUBMITTED ->
            Quadruple(InfoBlueSoft, InfoBlueBorder, InfoBlue, Icons.Rounded.UploadFile)
        else -> Quadruple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.onSurfaceVariant, Icons.Rounded.EditNote)
    }

    StatusBadgePill(
        label = status.label,
        icon = icon,
        background = bg,
        border = border,
        foreground = fg,
        pulseDot = isPending,
        modifier = modifier
    )
}

@Composable
fun SubscriptionStatusBadge(statusString: String?, modifier: Modifier = Modifier) {
    val status = SubscriptionStatus.fromApi(statusString)
    val (bg, border, fg, icon) = when (status) {
        SubscriptionStatus.ACTIVE -> Quadruple(SuccessGreenSoft, SuccessGreenBorder, SuccessGreen, Icons.Rounded.CheckCircle)
        SubscriptionStatus.TRIAL -> Quadruple(InfoBlueSoft, InfoBlueBorder, InfoBlue, Icons.Rounded.Timer)
        SubscriptionStatus.PENDING -> Quadruple(WarningAmberSoft, WarningAmberBorder, WarningAmber, Icons.Rounded.Schedule)
        SubscriptionStatus.EXPIRED, SubscriptionStatus.PAYMENT_FAILED, SubscriptionStatus.SUSPENDED, SubscriptionStatus.CANCELLED ->
            Quadruple(ErrorRoseSoft, ErrorRoseBorder, ErrorRose, Icons.Rounded.WarningAmber)
    }
    StatusBadgePill(label = status.label, icon = icon, background = bg, border = border, foreground = fg, modifier = modifier)
}

@Composable
fun RoleBadge(role: UserRole, modifier: Modifier = Modifier) {
    val (bg, fg) = when (role) {
        UserRole.SUPER_ADMIN -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurface
        UserRole.COLLEGE_MANAGEMENT -> WarningAmberSoft to WarningAmber
        UserRole.IQAC -> TealSoft to TealSecondary
        UserRole.HOD -> PurpleHodSoft to PurpleHod
        UserRole.DEPARTMENT_INCHARGE -> InfoBlueSoft to InfoBlue
        UserRole.FACULTY -> SuccessGreenSoft to SuccessGreen
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Text(
            text = role.shortLabel,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun StatusBadgePill(
    label: String,
    icon: ImageVector,
    background: Color,
    border: Color,
    foreground: Color,
    pulseDot: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = background,
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (pulseDot) {
                MdbBlinkingDot(color = foreground, pulse = true)
            } else {
                Icon(icon, contentDescription = null, tint = foreground, modifier = Modifier.size(14.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = foreground,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun P360PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    icon: ImageVector? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && !isLoading && isPressed) 0.97f else 1f,
        animationSpec = if (isPressed) tween(80) else spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "mdbBtnScale"
    )
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = P360Spacing.minTouchTarget)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = IndigoAccent,
            contentColor = SurfaceWhite
        )
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = SurfaceWhite
            )
            Spacer(Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun P360OutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.97f else 1f,
        animationSpec = if (isPressed) tween(80) else spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "mdbOutBtnScale"
    )
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = P360Spacing.minTouchTarget)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = CircleShape,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.25f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = tint
        )
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun P360TextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    isError: Boolean = false,
    errorMessage: String? = null,
    leadingIcon: ImageVector? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation = androidx.compose.ui.text.input.VisualTransformation.None,
    enabled: Boolean = true
) {
    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = if (placeholder.isNotBlank()) ({ Text(placeholder, color = MaterialTheme.colorScheme.onSurfaceVariant) }) else null,
            singleLine = singleLine,
            enabled = enabled,
            isError = isError || !errorMessage.isNullOrBlank(),
            leadingIcon = leadingIcon?.let { { Icon(it, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) } },
            trailingIcon = trailingIcon,
            visualTransformation = visualTransformation,
            shape = RoundedCornerShape(P360Spacing.inputRadius),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                focusedBorderColor = IndigoAccent,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier.fillMaxWidth()
        )
        if (!errorMessage.isNullOrBlank()) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = ErrorRose,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> P360DropdownField(
    label: String,
    selectedItem: T?,
    items: List<T>,
    itemLabel: (T) -> String,
    onItemSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Select option"
) {
    var expanded by remember { mutableStateOf(false) }
    val chevRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "mdbDropChev"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 5.dp)
        )
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                shape = CircleShape,
                color = if (expanded) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(
                    width = if (expanded) 1.5.dp else 1.dp,
                    color = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = selectedItem?.let(itemLabel) ?: placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (selectedItem != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer { rotationZ = chevRotation }
                    )
                }
            }

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                shape = RoundedCornerShape(16.dp),
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                items.forEach { item ->
                    val isSelected = item == selectedItem
                    DropdownMenuItem(
                        modifier = Modifier
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent),
                        text = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = itemLabel(item),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(IndigoAccent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = SurfaceWhite,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        },
                        onClick = {
                            onItemSelected(item)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

// Required UI States: Loading, Empty, Error, Offline, Access Denied, Success Confirmation, Logout Dialog, Session Expired
// Powered by D:\bundle\mydbxui-kit Skeleton & ErrorPage components
@Composable
fun LoadingStateView(message: String = "Loading data...", modifier: Modifier = Modifier) {
    MdbSkeletonLoadingDashboard(
        message = message,
        modifier = modifier
    )
}

@Composable
fun EmptyStateView(
    title: String,
    description: String,
    icon: ImageVector = Icons.Rounded.Inbox,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    MdbErrorPage(
        motif = MdbErrorMotif.LENS,
        toneFg = SuccessGreen,
        toneSoft = SuccessGreenSoft,
        pillLabel = "No Records",
        title = title,
        description = description,
        primaryLabel = actionLabel,
        onPrimary = onAction,
        modifier = modifier
    )
}

@Composable
fun ErrorStateView(
    message: String,
    isOffline: Boolean = false,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (isOffline) {
        MdbErrorPage(
            motif = MdbErrorMotif.SIGNAL,
            toneFg = MaterialTheme.colorScheme.onSurfaceVariant,
            toneSoft = MaterialTheme.colorScheme.surfaceVariant,
            pillLabel = "Offline",
            title = "You're offline",
            description = message,
            primaryLabel = if (onRetry != null) "Try again" else null,
            onPrimary = onRetry,
            modifier = modifier
        )
    } else {
        MdbErrorPage(
            motif = MdbErrorMotif.GEAR,
            toneFg = ErrorRose,
            toneSoft = ErrorRoseSoft,
            digitLeft = "5",
            digitRight = "0",
            title = "Something went wrong",
            description = message,
            primaryLabel = if (onRetry != null) "Try again" else null,
            onPrimary = onRetry,
            reference = "req_p360_500",
            modifier = modifier
        )
    }
}

@Composable
fun AccessDeniedView(
    message: String = "You do not have permission to access this section.",
    onBack: (() -> Unit)? = null
) {
    MdbErrorPage(
        motif = MdbErrorMotif.LOCK,
        toneFg = WarningAmber,
        toneSoft = WarningAmberSoft,
        digitLeft = "4",
        digitRight = "3",
        title = "You don't have access to this page",
        description = message,
        primaryLabel = if (onBack != null) "Go Back" else null,
        onPrimary = onBack
    )
}

@Composable
fun LogoutConfirmationDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = ErrorRose) },
        title = { Text("Sign Out") },
        text = { Text("Are you sure you want to log out of Professor360?") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = ErrorRose)
            ) { Text("Log Out") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun SessionExpiredDialog(onSignInAgain: () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(P360Spacing.radiusLg),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
        ) {
            MdbErrorPage(
                motif = MdbErrorMotif.CLOCK,
                toneFg = InfoBlue,
                toneSoft = InfoBlueSoft,
                digitLeft = "4",
                digitRight = "1",
                title = "Your session has expired",
                description = "For your security we sign you out after a while. Sign in again to pick up where you left off.",
                primaryLabel = "Sign In Again",
                onPrimary = onSignInAgain
            )
        }
    }
}

@Composable
fun SuccessConfirmationDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessGreen) },
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        }
    )
}

data class EvidenceAttachmentState(
    val uri: Uri? = null,
    val fileName: String = "",
    val fileSizeBytes: Long = 0L,
    val mimeType: String = "application/pdf",
    val isUploading: Boolean = false,
    val uploadProgress: Float = 0f,
    val uploadError: String? = null,
    val uploadedSuccess: Boolean = false
)

@Composable
fun EvidenceUploadCard(
    state: EvidenceAttachmentState,
    onPickFile: () -> Unit,
    onCaptureCamera: () -> Unit,
    onRetryUpload: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCertificatePreview by remember { mutableStateOf(false) }

    P360Card(modifier = modifier, borderColor = if (state.uploadError != null) ErrorRoseBorder else MaterialTheme.colorScheme.outline) {
        Text("Supporting Evidence / Certificate", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(4.dp))
        Text(
            "Accepted formats: PDF, JPG, PNG (max 10 MB)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))

        if (state.uri == null && state.fileName.isBlank()) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onPickFile,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Select File")
                }
                OutlinedButton(
                    onClick = onCaptureCamera,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Camera")
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (state.mimeType.contains("pdf")) Icons.Rounded.PictureAsPdf else Icons.Rounded.Image,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.fileName.ifBlank { "Selected Document" },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (state.fileSizeBytes > 0) {
                        Text(
                            text = "${(state.fileSizeBytes / 1024).coerceAtLeast(1)} KB",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                IconButton(onClick = onPickFile) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = "Replace file", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { showCertificatePreview = true }) {
                    Icon(Icons.Rounded.Visibility, contentDescription = "Preview certificate", tint = IndigoAccent)
                }
                IconButton(onClick = onRemove) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove file", tint = ErrorRose)
                }
            }

            if (showCertificatePreview) {
                CertificatePreviewDialog(
                    state = state,
                    onDismiss = { showCertificatePreview = false }
                )
            }

            if (state.uri != null && state.mimeType.startsWith("image/")) {
                Spacer(Modifier.height(8.dp))
                AsyncImage(
                    model = state.uri,
                    contentDescription = "Selected evidence preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            }

            if (state.isUploading) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { state.uploadProgress.coerceIn(0.1f, 1f) },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Uploading evidence...", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
            }
            if (state.uploadedSuccess) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                    Text("Evidence attached", style = MaterialTheme.typography.bodySmall, color = SuccessGreen)
                }
            }
            if (!state.uploadError.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(state.uploadError, style = MaterialTheme.typography.bodySmall, color = ErrorRose, modifier = Modifier.weight(1f))
                    TextButton(onClick = onRetryUpload) { Text("Retry") }
                }
            }
        }
    }
}

@Composable
fun ApprovalTimelineCard(
    status: String,
    submittedAt: String? = null,
    inchargeAt: String? = null,
    inchargeComment: String? = null,
    hodAt: String? = null,
    hodComment: String? = null,
    iqacAt: String? = null,
    iqacComment: String? = null
) {
    val parsed = AcademicStatus.fromApi(status)
    val steps = listOf(
        TimelineStep("Faculty Submission", submittedAt ?: "Created", isDone = parsed != AcademicStatus.DRAFT),
        TimelineStep("Dept. In-charge Verification", inchargeAt ?: "Pending", inchargeComment, isDone = inchargeAt != null, isRejected = parsed == AcademicStatus.REJECTED_INCHARGE),
        TimelineStep("HOD Approval", hodAt ?: "Pending", hodComment, isDone = hodAt != null, isRejected = parsed == AcademicStatus.REJECTED_HOD),
        TimelineStep("IQAC Final Verification", iqacAt ?: "Pending", iqacComment, isDone = iqacAt != null || parsed.isApproved, isRejected = parsed == AcademicStatus.REJECTED_IQAC)
    )
    P360Card {
        Text("Approval Workflow Timeline", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(12.dp))
        steps.forEachIndexed { idx, step ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val dotColor = when {
                        step.isRejected -> ErrorRose
                        step.isDone -> SuccessGreen
                        else -> MaterialTheme.colorScheme.outline
                    }
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    if (idx < steps.lastIndex) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(34.dp)
                                .background(if (step.isDone) SuccessGreenBorder else MaterialTheme.colorScheme.outline)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f).padding(bottom = 12.dp)) {
                    Text(step.title, style = MaterialTheme.typography.titleSmall)
                    Text(step.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (!step.comment.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier.padding(top = 4.dp),
                            color = if (step.isRejected) ErrorRoseSoft else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = step.comment,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (step.isRejected) ErrorRose else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class TimelineStep(
    val title: String,
    val subtitle: String,
    val comment: String? = null,
    val isDone: Boolean = false,
    val isRejected: Boolean = false
)

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun OfflineBanner() {
    Surface(
        color = ErrorRose,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.WifiOff, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(16.dp))
            Text(
                "No internet connection. Some actions may be unavailable.",
                style = MaterialTheme.typography.bodySmall,
                color = SurfaceWhite
            )
        }
    }
}

/**
 * Animated certificate preview dialog translated from D:\bundle\mydbxui-kit (dialog.css mdb-dialog-jelly),
 * with a circular close button in the top-right corner of the certificate card.
 */
@Composable
fun CertificatePreviewDialog(
    state: EvidenceAttachmentState,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val scale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.86f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow),
        label = "certDialogJellyScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "certDialogAlpha"
    )

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                },
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 16.dp
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "CERTIFICATE PREVIEW",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )

                    if (state.uri != null && state.mimeType.startsWith("image/")) {
                        AsyncImage(
                            model = state.uri,
                            contentDescription = "Certificate preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 180.dp, max = 320.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        )
                    } else {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.5.dp, IndigoAccent.copy(alpha = 0.28f))
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                                Text(
                                    text = state.fileName.ifBlank { "Attached Certificate" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (state.fileSizeBytes > 0) "${(state.fileSizeBytes / 1024).coerceAtLeast(1)} KB • ${state.mimeType}" else state.mimeType,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (state.uri != null) {
                                    P360PrimaryButton(
                                        text = "Open Full Document",
                                        icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                        onClick = {
                                            runCatching {
                                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                                    setDataAndType(state.uri, state.mimeType)
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(intent)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Close icon placed at top-right of certificate card
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close certificate preview",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun EvidenceViewerList(documents: List<EvidenceDocumentDto>) {
    val context = LocalContext.current
    P360Card {
        Text("Supporting Evidence (${documents.size})", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        if (documents.isEmpty()) {
            Text("No documents attached to this submission.", style = MaterialTheme.typography.bodySmall)
        } else {
            documents.forEach { doc ->
                val url = doc.fileUrl ?: doc.file
                val isImage = doc.mimeType?.startsWith("image/") == true ||
                    url?.endsWith(".png", true) == true ||
                    url?.endsWith(".jpg", true) == true ||
                    url?.endsWith(".jpeg", true) == true

                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            if (isImage) Icons.Rounded.Image else Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                doc.fileName.ifBlank { "Certificate Document" },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                "${(doc.fileSize / 1024).coerceAtLeast(1)} KB • ${doc.mimeType ?: "Document"}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (!url.isNullOrBlank()) {
                            TextButton(onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            }) {
                                Text("Open")
                            }
                        }
                    }
                    if (isImage && !url.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        AsyncImage(
                            model = url,
                            contentDescription = doc.fileName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                }
            }
        }
    }
}

private data class TutorialStep(val title: String, val body: String, val icon: ImageVector)

private fun tutorialStepsForRole(role: UserRole): List<TutorialStep> = when (role) {
    UserRole.HOD -> listOf(
        TutorialStep("Welcome, HOD", "Monitor your department's faculty activity metrics, pending approvals, and readiness at a glance.", Icons.Rounded.Dashboard),
        TutorialStep("Approval Queue", "Filter pending, verified, and correction items with kit chips and search faculty records cleanly.", Icons.Rounded.VerifiedUser),
        TutorialStep("Certificate Eye Preview", "Tap the Eye icon on any submission to inspect certificates and PDFs before deciding.", Icons.Rounded.Visibility),
        TutorialStep("Approve or Request Fix", "Approve verified records or send constructive remarks back to faculty for fast correction.", Icons.Rounded.TaskAlt),
        TutorialStep("Add Dept Faculty", "Create new Faculty accounts directly in your department with strong password validation.", Icons.Rounded.PersonAdd),
        TutorialStep("Formatted A4 PDF Reports", "Generate institutional/department reports cleanly aligned for NAAC and NBA documentation.", Icons.Rounded.PictureAsPdf)
    )
    UserRole.FACULTY -> listOf(
        TutorialStep("Faculty Overview", "Track total, approved, pending, and correction-needed submissions from your home screen.", Icons.Rounded.Dashboard),
        TutorialStep("16 Activity Categories", "Log FDPs, publications, patents, conferences, or save drafts any time before submitting.", Icons.Rounded.AddCircle),
        TutorialStep("Schedule Date & Time", "Pick activity dates and session times effortlessly with the unified kit calendar & time picker.", Icons.Rounded.CalendarMonth),
        TutorialStep("Upload & Eye Preview", "Attach PDF or image evidence and preview uploaded certificates using the Eye icon before submit.", Icons.Rounded.Visibility),
        TutorialStep("Live Approval Timeline", "Follow each activity across In-charge, HOD, and IQAC review stages in real time.", Icons.Rounded.Timeline),
        TutorialStep("Profile & Security", "Edit your profile details and enforce strong 8+ character passwords in one place.", Icons.Rounded.Security)
    )
    UserRole.COLLEGE_MANAGEMENT -> listOf(
        TutorialStep("Stage 1: Subscription Plan", "Activate your institutional plan cleanly before configuring campus coordination.", Icons.Rounded.CreditCard),
        TutorialStep("Stage 2: One-Time IQAC Setup", "Create your IQAC Coordinator account once — the setup form hides automatically afterwards.", Icons.Rounded.AdminPanelSettings),
        TutorialStep("Stage 3: Campus Overview", "Monitor faculty counts, department completion rates, and verified totals across campus.", Icons.Rounded.Business),
        TutorialStep("Billing & GST Invoices", "View subscription status, UPI/Razorpay payment records, and invoices from Billing tabs.", Icons.AutoMirrored.Rounded.ReceiptLong),
        TutorialStep("Consolidated PDF Reports", "Export institutional AQAR & verification summaries formatted for accreditation reviews.", Icons.Rounded.PictureAsPdf)
    )
    UserRole.IQAC -> listOf(
        TutorialStep("IQAC Audit Dashboard", "Oversee final institutional verification metrics and pending accreditation reviews.", Icons.Rounded.Dashboard),
        TutorialStep("Final Queue Sign-Off", "Inspect evidence documents and give final IQAC verification to lock records.", Icons.Rounded.Verified),
        TutorialStep("User & Role Management", "Invite, activate, or manage HODs, Department In-charges, and Faculty accounts.", Icons.Rounded.ManageAccounts),
        TutorialStep("AQAR Criteria Progress", "Track institutional evidence readiness across NAAC/NBA criteria cleanly.", Icons.Rounded.Assessment),
        TutorialStep("Annual AQAR Reports", "Download formatted A4 PDF summaries whenever audit inspections require proof.", Icons.Rounded.PictureAsPdf)
    )
    UserRole.DEPARTMENT_INCHARGE -> listOf(
        TutorialStep("In-charge Queue", "Verify initial faculty submissions for completeness and authentic certificate proof.", Icons.Rounded.Dashboard),
        TutorialStep("Smart Search & Chips", "Filter Pending, Verified, or Corr. records instantly with one tap.", Icons.Rounded.FilterList),
        TutorialStep("Inline Evidence Check", "Preview PDFs and certificate images cleanly right inside the detail view.", Icons.Rounded.Visibility),
        TutorialStep("Forward or Return", "Verify valid records toward HOD or return incomplete ones with clear remarks.", Icons.AutoMirrored.Rounded.Send),
        TutorialStep("Dept Roster & Reports", "View assigned department faculty progress and generate department PDF reports.", Icons.Rounded.Assessment)
    )
    UserRole.SUPER_ADMIN -> listOf(
        TutorialStep("Platform Control Center", "Track active institutions, verified totals, and subscription metrics globally.", Icons.Rounded.Dashboard),
        TutorialStep("4-Step College Onboarding", "Register new institutions smoothly with department Jelly checkboxes & validation.", Icons.Rounded.DomainAdd),
        TutorialStep("Plans & Billing Oversight", "Create or edit subscription plans and review institutional revenue.", Icons.Rounded.Payments),
        TutorialStep("System Health Monitor", "Inspect live service status and toggle maintenance mode safely when needed.", Icons.Rounded.HealthAndSafety),
        TutorialStep("Support Tickets", "Respond to campus technical tickets directly from the support module.", Icons.Rounded.SupportAgent)
    )
}

@Composable
fun RoleTutorialDialog(
    role: UserRole,
    onDismiss: () -> Unit
) {
    val steps = remember(role) { tutorialStepsForRole(role) }
    var index by remember { mutableIntStateOf(0) }
    val step = steps[index]

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(step.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("${role.shortLabel} Guide (${index + 1}/${steps.size})", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = "Skip",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(onClick = onDismiss).padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                    steps.indices.forEach { i ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (i <= index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                        )
                    }
                }
                Text(step.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(step.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            P360PrimaryButton(
                text = if (index < steps.lastIndex) "Next" else "Get Started",
                onClick = {
                    if (index < steps.lastIndex) index++ else onDismiss()
                },
                modifier = Modifier.widthIn(min = 110.dp)
            )
        },
        dismissButton = {
            if (index > 0) {
                P360OutlinedButton(
                    text = "Back",
                    onClick = { index-- },
                    modifier = Modifier.widthIn(min = 90.dp)
                )
            }
        }
    )
}
