package com.professor360.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.professor360.app.core.designsystem.*
import com.professor360.app.core.model.*
import com.professor360.app.core.update.AppUpdateUiState
import com.professor360.app.core.viewmodel.AppStartDestination
import com.professor360.app.core.viewmodel.AppStateViewModel
import com.professor360.app.features.common.*
import com.professor360.app.features.faculty.*
import com.professor360.app.features.management.*
import com.professor360.app.features.superadmin.*
import com.professor360.app.features.verification.*

private enum class AuthScreenMode {
    INSTITUTION_SELECTION,
    LOGIN,
    SUPER_ADMIN_LOGIN,
    FORGOT_PASSWORD,
    RESET_PASSWORD,
    ACCOUNT_ACTIVATION
}

private enum class SubRoute {
    NONE,
    PROFILE,
    CHANGE_PASSWORD,
    NOTIFICATIONS,
    HELP_SUPPORT,
    SETTINGS,
    REGISTER_INSTITUTION,
    INSTITUTION_DETAIL,
    CREATE_USER,
    VERIFICATION_DETAIL,
    ADD_ACTIVITY,
    EDIT_ACTIVITY,
    ACTIVITY_DETAIL,
    REPORTS,
    PLATFORM_SETTINGS,
    PLATFORM_SUPPORT,
    ACCREDITATION,
    DEPARTMENT_DETAIL,
    FACULTY_DETAIL
}

