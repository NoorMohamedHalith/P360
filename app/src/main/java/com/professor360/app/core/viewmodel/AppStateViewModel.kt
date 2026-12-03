package com.professor360.app.core.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.professor360.app.BuildConfig
import com.professor360.app.Professor360App
import com.professor360.app.core.model.*
import com.professor360.app.core.network.NetworkModule
import com.professor360.app.core.network.SampleCatalog
import com.professor360.app.core.network.UiResult
import com.professor360.app.core.network.safeApiCall
import com.professor360.app.core.update.AppUpdateChecker
import com.professor360.app.core.update.AppUpdateUiState
import com.professor360.app.core.update.AppVersionManifest
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class AppStartDestination {
    SPLASH,
    INSTITUTION_SELECTION,
    LOGIN,
    MANAGEMENT_SUBSCRIPTION_GATE,
    MANAGEMENT_IQAC_SETUP_GATE,
    ROLE_HOME
}

data class SessionUiState(
    val isInitializing: Boolean = true,
    val isOnline: Boolean = true,
    val startDestination: AppStartDestination = AppStartDestination.SPLASH,
    val user: UserDto? = null,
    val selectedInstitution: InstitutionDto? = null,
    val unreadNotifications: Int = 0,
    val sessionExpired: Boolean = false,
    val managementSubscription: SubscriptionDto? = null,
    val iqacExistsForCollege: Boolean = false
)

class AppStateViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as Professor360App).container
    val api = container.api
    val resilientApi = container.resilientApi
    val tokenManager = container.tokenManager
    private val testPrefs = application.getSharedPreferences("p360_test_auth_prefs", Context.MODE_PRIVATE)
    val isSampleMode: Boolean
        get() = resilientApi.isSampleMode

    private val _sessionState = MutableStateFlow(SessionUiState())
    val sessionState: StateFlow<SessionUiState> = _sessionState.asStateFlow()

    private val _updateState = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Idle)
    val updateState: StateFlow<AppUpdateUiState> = _updateState.asStateFlow()

    private var startupUpdateChecked = false
    private var startupUpdateSucceeded = false

    init {
        viewModelScope.launch {
            var wasOnline = false
            container.connectivityObserver.isOnlineFlow.collect { online ->
                _sessionState.update { it.copy(isOnline = online) }
                if (online && !wasOnline && !startupUpdateSucceeded) {
                    checkForAppUpdate(manual = false)
                }
                wasOnline = online
            }
        }
        viewModelScope.launch {
            NetworkModule.sessionExpiredEvents.collect {
                _sessionState.update { it.copy(sessionExpired = true, user = null) }
            }
        }
        bootstrapSession()
    }

    fun bootstrapSession() {
        viewModelScope.launch {
            _sessionState.update { it.copy(isInitializing = true) }
            val savedInst = tokenManager.institutionFlow.first()
            val savedToken = tokenManager.getAccessToken()
            val savedUser = tokenManager.userFlow.first()

            if (savedToken.isNullOrBlank()) {
                val explicitlyLoggedOut = testPrefs.getBoolean("explicitly_logged_out", false)
                if (!explicitlyLoggedOut) {
                    val saUser = resilientApi.activateSampleSession(UserRole.SUPER_ADMIN, null)
                    tokenManager.saveSession("sample-access-SUPER_ADMIN", "sample-refresh-SUPER_ADMIN", saUser)
                    resolvePostLoginDestination(saUser, null)
                    return@launch
                }
                _sessionState.update {
                    it.copy(
                        isInitializing = false,
                        selectedInstitution = savedInst,
                        startDestination = if (savedInst != null) AppStartDestination.LOGIN else AppStartDestination.INSTITUTION_SELECTION
                    )
                }
                return@launch
            }

            if (savedToken.startsWith("sample-access-") && savedUser != null) {
                resilientApi.activateSampleSession(savedUser.roleEnum, savedInst)
                resolvePostLoginDestination(savedUser, savedInst)
                return@launch
            }

            when (val meResult = safeApiCall { api.getMe() }) {
                is UiResult.Success -> {
                    tokenManager.saveUser(meResult.data)
                    resolvePostLoginDestination(meResult.data, savedInst)
                }
                is UiResult.Error -> {
                    if (meResult.isSessionExpired) {
                        tokenManager.clearAuth()
                        _sessionState.update {
                            it.copy(
                                isInitializing = false,
                                user = null,
                                selectedInstitution = savedInst,
                                startDestination = AppStartDestination.INSTITUTION_SELECTION
                            )
                        }
                    } else if (savedUser != null) {
                        // Offline fallback to cached user so user sees offline banners inside app
                        resolvePostLoginDestination(savedUser, savedInst)
                    } else {
                        _sessionState.update {
                            it.copy(
                                isInitializing = false,
                                selectedInstitution = savedInst,
                                startDestination = AppStartDestination.INSTITUTION_SELECTION
                            )
                        }
                    }
                }
                UiResult.Loading -> Unit
            }
        }
    }

    fun selectInstitution(institution: InstitutionDto) {
        viewModelScope.launch {
            tokenManager.saveInstitution(institution)
            _sessionState.update { it.copy(selectedInstitution = institution) }
        }
    }

    fun clearInstitution() {
        viewModelScope.launch {
            tokenManager.saveInstitution(null)
            _sessionState.update { it.copy(selectedInstitution = null) }
        }
    }

    suspend fun login(
        email: String,
        password: String,
        isSuperAdmin: Boolean
    ): UiResult<UserDto> {
        val institution = _sessionState.value.selectedInstitution
        val req = LoginRequest(
            email = email.trim(),
            password = password,
            collegeId = if (isSuperAdmin) null else institution?.id,
            isSuperAdmin = if (isSuperAdmin) true else null
        )
        return when (val result = safeApiCall { api.login(req) }) {
            is UiResult.Success -> {
                val resp = result.data
                val user = resp.user ?: when (val me = safeApiCall { api.getMe() }) {
                    is UiResult.Success -> me.data
                    else -> UserDto(email = email, role = if (isSuperAdmin) "SUPER_ADMIN" else "FACULTY")
                }
                tokenManager.saveSession(resp.access, resp.refresh, user)
                resolvePostLoginDestination(user, institution)
                UiResult.Success(user)
            }
            is UiResult.Error -> result
            UiResult.Loading -> UiResult.Loading
        }
    }

    fun quickSampleLogin(role: UserRole) {
        viewModelScope.launch {
            testPrefs.edit().putBoolean("explicitly_logged_out", false).apply()
            val inst = if (role == UserRole.SUPER_ADMIN) {
                null
            } else {
                _sessionState.value.selectedInstitution ?: SampleCatalog.defaultInstitutions.first()
            }
            if (inst != null) {
                tokenManager.saveInstitution(inst)
            }
            val user = resilientApi.activateSampleSession(role, inst)
            tokenManager.saveSession("sample-access-${role.apiValue}", "sample-refresh-${role.apiValue}", user)
            resolvePostLoginDestination(user, inst)
        }
    }

    private suspend fun resolvePostLoginDestination(user: UserDto, institution: InstitutionDto?) {
        refreshUnreadCount()
        if (user.roleEnum == UserRole.COLLEGE_MANAGEMENT) {
            val subResult = safeApiCall { api.getCurrentSubscription(user.collegeId) }
            val sub = (subResult as? UiResult.Success)?.data
            val isSubActive = sub?.status.equals("ACTIVE", ignoreCase = true) ||
                sub?.status.equals("TRIAL", ignoreCase = true)

            if (!isSubActive && subResult is UiResult.Success) {
                _sessionState.update {
                    it.copy(
                        isInitializing = false,
                        user = user,
                        selectedInstitution = institution,
                        managementSubscription = sub,
                        startDestination = AppStartDestination.MANAGEMENT_SUBSCRIPTION_GATE
                    )
                }
                return
            }

            // Stage 2: Check if exactly one IQAC Coordinator has already been created
            val cachedIqacCreated = tokenManager.iqacCreatedFlow.first()
            val iqacUsersResult = safeApiCall { api.getUsers(role = "IQAC") }
            val iqacExists = cachedIqacCreated ||
                ((iqacUsersResult as? UiResult.Success)?.data?.results?.isNotEmpty() == true)

            if (iqacExists && !cachedIqacCreated) {
                tokenManager.markIqacCreated(true)
            }

            val dest = if (!iqacExists && iqacUsersResult is UiResult.Success) {
                AppStartDestination.MANAGEMENT_IQAC_SETUP_GATE
            } else {
                AppStartDestination.ROLE_HOME
            }

            _sessionState.update {
                it.copy(
                    isInitializing = false,
                    user = user,
                    selectedInstitution = institution,
                    managementSubscription = sub,
                    iqacExistsForCollege = iqacExists,
                    startDestination = dest
                )
            }
        } else {
            _sessionState.update {
                it.copy(
                    isInitializing = false,
                    user = user,
                    selectedInstitution = institution,
                    startDestination = AppStartDestination.ROLE_HOME
                )
            }
        }
    }

    fun onManagementSubscriptionActivated(sub: SubscriptionDto?) {
        viewModelScope.launch {
            val iqacUsersResult = safeApiCall { api.getUsers(role = "IQAC") }
            val iqacExists = tokenManager.iqacCreatedFlow.first() ||
                ((iqacUsersResult as? UiResult.Success)?.data?.results?.isNotEmpty() == true)
            _sessionState.update {
                it.copy(
                    managementSubscription = sub,
                    iqacExistsForCollege = iqacExists,
                    startDestination = if (iqacExists) AppStartDestination.ROLE_HOME else AppStartDestination.MANAGEMENT_IQAC_SETUP_GATE
                )
            }
        }
    }

    fun onManagementIqacCreated() {
        viewModelScope.launch {
            tokenManager.markIqacCreated(true)
            _sessionState.update {
                it.copy(
                    iqacExistsForCollege = true,
                    startDestination = AppStartDestination.ROLE_HOME
                )
            }
        }
    }

    fun refreshUnreadCount() {
        viewModelScope.launch {
            val res = safeApiCall { api.getUnreadCount() }
            if (res is UiResult.Success) {
                _sessionState.update { it.copy(unreadNotifications = res.data.unreadCount) }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            testPrefs.edit().putBoolean("explicitly_logged_out", true).apply()
            tokenManager.clearAuth()
            _sessionState.update {
                it.copy(
                    user = null,
                    unreadNotifications = 0,
                    sessionExpired = false,
                    startDestination = if (it.selectedInstitution != null) {
                        AppStartDestination.LOGIN
                    } else {
                        AppStartDestination.INSTITUTION_SELECTION
                    }
                )
            }
        }
    }

    fun dismissSessionExpired() {
        logout()
    }

    fun checkForAppUpdate(manual: Boolean = false) {
        if (!manual && startupUpdateChecked && startupUpdateSucceeded) return
        if (!_sessionState.value.isOnline) {
            if (manual) {
                _updateState.value = AppUpdateUiState.Error(
                    "No internet connection. Connect to Wi-Fi or mobile data and tap Retry."
                )
            }
            return
        }
        startupUpdateChecked = true
        viewModelScope.launch {
            if (manual) _updateState.value = AppUpdateUiState.Checking
            runCatching { AppUpdateChecker.fetchLatestManifest() }
                .onSuccess { manifest ->
                    startupUpdateSucceeded = true
                    if (AppUpdateChecker.isRemoteNewer(manifest)) {
                        val dismissed = AppUpdateChecker.wasVersionDismissed(getApplication(), manifest.versionCode)
                        val shouldShow = manual || manifest.mandatory || !dismissed
                        if (shouldShow) {
                            AppUpdateChecker.showUpdateNotification(getApplication(), manifest)
                        }
                        _updateState.value = AppUpdateUiState.Available(manifest, showDialog = shouldShow)
                    } else if (manual) {
                        _updateState.value = AppUpdateUiState.UpToDate(
                            currentVersionName = BuildConfig.VERSION_NAME,
                            currentVersionCode = BuildConfig.VERSION_CODE
                        )
                    }
                }
                .onFailure { err ->
                    if (manual) {
                        _updateState.value = AppUpdateUiState.Error(
                            err.message ?: "Unable to reach GitHub Releases for update check."
                        )
                    }
                }
        }
    }

    fun startAppUpdate(context: Context, manifest: AppVersionManifest) {
        val currentReady = (_updateState.value as? AppUpdateUiState.ReadyToInstall)
            ?.takeIf { it.manifest.versionCode == manifest.versionCode && it.apkFile.exists() }
        if (!AppUpdateChecker.canInstallPackages(context)) {
            _updateState.value = AppUpdateUiState.NeedsInstallPermission(manifest, currentReady?.apkFile)
            AppUpdateChecker.openInstallPermissionSettings(context)
            return
        }
        if (currentReady != null) {
            runCatching { AppUpdateChecker.launchApkInstaller(context, currentReady.apkFile) }
                .onFailure { err ->
                    _updateState.value = AppUpdateUiState.Error(
                        err.message ?: "Unable to launch package installer.",
                        manifest = manifest
                    )
                }
            return
        }
        viewModelScope.launch {
            _updateState.value = AppUpdateUiState.Downloading(manifest, 0, "0.0 MB", "?")
            runCatching {
                val file = AppUpdateChecker.downloadAndVerifyApk(
                    context = context,
                    manifest = manifest,
                    onProgress = { pct, dlMb, totalMb ->
                        _updateState.value = AppUpdateUiState.Downloading(manifest, pct, dlMb, totalMb)
                    },
                    onVerifying = {
                        _updateState.value = AppUpdateUiState.Verifying(manifest)
                    }
                )
                _updateState.value = AppUpdateUiState.ReadyToInstall(manifest, file)
                AppUpdateChecker.launchApkInstaller(context, file)
            }.onFailure { err ->
                _updateState.value = AppUpdateUiState.Error(
                    err.message ?: "Failed to download or verify APK update.",
                    manifest = manifest
                )
            }
        }
    }

    fun dismissAppUpdateDialog(manifest: AppVersionManifest? = null) {
        if (manifest != null && !manifest.mandatory) {
            AppUpdateChecker.markVersionDismissed(getApplication(), manifest.versionCode)
            _updateState.value = AppUpdateUiState.Available(manifest, showDialog = false)
        } else {
            _updateState.value = AppUpdateUiState.Idle
        }
    }
}
