package com.professor360.app.features.common

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.professor360.app.BuildConfig
import com.professor360.app.core.designsystem.*
import com.professor360.app.core.model.*
import com.professor360.app.core.network.Professor360Api
import com.professor360.app.core.network.UiResult
import com.professor360.app.core.network.safeApiCall
import com.professor360.app.core.viewmodel.AppStateViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody

@Composable
fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyPrimary),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(SurfaceWhite),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.School,
                    contentDescription = "Professor360 Logo",
                    tint = NavyPrimary,
                    modifier = Modifier.size(46.dp)
                )
            }
            Text(
                text = "Professor360",
                style = MaterialTheme.typography.headlineLarge,
                color = SurfaceWhite
            )
            Text(
                text = "IQAC & Academic Accreditation SaaS",
                style = MaterialTheme.typography.bodyMedium,
                color = SurfaceWhite.copy(alpha = 0.8f)
            )
            Spacer(Modifier.height(16.dp))
            CircularProgressIndicator(
                color = SurfaceWhite,
                strokeWidth = 3.dp,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
fun InstitutionSelectionScreen(
    api: Professor360Api,
    onInstitutionSelected: (InstitutionDto) -> Unit,
    onSuperAdminLoginClick: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var institutionsState by remember { mutableStateOf<UiResult<List<InstitutionDto>>>(UiResult.Loading) }
    val scope = rememberCoroutineScope()

    fun fetchInstitutions(q: String) {
        scope.launch {
            institutionsState = UiResult.Loading
            institutionsState = when (val res = safeApiCall { api.getPublicInstitutions(q.ifBlank { null }) }) {
                is UiResult.Success -> UiResult.Success(res.data.results)
                is UiResult.Error -> res
                UiResult.Loading -> UiResult.Loading
            }
        }
    }

    LaunchedEffect(searchQuery) {
        delay(250)
        fetchInstitutions(searchQuery)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            P360TopBar(
                title = "Professor360",
                subtitle = "Select Your Institution",
                actions = {
                    TextButton(onClick = onSuperAdminLoginClick) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Super Admin")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = P360Spacing.lg)
        ) {
            Spacer(Modifier.height(P360Spacing.md))
            Text(
                "Find your college or university",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                "Institutional users must select their registered institution before signing in.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
            )
            P360TextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = "Search Institution",
                placeholder = "Name, code, city or state...",
                leadingIcon = Icons.Rounded.Search,
                trailingIcon = if (searchQuery.isNotBlank()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                } else null
            )
            Spacer(Modifier.height(P360Spacing.md))

            when (val state = institutionsState) {
                is UiResult.Loading -> LoadingStateView("Searching registered institutions...")
                is UiResult.Error -> ErrorStateView(
                    message = state.message,
                    isOffline = state.isOffline,
                    onRetry = { fetchInstitutions(searchQuery) }
                )
                is UiResult.Success -> {
                    if (state.data.isEmpty()) {
                        EmptyStateView(
                            title = "No institutions found",
                            description = "Check your spelling or contact your institutional IQAC Coordinator.",
                            icon = Icons.Rounded.DomainDisabled
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            items(state.data, key = { it.id }) { inst ->
                                P360Card(onClick = { onInstitutionSelected(inst) }) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(inst.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            val location = listOfNotNull(inst.city, inst.state).filter { it.isNotBlank() }.joinToString(", ")
                                            Text(
                                                text = "Code: ${inst.code}" + if (location.isNotBlank()) " • $location" else "",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            if (!inst.accreditationType.isNullOrBlank()) {
                                                Text(
                                                    text = "Accreditation: ${inst.accreditationType}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TealSecondary
                                                )
                                            }
                                        }
                                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LoginScreen(
    institution: InstitutionDto?,
    appViewModel: AppStateViewModel,
    onChangeInstitution: () -> Unit,
    onForgotPassword: () -> Unit,
    onAccountActivation: () -> Unit,
    onSuperAdminLogin: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            P360TopBar(
                title = "Institutional Sign In",
                onBack = onChangeInstitution
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(P360Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (institution != null) {
                P360Card(containerColor = MaterialTheme.colorScheme.primaryContainer, borderColor = IndigoAccent.copy(alpha = 0.25f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("SELECTED INSTITUTION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(institution.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("Code: ${institution.code}", style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = onChangeInstitution) {
                            Text("Change")
                        }
                    }
                }
            }

            P360Card {
                Text("Welcome Back", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Sign in with your institutional email and password. Your role dashboard opens automatically.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                )

                if (!errorMsg.isNullOrBlank()) {
                    Surface(
                        color = ErrorRoseSoft,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = ErrorRose)
                            Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = ErrorRose)
                        }
                    }
                }

                P360TextField(
                    value = email,
                    onValueChange = { email = it; errorMsg = null },
                    label = "Official Email",
                    placeholder = "name@institution.edu",
                    leadingIcon = Icons.Rounded.Email
                )
                Spacer(Modifier.height(12.dp))
                P360TextField(
                    value = password,
                    onValueChange = { password = it; errorMsg = null },
                    label = "Password",
                    leadingIcon = Icons.Rounded.Lock,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Toggle password"
                            )
                        }
                    }
                )
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = onAccountActivation) {
                        Text("Activate Account")
                    }
                    TextButton(onClick = onForgotPassword) {
                        Text("Forgot Password?")
                    }
                }
                Spacer(Modifier.height(8.dp))
                P360PrimaryButton(
                    text = "Sign In",
                    isLoading = isLoading,
                    icon = Icons.AutoMirrored.Rounded.Login,
                    onClick = {
                        if (email.isBlank() || password.isBlank()) {
                            errorMsg = "Please enter both email and password."
                            return@P360PrimaryButton
                        }
                        scope.launch {
                            isLoading = true
                            errorMsg = null
                            when (val res = appViewModel.login(email, password, isSuperAdmin = false)) {
                                is UiResult.Error -> errorMsg = res.message
                                else -> Unit
                            }
                            isLoading = false
                        }
                    }
                )
            }

            TextButton(
                onClick = onSuperAdminLogin,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Platform Super Admin Sign-In")
            }

            P360Card(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f), borderColor = IndigoAccent.copy(alpha = 0.25f)) {
                Text("Preview / Sample Mode (1-Tap Role Login)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(
                    "Test any role instantly with IFET College of Engineering & Tamil Nadu sample data.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
                )
                val demoRoles = listOf(
                    UserRole.FACULTY to "Faculty",
                    UserRole.DEPARTMENT_INCHARGE to "Dept. In-charge",
                    UserRole.HOD to "HOD",
                    UserRole.IQAC to "IQAC Coord.",
                    UserRole.COLLEGE_MANAGEMENT to "Management",
                    UserRole.SUPER_ADMIN to "Super Admin"
                )
                demoRoles.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { (role, label) ->
                            P360OutlinedButton(
                                text = label,
                                onClick = { appViewModel.quickSampleLogin(role) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SuperAdminLoginScreen(
    appViewModel: AppStateViewModel,
    onBackToInstitutions: () -> Unit,
    onForgotPassword: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            P360TopBar(title = "Super Admin Portal", onBack = onBackToInstitutions)
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(P360Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            P360Card {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                    Column {
                        Text("Platform Administration", style = MaterialTheme.typography.titleLarge)
                        Text("Direct login without institution selection", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(16.dp))
                if (!errorMsg.isNullOrBlank()) {
                    Surface(color = ErrorRoseSoft, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                        Text(errorMsg!!, color = ErrorRose, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                    }
                }
                P360TextField(
                    value = email,
                    onValueChange = { email = it; errorMsg = null },
                    label = "Super Admin Email",
                    leadingIcon = Icons.Rounded.Email
                )
                Spacer(Modifier.height(12.dp))
                P360TextField(
                    value = password,
                    onValueChange = { password = it; errorMsg = null },
                    label = "Password",
                    leadingIcon = Icons.Rounded.Lock,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = null)
                        }
                    }
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onForgotPassword) { Text("Forgot Password?") }
                }
                Spacer(Modifier.height(8.dp))
                P360PrimaryButton(
                    text = "Sign In as Super Admin",
                    isLoading = isLoading,
                    onClick = {
                        if (email.isBlank() || password.isBlank()) {
                            errorMsg = "Email and password are required."
                            return@P360PrimaryButton
                        }
                        scope.launch {
                            isLoading = true
                            errorMsg = null
                            when (val res = appViewModel.login(email, password, isSuperAdmin = true)) {
                                is UiResult.Error -> errorMsg = res.message
                                else -> Unit
                            }
                            isLoading = false
                        }
                    }
                )
                Spacer(Modifier.height(10.dp))
                P360OutlinedButton(
                    text = "Quick Sample Login: Super Admin",
                    icon = Icons.Rounded.AdminPanelSettings,
                    onClick = { appViewModel.quickSampleLogin(UserRole.SUPER_ADMIN) }
                )
            }
        }
    }
}

@Composable
fun ForgotPasswordScreen(
    api: Professor360Api,
    onBack: () -> Unit,
    onGoToReset: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { P360TopBar(title = "Forgot Password", onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(P360Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            P360Card {
                Text("Reset Your Password", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Enter your registered email address and we will send a password reset link or token.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                )
                P360TextField(
                    value = email,
                    onValueChange = { email = it },
                    label = "Registered Email",
                    leadingIcon = Icons.Rounded.Email
                )
                Spacer(Modifier.height(14.dp))
                if (!statusMessage.isNullOrBlank()) {
                    Text(
                        statusMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) ErrorRose else SuccessGreen,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }
                P360PrimaryButton(
                    text = "Send Reset Link",
                    isLoading = isLoading,
                    onClick = {
                        if (email.isBlank()) {
                            isError = true
                            statusMessage = "Please enter your email address."
                            return@P360PrimaryButton
                        }
                        scope.launch {
                            isLoading = true
                            when (val res = safeApiCall { api.forgotPassword(ForgotPasswordRequest(email.trim())) }) {
                                is UiResult.Success -> {
                                    isError = false
                                    statusMessage = res.data.message ?: "If an account exists, a reset link has been sent."
                                }
                                is UiResult.Error -> {
                                    isError = true
                                    statusMessage = res.message
                                }
                                UiResult.Loading -> Unit
                            }
                            isLoading = false
                        }
                    }
                )
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onGoToReset, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Already have a reset token? Enter it here")
                }
            }
        }
    }
}

@Composable
fun ResetPasswordScreen(
    api: Professor360Api,
    title: String = "Reset Password",
    subtitle: String = "Enter the verification token sent to your email and choose a new password.",
    onBack: () -> Unit,
    onCompleted: () -> Unit
) {
    var token by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var showSuccess by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    if (showSuccess) {
        SuccessConfirmationDialog(
            title = "Password Updated",
            message = "Your password has been updated. You can now sign in.",
            onDismiss = {
                showSuccess = false
                onCompleted()
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { P360TopBar(title = title, onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(P360Spacing.lg)
        ) {
            P360Card {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp, bottom = 16.dp))
                P360TextField(value = token, onValueChange = { token = it }, label = "Reset / Activation Token", leadingIcon = Icons.Rounded.Key)
                Spacer(Modifier.height(12.dp))
                P360TextField(value = newPassword, onValueChange = { newPassword = it }, label = "New Password", visualTransformation = PasswordVisualTransformation(), leadingIcon = Icons.Rounded.Lock)
                PasswordRulesChecklist(newPassword)
                Spacer(Modifier.height(12.dp))
                P360TextField(value = confirmPassword, onValueChange = { confirmPassword = it }, label = "Confirm Password", visualTransformation = PasswordVisualTransformation(), leadingIcon = Icons.Rounded.Lock)
                if (!message.isNullOrBlank()) {
                    Text(message!!, color = ErrorRose, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
                }
                Spacer(Modifier.height(16.dp))
                P360PrimaryButton(
                    text = "Confirm Password",
                    isLoading = isLoading,
                    onClick = {
                        val pwErr = validateStrongPassword(newPassword)
                        if (token.isBlank()) {
                            message = "Enter a valid reset/activation token."
                            return@P360PrimaryButton
                        }
                        if (pwErr != null) {
                            message = pwErr
                            return@P360PrimaryButton
                        }
                        if (newPassword != confirmPassword) {
                            message = "New password and confirm password do not match."
                            return@P360PrimaryButton
                        }
                        scope.launch {
                            isLoading = true
                            message = null
                            when (val res = safeApiCall {
                                api.resetPassword(ResetPasswordRequest(token.trim(), newPassword, confirmPassword))
                            }) {
                                is UiResult.Success -> showSuccess = true
                                is UiResult.Error -> message = res.message
                                UiResult.Loading -> Unit
                            }
                            isLoading = false
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun ProfileScreen(
    user: UserDto,
    institution: InstitutionDto?,
    api: Professor360Api,
    onBack: (() -> Unit)? = null,
    onChangePassword: () -> Unit,
    onSettings: () -> Unit,
    onHelpSupport: () -> Unit,
    onLogoutClick: () -> Unit,
    onUserUpdated: (UserDto) -> Unit,
    onSwitchPreviewRole: ((UserRole) -> Unit)? = null
) {
    var qualification by remember(user) { mutableStateOf(user.qualification ?: "") }
    var phone by remember(user) { mutableStateOf(user.phone ?: "") }
    var bio by remember(user) { mutableStateOf(user.bio ?: "") }
    var experienceYears by remember(user) { mutableStateOf(user.experienceYears?.toString() ?: "") }
    var isSaving by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("p360_prefs", Context.MODE_PRIVATE) }
    var pickedAvatarUri by remember(user.id) {
        mutableStateOf<Uri?>(prefs.getString("avatar_uri_${user.id}", null)?.let { Uri.parse(it) })
    }
    var pendingAvatarFile by remember { mutableStateOf<java.io.File?>(null) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            pickedAvatarUri = uri
            prefs.edit().putString("avatar_uri_${user.id}", uri.toString()).apply()
            runCatching {
                val tmp = java.io.File(context.cacheDir, "avatar_${user.id}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    tmp.outputStream().use { output -> input.copyTo(output) }
                }
                pendingAvatarFile = tmp
            }
            feedback = "Profile picture selected."
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { P360TopBar(title = "My Profile", onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(P360Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            P360Card {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .clickable { photoPicker.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        val avatarModel: Any? = pickedAvatarUri ?: user.profilePicture
                        if (avatarModel != null) {
                            AsyncImage(
                                model = avatarModel,
                                contentDescription = "Profile Picture",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = user.resolvedName.take(1).uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.55f))
                                .padding(vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.PhotoCamera, contentDescription = "Change Photo", tint = SurfaceWhite, modifier = Modifier.size(12.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(user.resolvedName, style = MaterialTheme.typography.titleLarge)
                        Text(user.email, style = MaterialTheme.typography.bodySmall)
                        RoleBadge(user.roleEnum)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    P360OutlinedButton(
                        text = if (pickedAvatarUri != null || !user.profilePicture.isNullOrBlank()) "Change Photo" else "Upload Photo",
                        icon = Icons.Rounded.PhotoCamera,
                        onClick = { photoPicker.launch("image/*") },
                        modifier = Modifier.weight(1f)
                    )
                    if (pickedAvatarUri != null) {
                        P360OutlinedButton(
                            text = "Remove",
                            tint = ErrorRose,
                            onClick = {
                                pickedAvatarUri = null
                                pendingAvatarFile = null
                                prefs.edit().remove("avatar_uri_${user.id}").apply()
                            },
                            modifier = Modifier.widthIn(min = 96.dp)
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp), color = MaterialTheme.colorScheme.outline)
                ProfileMetaRow("Employee ID", user.employeeId ?: "—")
                ProfileMetaRow("Designation", user.designation ?: "—")
                ProfileMetaRow("Department", user.departmentName ?: "Institutional")
                ProfileMetaRow("Institution", user.collegeName ?: institution?.name ?: "Platform")
            }

            if (user.roleEnum == UserRole.FACULTY) {
                P360Card {
                    Text("Academic Profile Details", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    P360TextField(value = qualification, onValueChange = { qualification = it }, label = "Qualification (e.g. Ph.D., M.Tech)")
                    Spacer(Modifier.height(10.dp))
                    P360TextField(value = phone, onValueChange = { phone = it }, label = "Mobile Number")
                    Spacer(Modifier.height(10.dp))
                    P360TextField(value = experienceYears, onValueChange = { experienceYears = it }, label = "Experience (Years)")
                    Spacer(Modifier.height(10.dp))
                    P360TextField(value = bio, onValueChange = { bio = it }, label = "Academic Bio", singleLine = false)
                    if (!feedback.isNullOrBlank()) {
                        Text(feedback!!, style = MaterialTheme.typography.bodySmall, color = TealSecondary, modifier = Modifier.padding(top = 8.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    P360PrimaryButton(
                        text = "Save Profile",
                        isLoading = isSaving,
                        onClick = {
                            scope.launch {
                                isSaving = true
                                val textPlain = "text/plain".toMediaType()
                                val picPart = pendingAvatarFile?.takeIf { it.exists() }?.let { file ->
                                    MultipartBody.Part.createFormData(
                                        "profile_picture",
                                        file.name,
                                        file.asRequestBody("image/jpeg".toMediaType())
                                    )
                                }
                                val res = safeApiCall {
                                    api.updateFacultyProfile(
                                        qualification = qualification.toRequestBody(textPlain),
                                        phone = phone.toRequestBody(textPlain),
                                        bio = bio.toRequestBody(textPlain),
                                        experienceYears = experienceYears.takeIf { it.isNotBlank() }?.toRequestBody(textPlain),
                                        profilePicture = picPart
                                    )
                                }
                                when (res) {
                                    is UiResult.Success -> {
                                        onUserUpdated(res.data)
                                        feedback = "Profile updated successfully."
                                    }
                                    is UiResult.Error -> feedback = res.message
                                    UiResult.Loading -> Unit
                                }
                                isSaving = false
                            }
                        }
                    )
                }
            }

            if (onSwitchPreviewRole != null) {
                P360Card(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f), borderColor = IndigoAccent.copy(alpha = 0.25f)) {
                    Text("Switch Preview Role (Sample Mode)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text(
                        "Switch instantly between roles using IFET College of Engineering & Tamil Nadu sample data.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
                    )
                    val roles = listOf(
                        UserRole.FACULTY to "Faculty",
                        UserRole.DEPARTMENT_INCHARGE to "Dept. In-charge",
                        UserRole.HOD to "HOD",
                        UserRole.IQAC to "IQAC Coord.",
                        UserRole.COLLEGE_MANAGEMENT to "Management",
                        UserRole.SUPER_ADMIN to "Super Admin"
                    )
                    roles.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { (targetRole, label) ->
                                val active = user.roleEnum == targetRole
                                if (active) {
                                    P360PrimaryButton(
                                        text = label,
                                        onClick = { onSwitchPreviewRole(targetRole) },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    P360OutlinedButton(
                                        text = label,
                                        onClick = { onSwitchPreviewRole(targetRole) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            P360Card {
                Text("Account & Preferences", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                ProfileActionItem("Change Password", Icons.Rounded.Password, onChangePassword)
                ProfileActionItem("Settings", Icons.Rounded.Settings, onSettings)
                ProfileActionItem("Help & Technical Support", Icons.Rounded.SupportAgent, onHelpSupport)
                ProfileActionItem("Log Out", Icons.AutoMirrored.Rounded.Logout, onLogoutClick, isDestructive = true)
            }
        }
    }
}

@Composable
private fun ProfileMetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun ProfileActionItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    isDestructive: Boolean = false
) {
    val tint = if (isDestructive) ErrorRose else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = tint, modifier = Modifier.weight(1f))
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

internal fun validateStrongPassword(password: String): String? {
    val missing = mutableListOf<String>()
    if (password.length < 8) missing.add("minimum 8 characters")
    if (!password.any { it.isUpperCase() }) missing.add("1 uppercase letter (A-Z)")
    if (!password.any { it.isLowerCase() }) missing.add("1 lowercase letter (a-z)")
    if (!password.any { it.isDigit() }) missing.add("1 number (0-9)")
    if (!password.any { !it.isLetterOrDigit() }) missing.add("1 special symbol (!@#\$%...)")
    return if (missing.isEmpty()) null else "Password requires: ${missing.joinToString(", ")}."
}

@Composable
internal fun PasswordRulesChecklist(password: String) {
    val rules = listOf(
        "Min 8 characters" to (password.length >= 8),
        "Uppercase (A-Z)" to password.any { it.isUpperCase() },
        "Lowercase (a-z)" to password.any { it.isLowerCase() },
        "Number (0-9)" to password.any { it.isDigit() },
        "Special symbol (!@#\$)" to password.any { !it.isLetterOrDigit() }
    )
    Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        rules.forEach { (label, met) ->
            Text(
                text = "${if (met) "✓" else "○"} $label",
                style = MaterialTheme.typography.labelSmall,
                color = if (met) TealSecondary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ChangePasswordScreen(api: Professor360Api, onBack: () -> Unit) {
    var oldPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var successDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    if (successDialog) {
        SuccessConfirmationDialog("Password Changed", "Your password has been changed successfully.") {
            successDialog = false
            onBack()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { P360TopBar(title = "Change Password", onBack = onBack) }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(P360Spacing.lg)) {
            P360Card {
                P360TextField(value = oldPass, onValueChange = { oldPass = it }, label = "Current Password", visualTransformation = PasswordVisualTransformation())
                Spacer(Modifier.height(12.dp))
                P360TextField(value = newPass, onValueChange = { newPass = it }, label = "New Password", visualTransformation = PasswordVisualTransformation())
                PasswordRulesChecklist(newPass)
                Spacer(Modifier.height(12.dp))
                P360TextField(value = confirmPass, onValueChange = { confirmPass = it }, label = "Confirm New Password", visualTransformation = PasswordVisualTransformation())
                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg!!, color = ErrorRose, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
                }
                Spacer(Modifier.height(16.dp))
                P360PrimaryButton(
                    text = "Update Password",
                    isLoading = isLoading,
                    onClick = {
                        if (oldPass.isBlank()) {
                            errorMsg = "Please enter your current password."
                            return@P360PrimaryButton
                        }
                        val pwErr = validateStrongPassword(newPass)
                        if (pwErr != null) {
                            errorMsg = pwErr
                            return@P360PrimaryButton
                        }
                        if (newPass != confirmPass) {
                            errorMsg = "New password and confirm password do not match."
                            return@P360PrimaryButton
                        }
                        scope.launch {
                            isLoading = true
                            errorMsg = null
                            when (val res = safeApiCall {
                                api.changePassword(ChangePasswordRequest(oldPass, newPass, confirmPass))
                            }) {
                                is UiResult.Success -> successDialog = true
                                is UiResult.Error -> errorMsg = res.message
                                UiResult.Loading -> Unit
                            }
                            isLoading = false
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    api: Professor360Api,
    onBack: (() -> Unit)? = null,
    onUnreadChanged: () -> Unit,
    onOpenRelatedActivity: (String) -> Unit
) {
    var state by remember { mutableStateOf<UiResult<List<NotificationDto>>>(UiResult.Loading) }
    var unreadOnly by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun load() {
        scope.launch {
            state = UiResult.Loading
            state = when (val res = safeApiCall { api.getNotifications(50) }) {
                is UiResult.Success -> UiResult.Success(res.data.results)
                is UiResult.Error -> res
                UiResult.Loading -> UiResult.Loading
            }
            onUnreadChanged()
        }
    }

    LaunchedEffect(Unit) { load() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            P360TopBar(
                title = "Notifications",
                onBack = onBack,
                actions = {
                    TextButton(onClick = {
                        scope.launch {
                            safeApiCall { api.markAllNotificationsRead() }
                            load()
                        }
                    }) { Text("Mark All Read") }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = P360Spacing.lg)) {
            Row(modifier = Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !unreadOnly, onClick = { unreadOnly = false }, label = { Text("All") })
                FilterChip(selected = unreadOnly, onClick = { unreadOnly = true }, label = { Text("Unread") })
            }
            when (val s = state) {
                is UiResult.Loading -> LoadingStateView("Loading notifications...")
                is UiResult.Error -> ErrorStateView(s.message, s.isOffline, onRetry = { load() })
                is UiResult.Success -> {
                    val items = if (unreadOnly) s.data.filter { !it.isRead } else s.data
                    if (items.isEmpty()) {
                        EmptyStateView("No notifications", "You are all caught up.", Icons.Rounded.NotificationsNone)
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                            items(items, key = { it.id }) { n ->
                                P360Card(
                                    containerColor = if (n.isRead) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    onClick = {
                                        scope.launch {
                                            if (!n.isRead) {
                                                safeApiCall { api.markNotificationRead(n.id) }
                                                onUnreadChanged()
                                            }
                                            if (!n.relatedId.isNullOrBlank()) {
                                                onOpenRelatedActivity(n.relatedId)
                                            }
                                        }
                                    }
                                ) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text(n.title.ifBlank { "Notification" }, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        if (!n.isRead) {
                                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(IndigoAccent))
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(n.message, style = MaterialTheme.typography.bodyMedium)
                                    if (!n.createdAt.isNullOrBlank()) {
                                        Text(n.createdAt.take(10), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HelpSupportScreen(api: Professor360Api, onBack: () -> Unit) {
    var ticketsState by remember { mutableStateOf<UiResult<List<SupportTicketDto>>>(UiResult.Loading) }
    var subject by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("TECHNICAL") }
    var submitting by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun load() {
        scope.launch {
            ticketsState = UiResult.Loading
            ticketsState = when (val res = safeApiCall { api.getTickets() }) {
                is UiResult.Success -> UiResult.Success(res.data.results)
                is UiResult.Error -> res
                UiResult.Loading -> UiResult.Loading
            }
        }
    }

    LaunchedEffect(Unit) { load() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { P360TopBar(title = "Help & Support", onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(P360Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            P360Card {
                Text("Submit a Support Request", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                P360DropdownField(
                    label = "Category",
                    selectedItem = category,
                    items = listOf("TECHNICAL", "BILLING", "VERIFICATION", "ACCOUNT"),
                    itemLabel = { it },
                    onItemSelected = { category = it }
                )
                Spacer(Modifier.height(10.dp))
                P360TextField(value = subject, onValueChange = { subject = it }, label = "Subject")
                Spacer(Modifier.height(10.dp))
                P360TextField(value = description, onValueChange = { description = it }, label = "Describe your issue", singleLine = false)
                if (!feedback.isNullOrBlank()) {
                    Text(feedback!!, style = MaterialTheme.typography.bodySmall, color = TealSecondary, modifier = Modifier.padding(top = 8.dp))
                }
                Spacer(Modifier.height(12.dp))
                P360PrimaryButton(
                    text = "Submit Ticket",
                    isLoading = submitting,
                    onClick = {
                        if (subject.isBlank() || description.isBlank()) {
                            feedback = "Subject and description are required."
                            return@P360PrimaryButton
                        }
                        scope.launch {
                            submitting = true
                            val plain = "text/plain".toMediaType()
                            val res = safeApiCall {
                                api.createTicket(
                                    category.toRequestBody(plain),
                                    "MEDIUM".toRequestBody(plain),
                                    subject.toRequestBody(plain),
                                    description.toRequestBody(plain)
                                )
                            }
                            when (res) {
                                is UiResult.Success -> {
                                    subject = ""
                                    description = ""
                                    feedback = "Support ticket submitted."
                                    load()
                                }
                                is UiResult.Error -> feedback = res.message
                                UiResult.Loading -> Unit
                            }
                            submitting = false
                        }
                    }
                )
            }

            Text("Recent Support Tickets", style = MaterialTheme.typography.titleMedium)
            when (val s = ticketsState) {
                is UiResult.Loading -> LoadingStateView("Loading tickets...")
                is UiResult.Error -> ErrorStateView(s.message, s.isOffline, onRetry = { load() })
                is UiResult.Success -> {
                    if (s.data.isEmpty()) {
                        EmptyStateView("No support tickets", "Any tickets you submit will appear here.", Icons.Rounded.SupportAgent)
                    } else {
                        s.data.forEach { t ->
                            P360Card {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(t.subject, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    Text(t.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(t.description, style = MaterialTheme.typography.bodySmall, maxLines = 3)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    appViewModel: AppStateViewModel,
    user: UserDto,
    onBack: () -> Unit,
    onChangePassword: () -> Unit
) {
    val notifEnabled by appViewModel.tokenManager.notifAlertsFlow.collectAsState(initial = true)
    val scope = rememberCoroutineScope()
    var instName by remember { mutableStateOf(user.collegeName ?: "") }
    var instSaveMsg by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { P360TopBar(title = "Settings", onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(P360Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            P360Card {
                Text("Notification Preferences", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Activity & Approval Alerts", style = MaterialTheme.typography.bodyLarge)
                        Text("Receive verification and correction updates", style = MaterialTheme.typography.bodySmall)
                    }
                    MdbJellySwitch(
                        checked = notifEnabled,
                        onCheckedChange = { enabled ->
                            scope.launch { appViewModel.tokenManager.setNotifAlerts(enabled) }
                        }
                    )
                }
            }

            if (user.roleEnum == UserRole.COLLEGE_MANAGEMENT) {
                P360Card {
                    Text("Institution Settings", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    P360TextField(value = instName, onValueChange = { instName = it }, label = "Institution Display Name")
                    if (!instSaveMsg.isNullOrBlank()) {
                        Text(instSaveMsg!!, style = MaterialTheme.typography.bodySmall, color = TealSecondary, modifier = Modifier.padding(top = 6.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    P360PrimaryButton(
                        text = "Save Institution Settings",
                        onClick = {
                            scope.launch {
                                val res = safeApiCall {
                                    appViewModel.api.updateCollegeSettings(mapOf("name" to instName.trim()))
                                }
                                instSaveMsg = when (res) {
                                    is UiResult.Success -> "Institution settings updated."
                                    is UiResult.Error -> res.message
                                    UiResult.Loading -> null
                                }
                            }
                        }
                    )
                }
            }

            P360Card {
                Text("Security & Environment", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                ProfileActionItem("Change Password", Icons.Rounded.LockReset, onChangePassword)
                HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(vertical = 8.dp))
                val updState by appViewModel.updateState.collectAsState()
                val settingsContext = LocalContext.current
                val notifLauncher = rememberLauncherForActivityResult(
                    androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
                ) { _ ->
                    appViewModel.checkForAppUpdate(manual = true)
                }
                Text("App Updates (GitHub Releases OTA)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = when (val u = updState) {
                        is com.professor360.app.core.update.AppUpdateUiState.Checking -> "Checking GitHub Releases for updates..."
                        is com.professor360.app.core.update.AppUpdateUiState.UpToDate -> "Up to date (v${u.currentVersionName} · build ${u.currentVersionCode})"
                        is com.professor360.app.core.update.AppUpdateUiState.Available -> "Update v${u.manifest.versionName} (build ${u.manifest.versionCode}) available!"
                        is com.professor360.app.core.update.AppUpdateUiState.Downloading -> "Downloading v${u.manifest.versionName}: ${u.progressPercent}% (${u.downloadedMb} / ${u.totalMb})"
                        is com.professor360.app.core.update.AppUpdateUiState.Verifying -> "Verifying SHA-256 & package signature..."
                        is com.professor360.app.core.update.AppUpdateUiState.ReadyToInstall -> "Verified! Ready to install v${u.manifest.versionName}."
                        is com.professor360.app.core.update.AppUpdateUiState.NeedsInstallPermission -> "Enable Install Unknown Apps for Professor360 to finish updating."
                        is com.professor360.app.core.update.AppUpdateUiState.Error -> u.message
                        else -> "Installed: v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (updState is com.professor360.app.core.update.AppUpdateUiState.Error) ErrorRose else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                val avail = (updState as? com.professor360.app.core.update.AppUpdateUiState.Available)?.manifest
                    ?: (updState as? com.professor360.app.core.update.AppUpdateUiState.ReadyToInstall)?.manifest
                if (avail != null) {
                    P360PrimaryButton(
                        text = "Update Now (v${avail.versionName})",
                        icon = Icons.Rounded.DownloadForOffline,
                        onClick = { appViewModel.startAppUpdate(settingsContext, avail) }
                    )
                    Spacer(Modifier.height(6.dp))
                }
                P360OutlinedButton(
                    text = if (updState is com.professor360.app.core.update.AppUpdateUiState.Error) "Retry Update Check" else "Check for Updates",
                    icon = Icons.Rounded.SystemUpdate,
                    onClick = {
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
                            androidx.core.content.ContextCompat.checkSelfPermission(
                                settingsContext,
                                android.Manifest.permission.POST_NOTIFICATIONS
                            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                        ) {
                            notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            appViewModel.checkForAppUpdate(manual = true)
                        }
                    }
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "In-place updates preserve your account session and local settings. Android may ask once to Allow from this source.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(vertical = 8.dp))
                Text("Backend API: ${BuildConfig.BASE_API_URL}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("App Version: ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