private data class NavTab(
    val id: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun Professor360Root(appViewModel: AppStateViewModel) {
    val session by appViewModel.sessionState.collectAsState()
    val updateState by appViewModel.updateState.collectAsState()
    val rootContext = androidx.compose.ui.platform.LocalContext.current
    var authMode by remember { mutableStateOf(AuthScreenMode.INSTITUTION_SELECTION) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        appViewModel.checkForAppUpdate(manual = false)
    }

    LaunchedEffect(session.startDestination) {
        authMode = when (session.startDestination) {
            AppStartDestination.LOGIN -> AuthScreenMode.LOGIN
            else -> AuthScreenMode.INSTITUTION_SELECTION
        }
    }

    when (val upd = updateState) {
        is AppUpdateUiState.Available -> if (upd.showDialog) AlertDialog(
            onDismissRequest = { if (!upd.manifest.mandatory) appViewModel.dismissAppUpdateDialog(upd.manifest) },
            icon = { Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("NEW UPDATE AVAILABLE!") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Installed: v${BuildConfig.VERSION_NAME}  →  Latest: v${upd.manifest.versionName}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (upd.manifest.releaseDate.isNotBlank()) {
                        Text("Released: ${upd.manifest.releaseDate.take(10)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (upd.manifest.effectiveNotes.isNotBlank()) {
                        Text("What's New:", style = MaterialTheme.typography.labelMedium)
                        Text(upd.manifest.effectiveNotes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        "Verified via HTTPS + SHA-256 checksum & signing key check. Your data and login session stay preserved.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TealSecondary
                    )
                }
            },
            confirmButton = {
                Button(onClick = { appViewModel.startAppUpdate(rootContext, upd.manifest) }) {
                    Text("UPDATE NOW")
                }
            },
            dismissButton = if (!upd.manifest.mandatory) {
                {
                    TextButton(onClick = { appViewModel.dismissAppUpdateDialog(upd.manifest) }) { Text("LATER") }
                }
            } else null
        )
        is AppUpdateUiState.NeedsInstallPermission -> AlertDialog(
            onDismissRequest = { appViewModel.dismissAppUpdateDialog(upd.manifest) },
            title = { Text("Enable Install Unknown Apps") },
            text = {
                Text(
                    "To update directly inside the app, enable \"Allow from this source\" for Professor360 in Android Settings, then return and tap Continue Update.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(onClick = { appViewModel.startAppUpdate(rootContext, upd.manifest) }) {
                    Text("Continue Update")
                }
            },
            dismissButton = {
                TextButton(onClick = { appViewModel.dismissAppUpdateDialog(upd.manifest) }) { Text("Cancel") }
            }
        )
        is AppUpdateUiState.Downloading -> AlertDialog(
            onDismissRequest = {},
            title = { Text("Downloading v${upd.manifest.versionName}...") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LinearProgressIndicator(
                        progress = { upd.progressPercent / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("${upd.progressPercent}% (${upd.downloadedMb} / ${upd.totalMb})", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {}
        )
        is AppUpdateUiState.Verifying -> AlertDialog(
            onDismissRequest = {},
            title = { Text("Verifying Update...") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text("Checking SHA-256 integrity, package ID, and signing certificate...", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {}
        )
        is AppUpdateUiState.ReadyToInstall -> AlertDialog(
            onDismissRequest = { appViewModel.dismissAppUpdateDialog(upd.manifest) },
            title = { Text("Ready to Install v${upd.manifest.versionName}") },
            text = {
                Text(
                    "SHA-256 & package signature verified. Confirm installation in Android's installer to update cleanly without losing app data.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(onClick = { appViewModel.startAppUpdate(rootContext, upd.manifest) }) {
                    Text("Open Installer")
                }
            },
            dismissButton = {
                TextButton(onClick = { appViewModel.dismissAppUpdateDialog(upd.manifest) }) { Text("Close") }
            }
        )
        is AppUpdateUiState.Error -> if (upd.manifest != null) {
            AlertDialog(
                onDismissRequest = { appViewModel.dismissAppUpdateDialog() },
                title = { Text("Update Error") },
                text = { Text(upd.message, style = MaterialTheme.typography.bodySmall) },
                confirmButton = {
                    Button(onClick = { appViewModel.startAppUpdate(rootContext, upd.manifest) }) {
                        Text("Retry")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { appViewModel.dismissAppUpdateDialog() }) { Text("Close") }
                }
            )
        }
        else -> Unit
    }

    if (session.sessionExpired) {
        SessionExpiredDialog(onSignInAgain = { appViewModel.dismissSessionExpired() })
    }

    if (showLogoutDialog) {
        LogoutConfirmationDialog(
            onConfirm = {
                showLogoutDialog = false
                appViewModel.logout()
            },
            onDismiss = { showLogoutDialog = false }
        )
    }

    if (session.isInitializing || session.startDestination == AppStartDestination.SPLASH) {
        SplashScreen()
        return
    }

    val user = session.user
    if (user == null) {
        when (authMode) {
            AuthScreenMode.INSTITUTION_SELECTION -> InstitutionSelectionScreen(
                api = appViewModel.api,
                onInstitutionSelected = { inst ->
                    appViewModel.selectInstitution(inst)
                    authMode = AuthScreenMode.LOGIN
                },
                onSuperAdminLoginClick = { authMode = AuthScreenMode.SUPER_ADMIN_LOGIN }
            )
            AuthScreenMode.LOGIN -> LoginScreen(
                institution = session.selectedInstitution,
                appViewModel = appViewModel,
                onChangeInstitution = {
                    appViewModel.clearInstitution()
                    authMode = AuthScreenMode.INSTITUTION_SELECTION
                },
                onForgotPassword = { authMode = AuthScreenMode.FORGOT_PASSWORD },
                onAccountActivation = { authMode = AuthScreenMode.ACCOUNT_ACTIVATION },
                onSuperAdminLogin = { authMode = AuthScreenMode.SUPER_ADMIN_LOGIN }
            )
            AuthScreenMode.SUPER_ADMIN_LOGIN -> SuperAdminLoginScreen(
                appViewModel = appViewModel,
                onBackToInstitutions = { authMode = AuthScreenMode.INSTITUTION_SELECTION },
                onForgotPassword = { authMode = AuthScreenMode.FORGOT_PASSWORD }
            )
            AuthScreenMode.FORGOT_PASSWORD -> ForgotPasswordScreen(
                api = appViewModel.api,
                onBack = { authMode = AuthScreenMode.LOGIN },
                onGoToReset = { authMode = AuthScreenMode.RESET_PASSWORD }
            )
            AuthScreenMode.RESET_PASSWORD -> ResetPasswordScreen(
                api = appViewModel.api,
                onBack = { authMode = AuthScreenMode.LOGIN },
                onCompleted = { authMode = AuthScreenMode.LOGIN }
            )
            AuthScreenMode.ACCOUNT_ACTIVATION -> ResetPasswordScreen(
                api = appViewModel.api,
                title = "Activate Account",
                subtitle = "Enter your activation token and set your password to activate your account.",
                onBack = { authMode = AuthScreenMode.LOGIN },
                onCompleted = { authMode = AuthScreenMode.LOGIN }
            )
        }
        return
    }

    // College Management 3-stage onboarding gates
    when (session.startDestination) {
        AppStartDestination.MANAGEMENT_SUBSCRIPTION_GATE -> {
            ManagementSubscriptionGateScreen(
                api = appViewModel.api,
                currentSubscription = session.managementSubscription,
                onSubscriptionActivated = { sub -> appViewModel.onManagementSubscriptionActivated(sub) },
                onLogoutClick = { showLogoutDialog = true }
            )
            return
        }
        AppStartDestination.MANAGEMENT_IQAC_SETUP_GATE -> {
            OneTimeIqacSetupScreen(
                api = appViewModel.api,
                onIqacCreated = { appViewModel.onManagementIqacCreated() },
                onLogoutClick = { showLogoutDialog = true }
            )
            return
        }
        else -> Unit
    }

    AuthenticatedRoleShell(
        user = user,
        institution = session.selectedInstitution,
        unreadCount = session.unreadNotifications,
        isOnline = session.isOnline,
        appViewModel = appViewModel,
        onLogoutClick = { showLogoutDialog = true }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedRoleShell(
    user: UserDto,
    institution: InstitutionDto?,
    unreadCount: Int,
    isOnline: Boolean,
    appViewModel: AppStateViewModel,
    onLogoutClick: () -> Unit
) {
    val role = user.roleEnum
    val tabs = remember(role) { tabsForRole(role) }
    var selectedTab by remember(role) { mutableStateOf(tabs.first().id) }
    var subRoute by remember { mutableStateOf(SubRoute.NONE) }
    var selectedInstitutionDetail by remember { mutableStateOf<InstitutionDto?>(null) }
    var selectedDepartmentDetail by remember { mutableStateOf<DepartmentDto?>(null) }
    var selectedFacultyDetail by remember { mutableStateOf<UserDto?>(null) }
    var selectedVerificationId by remember { mutableStateOf<String?>(null) }
    var selectedActivity by remember { mutableStateOf<ActivityDto?>(null) }
    var facultyActivitiesFilter by remember { mutableStateOf("ALL") }
    var showMoreSheet by remember { mutableStateOf(false) }

    if (showMoreSheet) {
        ModalBottomSheet(onDismissRequest = { showMoreSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = P360Spacing.lg, vertical = 12.dp)) {
                Text("${role.displayName} Menu", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                if (role == UserRole.IQAC) {
                    MoreMenuRow("Accreditation & AQAR", Icons.Rounded.Verified) {
                        showMoreSheet = false
                        subRoute = SubRoute.ACCREDITATION
                    }
                }
                if (role == UserRole.SUPER_ADMIN) {
                    MoreMenuRow("Platform Settings & Health", Icons.Rounded.Dns) {
                        showMoreSheet = false
                        subRoute = SubRoute.PLATFORM_SETTINGS
                    }
                    MoreMenuRow("Platform Technical Support", Icons.Rounded.SupportAgent) {
                        showMoreSheet = false
                        subRoute = SubRoute.PLATFORM_SUPPORT
                    }
                }
                MoreMenuRow("Notifications (${unreadCount})", Icons.Rounded.Notifications) {
                    showMoreSheet = false
                    subRoute = SubRoute.NOTIFICATIONS
                }
                MoreMenuRow("My Profile", Icons.Rounded.Person) {
                    showMoreSheet = false
                    subRoute = SubRoute.PROFILE
                }
                MoreMenuRow("Settings", Icons.Rounded.Settings) {
                    showMoreSheet = false
                    subRoute = SubRoute.SETTINGS
                }
                MoreMenuRow("Help & Technical Support", Icons.Rounded.SupportAgent) {
                    showMoreSheet = false
                    subRoute = SubRoute.HELP_SUPPORT
                }
                MoreMenuRow("Log Out", Icons.AutoMirrored.Rounded.Logout) {
                    showMoreSheet = false
                    onLogoutClick()
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    val shellContext = androidx.compose.ui.platform.LocalContext.current
    val userPrefs = remember(shellContext) { shellContext.getSharedPreferences("p360_prefs", android.content.Context.MODE_PRIVATE) }
    var avatarPrefUri by remember(user.id) { mutableStateOf(userPrefs.getString("avatar_uri_${user.id}", null)) }
    DisposableEffect(userPrefs, user.id) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { prefs, key ->
            if (key == "avatar_uri_${user.id}") {
                avatarPrefUri = prefs.getString(key, null)
            }
        }
        userPrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { userPrefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (!isOnline) {
                OfflineBanner()
            }
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                tabs.forEach { tab ->
                    val isSelected = when {
                        tab.id == "add_activity" -> subRoute == SubRoute.ADD_ACTIVITY
                        tab.id == "profile" -> subRoute == SubRoute.PROFILE || (subRoute == SubRoute.NONE && selectedTab == "profile")
                        tab.id == "alerts" -> subRoute == SubRoute.NOTIFICATIONS || (subRoute == SubRoute.NONE && selectedTab == "alerts")
                        else -> subRoute == SubRoute.NONE && selectedTab == tab.id
                    }
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = {
                            if (tab.id == "more") {
                                showMoreSheet = true
                            } else if (tab.id == "add_activity") {
                                subRoute = SubRoute.ADD_ACTIVITY
                            } else {
                                subRoute = SubRoute.NONE
                                selectedTab = tab.id
                            }
                        },
                        icon = {
                            if (tab.id == "profile") {
                                val dpModel: Any? = avatarPrefUri ?: user.profilePicture
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(androidx.compose.foundation.shape.CircleShape)
                                        .background(if (isSelected) IndigoSoft else MaterialTheme.colorScheme.surfaceVariant)
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) IndigoAccent else MaterialTheme.colorScheme.outline,
                                            shape = androidx.compose.foundation.shape.CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (dpModel != null) {
                                        coil.compose.AsyncImage(
                                            model = dpModel,
                                            contentDescription = "Profile DP",
                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Text(
                                            text = user.resolvedName.take(1).uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) IndigoAccent else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            } else if (tab.id == "alerts" && unreadCount > 0) {
                                BadgedBox(badge = { Badge(containerColor = ErrorRose) { Text(unreadCount.toString()) } }) {
                                    Icon(tab.icon, contentDescription = tab.label)
                                }
                            } else {
                                Icon(tab.icon, contentDescription = tab.label)
                            }
                        },
                        label = { Text(tab.label, maxLines = 1) }
                    )
                }
            }
        }
    ) { innerPadding ->
        var showRoleTutorial by remember(role) {
            mutableStateOf(!userPrefs.getBoolean("tut_seen_${role.apiValue}", false))
        }
        if (showRoleTutorial) {
            RoleTutorialDialog(
                role = role,
                onDismiss = {
                    userPrefs.edit().putBoolean("tut_seen_${role.apiValue}", true).apply()
                    showRoleTutorial = false
                }
            )
        }
        Box(modifier = Modifier.fillMaxSize().padding(bottom = innerPadding.calculateBottomPadding())) {
            when (subRoute) {
                SubRoute.PROFILE -> ProfileScreen(
                    user = user,
                    institution = institution,
                    api = appViewModel.api,
                    onBack = { subRoute = SubRoute.NONE },
                    onChangePassword = { subRoute = SubRoute.CHANGE_PASSWORD },
                    onSettings = { subRoute = SubRoute.SETTINGS },
                    onHelpSupport = { subRoute = SubRoute.HELP_SUPPORT },
                    onLogoutClick = onLogoutClick,
                    onUserUpdated = { appViewModel.bootstrapSession() },
                    onSwitchPreviewRole = if (appViewModel.isSampleMode) {
                        { targetRole ->
                            subRoute = SubRoute.NONE
                            appViewModel.quickSampleLogin(targetRole)
                        }
                    } else null
                )
                SubRoute.CHANGE_PASSWORD -> ChangePasswordScreen(api = appViewModel.api, onBack = { subRoute = SubRoute.PROFILE })
                SubRoute.NOTIFICATIONS -> NotificationsScreen(
                    api = appViewModel.api,
                    onBack = { subRoute = SubRoute.NONE },
                    onUnreadChanged = { appViewModel.refreshUnreadCount() },
                    onOpenRelatedActivity = { id ->
                        if (role == UserRole.HOD || role == UserRole.DEPARTMENT_INCHARGE || role == UserRole.IQAC) {
                            selectedVerificationId = id
                            subRoute = SubRoute.VERIFICATION_DETAIL
                        } else {
                            subRoute = SubRoute.NONE
                        }
                    }
                )
                SubRoute.HELP_SUPPORT -> HelpSupportScreen(api = appViewModel.api, onBack = { subRoute = SubRoute.NONE })
                SubRoute.SETTINGS -> SettingsScreen(
                    appViewModel = appViewModel,
                    user = user,
                    onBack = { subRoute = SubRoute.NONE },
                    onChangePassword = { subRoute = SubRoute.CHANGE_PASSWORD }
                )
                SubRoute.REGISTER_INSTITUTION -> if (role != UserRole.SUPER_ADMIN) {
                    AccessDeniedView(onBack = { subRoute = SubRoute.NONE })
                } else {
                    InstitutionRegistrationScreen(
                        api = appViewModel.api,
                        onBack = { subRoute = SubRoute.NONE },
                        onCompleted = { subRoute = SubRoute.NONE }
                    )
                }
                SubRoute.INSTITUTION_DETAIL -> if (role != UserRole.SUPER_ADMIN || selectedInstitutionDetail == null) {
                    AccessDeniedView(onBack = { subRoute = SubRoute.NONE })
                } else {
                    InstitutionDetailScreen(
                        api = appViewModel.api,
                        institution = selectedInstitutionDetail!!,
                        onBack = { subRoute = SubRoute.NONE }
                    )
                }
                SubRoute.CREATE_USER -> if (role != UserRole.IQAC && role != UserRole.HOD) {
                    AccessDeniedView("Only IQAC Coordinators or HODs can create faculty accounts.") {
                        subRoute = SubRoute.NONE
                    }
                } else {
                    CreateInstitutionUserScreen(
                        api = appViewModel.api,
                        creatorRole = role,
                        defaultDepartmentId = user.departmentId,
                        onBack = { subRoute = SubRoute.NONE },
                        onCreated = { subRoute = SubRoute.NONE }
                    )
                }
                SubRoute.VERIFICATION_DETAIL -> VerificationDetailScreen(
                    role = role,
                    verificationId = selectedVerificationId.orEmpty(),
                    api = appViewModel.api,
                    onBack = { subRoute = SubRoute.NONE },
                    onDecisionRecorded = { subRoute = SubRoute.NONE }
                )
                SubRoute.ADD_ACTIVITY -> AddEditActivityScreen(
                    api = appViewModel.api,
                    existingActivity = null,
                    onBack = { subRoute = SubRoute.NONE },
                    onSaved = {
                        subRoute = SubRoute.NONE
                        selectedTab = "activities"
                    }
                )
                SubRoute.EDIT_ACTIVITY -> AddEditActivityScreen(
                    api = appViewModel.api,
                    existingActivity = selectedActivity,
                    onBack = { subRoute = SubRoute.ACTIVITY_DETAIL },
                    onSaved = { subRoute = SubRoute.NONE }
                )
                SubRoute.ACTIVITY_DETAIL -> if (selectedActivity != null) {
                    ActivityDetailScreen(
                        api = appViewModel.api,
                        activity = selectedActivity!!,
                        onBack = { subRoute = SubRoute.NONE },
                        onEditAndResubmit = { act ->
                            selectedActivity = act
                            subRoute = SubRoute.EDIT_ACTIVITY
                        }
                    )
                } else {
                    subRoute = SubRoute.NONE
                }
                SubRoute.REPORTS -> ReportsScreen(
                    role = role,
                    api = appViewModel.api,
                    onBack = { subRoute = SubRoute.NONE }
                )
                SubRoute.PLATFORM_SETTINGS -> if (role != UserRole.SUPER_ADMIN) AccessDeniedView(onBack = { subRoute = SubRoute.NONE })
                else PlatformSettingsScreen(api = appViewModel.api, onBack = { subRoute = SubRoute.NONE })
                SubRoute.PLATFORM_SUPPORT -> if (role != UserRole.SUPER_ADMIN) AccessDeniedView(onBack = { subRoute = SubRoute.NONE })
                else SuperAdminSupportScreen(api = appViewModel.api, onBack = { subRoute = SubRoute.NONE })
                SubRoute.ACCREDITATION -> if (role != UserRole.IQAC) AccessDeniedView(onBack = { subRoute = SubRoute.NONE })
                else AccreditationScreen(api = appViewModel.api, onBack = { subRoute = SubRoute.NONE })
                SubRoute.DEPARTMENT_DETAIL -> if (selectedDepartmentDetail != null) {
                    DepartmentDetailScreen(
                        department = selectedDepartmentDetail!!,
                        api = appViewModel.api,
                        onBack = { subRoute = SubRoute.NONE }
                    )
                } else {
                    subRoute = SubRoute.NONE
                }
                SubRoute.FACULTY_DETAIL -> if (selectedFacultyDetail != null) {
                    FacultyDetailScreen(
                        faculty = selectedFacultyDetail!!,
                        api = appViewModel.api,
                        onBack = { subRoute = SubRoute.NONE }
                    )
                } else {
                    subRoute = SubRoute.NONE
                }
                SubRoute.NONE -> when (role) {
                UserRole.SUPER_ADMIN -> when (selectedTab) {
                    "dashboard" -> SuperAdminDashboardScreen(
                        api = appViewModel.api,
                        unreadCount = unreadCount,
                        onNotificationsClick = { subRoute = SubRoute.NOTIFICATIONS },
                        onProfileClick = { subRoute = SubRoute.PROFILE },
                        onNavigateInstitutions = { selectedTab = "institutions" },
                        onNavigateRegisterInstitution = { subRoute = SubRoute.REGISTER_INSTITUTION },
                        onNavigateSubscriptions = { selectedTab = "subscriptions" },
                        onOpenInstitutionDetail = {
                            selectedInstitutionDetail = it
                            subRoute = SubRoute.INSTITUTION_DETAIL
                        }
                    )
                    "institutions" -> InstitutionListScreen(
                        api = appViewModel.api,
                        onRegisterClick = { subRoute = SubRoute.REGISTER_INSTITUTION },
                        onOpenDetail = {
                            selectedInstitutionDetail = it
                            subRoute = SubRoute.INSTITUTION_DETAIL
                        }
                    )
                    "subscriptions" -> SuperAdminSubscriptionsScreen(api = appViewModel.api)
                    "profile" -> ProfileScreen(
                        user = user,
                        institution = institution,
                        api = appViewModel.api,
                        onChangePassword = { subRoute = SubRoute.CHANGE_PASSWORD },
                        onSettings = { subRoute = SubRoute.SETTINGS },
                        onHelpSupport = { subRoute = SubRoute.HELP_SUPPORT },
                        onLogoutClick = onLogoutClick,
                        onUserUpdated = { appViewModel.bootstrapSession() },
                        onSwitchPreviewRole = if (appViewModel.isSampleMode) {
                            { targetRole ->
                                subRoute = SubRoute.NONE
                                appViewModel.quickSampleLogin(targetRole)
                            }
                        } else null
                    )
                }

                UserRole.COLLEGE_MANAGEMENT -> when (selectedTab) {
                    "dashboard" -> ManagementDashboardScreen(
                        api = appViewModel.api,
                        unreadCount = unreadCount,
                        onNotificationsClick = { subRoute = SubRoute.NOTIFICATIONS },
                        onProfileClick = { subRoute = SubRoute.PROFILE },
                        onOpenDepartments = { selectedTab = "departments" },
                        onOpenBilling = { selectedTab = "billing" },
                        onOpenReports = { selectedTab = "reports" }
                    )
                    "departments" -> DepartmentAndFacultyScreen(
                        role = role,
                        api = appViewModel.api,
                        onOpenDepartmentDetail = { dept ->
                            selectedDepartmentDetail = dept
                            subRoute = SubRoute.DEPARTMENT_DETAIL
                        },
                        onOpenFacultyDetail = { fac ->
                            selectedFacultyDetail = fac
                            subRoute = SubRoute.FACULTY_DETAIL
                        }
                    )
                    "reports" -> ReportsScreen(role = role, api = appViewModel.api)
                    "billing" -> ManagementBillingScreen(api = appViewModel.api)
                    "profile" -> ProfileScreen(
                        user = user,
                        institution = institution,
                        api = appViewModel.api,
                        onChangePassword = { subRoute = SubRoute.CHANGE_PASSWORD },
                        onSettings = { subRoute = SubRoute.SETTINGS },
                        onHelpSupport = { subRoute = SubRoute.HELP_SUPPORT },
                        onLogoutClick = onLogoutClick,
                        onUserUpdated = { appViewModel.bootstrapSession() },
                        onSwitchPreviewRole = if (appViewModel.isSampleMode) {
                            { targetRole ->
                                subRoute = SubRoute.NONE
                                appViewModel.quickSampleLogin(targetRole)
                            }
                        } else null
                    )
                }

                UserRole.IQAC -> when (selectedTab) {
                    "dashboard" -> RoleDashboardScreen(
                        role = role,
                        api = appViewModel.api,
                        unreadCount = unreadCount,
                        onNotificationsClick = { subRoute = SubRoute.NOTIFICATIONS },
                        onProfileClick = { subRoute = SubRoute.PROFILE },
                        onOpenQueue = { selectedTab = "verify" },
                        onOpenVerificationDetail = { id ->
                            selectedVerificationId = id
                            subRoute = SubRoute.VERIFICATION_DETAIL
                        },
                        onOpenUsers = { selectedTab = "users" },
                        onOpenReports = { selectedTab = "reports" }
                    )
                    "verify" -> VerificationQueueScreen(
                        role = role,
                        api = appViewModel.api,
                        onOpenDetail = { id ->
                            selectedVerificationId = id
                            subRoute = SubRoute.VERIFICATION_DETAIL
                        }
                    )
                    "users" -> IqacUserManagementScreen(
                        api = appViewModel.api,
                        onCreateUserClick = { subRoute = SubRoute.CREATE_USER }
                    )
                    "reports" -> ReportsScreen(role = role, api = appViewModel.api)
                    "profile" -> ProfileScreen(
                        user = user,
                        institution = institution,
                        api = appViewModel.api,
                        onChangePassword = { subRoute = SubRoute.CHANGE_PASSWORD },
                        onSettings = { subRoute = SubRoute.SETTINGS },
                        onHelpSupport = { subRoute = SubRoute.HELP_SUPPORT },
                        onLogoutClick = onLogoutClick,
                        onUserUpdated = { appViewModel.bootstrapSession() },
                        onSwitchPreviewRole = if (appViewModel.isSampleMode) {
                            { targetRole ->
                                subRoute = SubRoute.NONE
                                appViewModel.quickSampleLogin(targetRole)
                            }
                        } else null
                    )
                }

                UserRole.HOD, UserRole.DEPARTMENT_INCHARGE -> when (selectedTab) {
                    "dashboard" -> RoleDashboardScreen(
                        role = role,
                        api = appViewModel.api,
                        unreadCount = unreadCount,
                        onNotificationsClick = { subRoute = SubRoute.NOTIFICATIONS },
                        onProfileClick = { subRoute = SubRoute.PROFILE },
                        onOpenQueue = { selectedTab = "verify" },
                        onOpenVerificationDetail = { id ->
                            selectedVerificationId = id
                            subRoute = SubRoute.VERIFICATION_DETAIL
                        },
                        onOpenReports = { selectedTab = "reports" }
                    )
                    "verify" -> VerificationQueueScreen(
                        role = role,
                        api = appViewModel.api,
                        onOpenDetail = { id ->
                            selectedVerificationId = id
                            subRoute = SubRoute.VERIFICATION_DETAIL
                        }
                    )
                    "faculty" -> DepartmentAndFacultyScreen(
                        role = role,
                        api = appViewModel.api,
                        onAddFacultyClick = if (role == UserRole.HOD) { { subRoute = SubRoute.CREATE_USER } } else null,
                        onOpenFacultyDetail = { fac ->
                            selectedFacultyDetail = fac
                            subRoute = SubRoute.FACULTY_DETAIL
                        }
                    )
                    "reports" -> ReportsScreen(role = role, api = appViewModel.api)
                    "profile" -> ProfileScreen(
                        user = user,
                        institution = institution,
                        api = appViewModel.api,
                        onChangePassword = { subRoute = SubRoute.CHANGE_PASSWORD },
                        onSettings = { subRoute = SubRoute.SETTINGS },
                        onHelpSupport = { subRoute = SubRoute.HELP_SUPPORT },
                        onLogoutClick = onLogoutClick,
                        onUserUpdated = { appViewModel.bootstrapSession() },
                        onSwitchPreviewRole = if (appViewModel.isSampleMode) {
                            { targetRole ->
                                subRoute = SubRoute.NONE
                                appViewModel.quickSampleLogin(targetRole)
                            }
                        } else null
                    )
                }

                UserRole.FACULTY -> when (selectedTab) {
                    "dashboard" -> FacultyDashboardScreen(
                        api = appViewModel.api,
                        user = user,
                        unreadCount = unreadCount,
                        onNotificationsClick = { subRoute = SubRoute.NOTIFICATIONS },
                        onProfileClick = { selectedTab = "profile" },
                        onQuickAddActivity = { subRoute = SubRoute.ADD_ACTIVITY },
                        onOpenActivities = { filter ->
                            facultyActivitiesFilter = filter
                            selectedTab = "activities"
                        },
                        onOpenActivityDetail = { act ->
                            selectedActivity = act
                            subRoute = SubRoute.ACTIVITY_DETAIL
                        },
                        onOpenReports = { subRoute = SubRoute.REPORTS }
                    )
                    "activities" -> MyActivitiesScreen(
                        api = appViewModel.api,
                        initialFilter = facultyActivitiesFilter,
                        onAddClick = { subRoute = SubRoute.ADD_ACTIVITY },
                        onOpenDetail = { act ->
                            selectedActivity = act
                            subRoute = SubRoute.ACTIVITY_DETAIL
                        }
                    )
                    "alerts" -> NotificationsScreen(
                        api = appViewModel.api,
                        onUnreadChanged = { appViewModel.refreshUnreadCount() },
                        onOpenRelatedActivity = { _ -> selectedTab = "activities" }
                    )
                    "profile" -> ProfileScreen(
                        user = user,
                        institution = institution,
                        api = appViewModel.api,
                        onChangePassword = { subRoute = SubRoute.CHANGE_PASSWORD },
                        onSettings = { subRoute = SubRoute.SETTINGS },
                        onHelpSupport = { subRoute = SubRoute.HELP_SUPPORT },
                        onLogoutClick = onLogoutClick,
                        onUserUpdated = { appViewModel.bootstrapSession() },
                        onSwitchPreviewRole = if (appViewModel.isSampleMode) {
                            { targetRole ->
                                subRoute = SubRoute.NONE
                                appViewModel.quickSampleLogin(targetRole)
                            }
                        } else null
                    )
                }
                }
            }
        }
    }
}

@Composable
private fun MoreMenuRow(label: String, icon: ImageVector, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp)
    ) {
        Icon(icon, contentDescription = null)
        Spacer(Modifier.width(12.dp))
        Text(label, modifier = Modifier.weight(1f))
        Icon(Icons.Rounded.ChevronRight, contentDescription = null)
    }
}

private fun tabsForRole(role: UserRole): List<NavTab> = when (role) {
    UserRole.SUPER_ADMIN -> listOf(
        NavTab("dashboard", "Home", Icons.Rounded.Dashboard),
        NavTab("institutions", "Colleges", Icons.Rounded.AccountBalance),
        NavTab("subscriptions", "Billing", Icons.Rounded.CreditCard),
        NavTab("profile", "Profile", Icons.Rounded.Person)
    )
    UserRole.COLLEGE_MANAGEMENT -> listOf(
        NavTab("dashboard", "Overview", Icons.Rounded.Dashboard),
        NavTab("departments", "Depts", Icons.Rounded.Apartment),
        NavTab("reports", "Reports", Icons.Rounded.Assessment),
        NavTab("billing", "Billing", Icons.Rounded.CreditCard),
        NavTab("profile", "Profile", Icons.Rounded.Person)
    )
    UserRole.IQAC -> listOf(
        NavTab("dashboard", "Home", Icons.Rounded.Dashboard),
        NavTab("verify", "Verify", Icons.AutoMirrored.Rounded.FactCheck),
        NavTab("users", "Users", Icons.Rounded.GroupAdd),
        NavTab("reports", "Reports", Icons.Rounded.Assessment),
        NavTab("profile", "Profile", Icons.Rounded.Person)
    )
    UserRole.HOD -> listOf(
        NavTab("dashboard", "Home", Icons.Rounded.Dashboard),
        NavTab("verify", "Approvals", Icons.Rounded.Approval),
        NavTab("faculty", "Faculty", Icons.Rounded.Groups),
        NavTab("reports", "Reports", Icons.Rounded.Assessment),
        NavTab("profile", "Profile", Icons.Rounded.Person)
    )
    UserRole.DEPARTMENT_INCHARGE -> listOf(
        NavTab("dashboard", "Home", Icons.Rounded.Dashboard),
        NavTab("verify", "Verify", Icons.AutoMirrored.Rounded.FactCheck),
        NavTab("faculty", "Faculty", Icons.Rounded.Groups),
        NavTab("reports", "Reports", Icons.Rounded.Assessment),
        NavTab("profile", "Profile", Icons.Rounded.Person)
    )
    UserRole.FACULTY -> listOf(
        NavTab("dashboard", "Home", Icons.Rounded.Home),
        NavTab("activities", "Activities", Icons.Rounded.FolderCopy),
        NavTab("add_activity", "Add", Icons.Rounded.AddCircle),
        NavTab("alerts", "Alerts", Icons.Rounded.Notifications),
        NavTab("profile", "Profile", Icons.Rounded.Person)
    )
}
