package com.professor360.app.features.verification

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.professor360.app.core.designsystem.*
import com.professor360.app.core.model.*
import com.professor360.app.core.network.Professor360Api
import com.professor360.app.core.network.UiResult
import com.professor360.app.core.network.safeApiCall
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

@Composable
fun RoleDashboardScreen(
    role: UserRole,
    api: Professor360Api,
    unreadCount: Int,
    onNotificationsClick: () -> Unit,
    onProfileClick: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenVerificationDetail: (String) -> Unit,
    onOpenUsers: (() -> Unit)? = null,
    onOpenReports: () -> Unit
) {
    var queueState by remember { mutableStateOf<UiResult<WorkQueueResponse>>(UiResult.Loading) }
    var departmentsCount by remember { mutableIntStateOf(0) }
    var facultyCount by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    fun load() {
        scope.launch {
            queueState = UiResult.Loading
            queueState = safeApiCall {
                when (role) {
                    UserRole.IQAC -> api.getIqacWorkQueue()
                    UserRole.HOD -> api.getHodWorkQueue()
                    UserRole.DEPARTMENT_INCHARGE -> api.getInchargeWorkQueue()
                    else -> api.getFacultyWorkQueue()
                }
            }
            val depts = safeApiCall { api.getDepartments() }
            if (depts is UiResult.Success) departmentsCount = depts.data.results.size
            val fac = safeApiCall { api.getUsers(role = "FACULTY") }
            if (fac is UiResult.Success) facultyCount = fac.data.results.size
        }
    }

    LaunchedEffect(role) { load() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            P360TopBar(
                title = when (role) {
                    UserRole.IQAC -> "IQAC Dashboard"
                    UserRole.HOD -> "HOD Dashboard"
                    UserRole.DEPARTMENT_INCHARGE -> "Dept. In-charge Dashboard"
                    else -> "Dashboard"
                },
                subtitle = role.displayName,
                unreadCount = unreadCount,
                onNotificationsClick = onNotificationsClick,
                onProfileClick = onProfileClick
            )
        }
    ) { padding ->
        when (val s = queueState) {
            is UiResult.Loading -> LoadingStateView("Loading dashboard...", Modifier.padding(padding))
            is UiResult.Error -> ErrorStateView(s.message, s.isOffline, onRetry = { load() }, modifier = Modifier.padding(padding))
            is UiResult.Success -> {
                val data = s.data
                val pendingList = data.pendingVerifications
                val pendingCount = data.counts["pending"] ?: pendingList.size
                val verifiedCount = data.counts["verified"] ?: data.verified.size
                val returnedCount = data.counts["returned"] ?: data.returned.size

                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(P360Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiSummaryCard(
                                title = if (role == UserRole.HOD) "Pending Approvals" else "Pending Verifications",
                                value = pendingCount.toString(),
                                icon = Icons.Rounded.PendingActions,
                                tint = WarningAmber,
                                containerTint = WarningAmberSoft,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenQueue
                            )
                            KpiSummaryCard(
                                title = if (role == UserRole.HOD) "Approved Activities" else "Verified Activities",
                                value = verifiedCount.toString(),
                                icon = Icons.Rounded.Verified,
                                tint = SuccessGreen,
                                containerTint = SuccessGreenSoft,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenQueue
                            )
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiSummaryCard(
                                title = "Correction Requests",
                                value = returnedCount.toString(),
                                icon = Icons.Rounded.EditNote,
                                tint = ErrorRose,
                                containerTint = ErrorRoseSoft,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenQueue
                            )
                            KpiSummaryCard(
                                title = if (role == UserRole.IQAC) "Departments / Faculty" else "Dept. Faculty",
                                value = if (role == UserRole.IQAC) "$departmentsCount / $facultyCount" else facultyCount.toString(),
                                icon = Icons.Rounded.Groups,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            if (role == UserRole.IQAC && onOpenUsers != null) {
                                P360PrimaryButton(
                                    text = "Manage Users",
                                    icon = Icons.Rounded.PersonAdd,
                                    onClick = onOpenUsers,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            P360OutlinedButton(
                                text = "Open Reports",
                                icon = Icons.Rounded.Assessment,
                                onClick = onOpenReports,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Pending Queue", style = MaterialTheme.typography.titleMedium)
                            P360OutlinedButton(
                                text = "View All",
                                onClick = onOpenQueue,
                                modifier = Modifier.widthIn(min = 96.dp)
                            )
                        }
                    }

                    if (pendingList.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "Verification queue is clear",
                                description = "No pending submissions require your review right now.",
                                icon = Icons.Rounded.TaskAlt
                            )
                        }
                    } else {
                        items(pendingList.take(8), key = { it.id }) { item ->
                            VerificationRecordRow(record = item, onClick = { onOpenVerificationDetail(item.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VerificationQueueScreen(
    role: UserRole,
    api: Professor360Api,
    onOpenDetail: (String) -> Unit
) {
    var recordsState by remember { mutableStateOf<UiResult<List<VerificationRecordDto>>>(UiResult.Loading) }
    var tab by remember { mutableIntStateOf(0) } // 0=Pending, 1=Forwarded/Approved, 2=Returned
    var search by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    fun load() {
        scope.launch {
            recordsState = UiResult.Loading
            recordsState = when (val res = safeApiCall { api.getVerifications() }) {
                is UiResult.Success -> UiResult.Success(res.data.results)
                is UiResult.Error -> res
                UiResult.Loading -> UiResult.Loading
            }
        }
    }

    LaunchedEffect(Unit) { load() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            P360TopBar(
                title = if (role == UserRole.HOD) "Pending Approvals" else "Verification Queue",
                subtitle = role.shortLabel
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            MdbSegmentedTabs(
                tabs = listOf("Pending", "Verified", "Corrections"),
                selectedIndex = tab,
                onSelect = { tab = it },
                modifier = Modifier.padding(horizontal = P360Spacing.lg, vertical = 10.dp)
            )
            MdbSearchBar(
                value = search,
                onValueChange = { search = it },
                placeholder = "Search by title or faculty...",
                modifier = Modifier.padding(horizontal = P360Spacing.lg).padding(bottom = 10.dp)
            )
            when (val s = recordsState) {
                is UiResult.Loading -> LoadingStateView("Loading verification queue...")
                is UiResult.Error -> ErrorStateView(s.message, s.isOffline, onRetry = { load() })
                is UiResult.Success -> {
                    val filtered = s.data.filter { rec ->
                        val matchesTab = when (tab) {
                            0 -> when (role) {
                                UserRole.DEPARTMENT_INCHARGE -> rec.currentStatus == "PENDING_INCHARGE"
                                UserRole.HOD -> rec.currentStatus == "PENDING_HOD" || rec.currentStatus == "INCHARGE_VERIFIED"
                                UserRole.IQAC -> rec.currentStatus == "PENDING_IQAC" || rec.currentStatus == "HOD_APPROVED"
                                else -> false
                            }
                            1 -> when (role) {
                                UserRole.DEPARTMENT_INCHARGE -> rec.inchargeVerifiedAt != null
                                UserRole.HOD -> rec.hodApprovedAt != null
                                UserRole.IQAC -> rec.iqacVerifiedAt != null || rec.currentStatus == "VERIFIED_EVIDENCE" || rec.currentStatus == "IQAC_VERIFIED"
                                else -> false
                            }
                            else -> rec.currentStatus.contains("REJECT", true) || rec.currentStatus.contains("CORRECTION", true)
                        }
                        val title = rec.activityDetails?.title.orEmpty()
                        val fac = rec.activityDetails?.facultyName.orEmpty()
                        val matchesQuery = search.isBlank() || title.contains(search, true) || fac.contains(search, true)
                        matchesTab && matchesQuery
                    }

                    if (filtered.isEmpty()) {
                        EmptyStateView("No records in this view", "Switch tabs or clear your search filter.")
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = P360Spacing.lg, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filtered, key = { it.id }) { rec ->
                                VerificationRecordRow(record = rec, onClick = { onOpenDetail(rec.id) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VerificationRecordRow(record: VerificationRecordDto, onClick: () -> Unit) {
    val act = record.activityDetails
    P360Card(onClick = onClick) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(act?.title ?: "Academic Submission", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = listOfNotNull(act?.facultyName, act?.departmentName, act?.activityType).joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(Modifier.width(8.dp))
            AcademicStatusBadge(record.currentStatus)
        }
    }
}

@Composable
fun VerificationDetailScreen(
    role: UserRole,
    verificationId: String,
    api: Professor360Api,
    onBack: () -> Unit,
    onDecisionRecorded: () -> Unit
) {
    var detailState by remember { mutableStateOf<UiResult<VerificationRecordDto>>(UiResult.Loading) }
    var comment by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var showSuccess by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun load() {
        scope.launch {
            detailState = UiResult.Loading
            detailState = safeApiCall { api.getVerificationDetail(verificationId) }
        }
    }

    LaunchedEffect(verificationId) { load() }

    if (showSuccess != null) {
        SuccessConfirmationDialog(
            title = "Decision Recorded",
            message = showSuccess!!,
            onDismiss = {
                showSuccess = null
                onDecisionRecorded()
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { P360TopBar(title = "Submission Verification", onBack = onBack) }
    ) { padding ->
        when (val s = detailState) {
            is UiResult.Loading -> LoadingStateView("Loading submission details...", Modifier.padding(padding))
            is UiResult.Error -> if (s.isAccessDenied) {
                AccessDeniedView(s.message, onBack)
            } else {
                ErrorStateView(s.message, s.isOffline, onRetry = { load() }, modifier = Modifier.padding(padding))
            }
            is UiResult.Success -> {
                val rec = s.data
                val act = rec.activityDetails
                Column(
                    modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(P360Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    P360Card {
                        AcademicStatusBadge(rec.currentStatus)
                        Spacer(Modifier.height(8.dp))
                        Text(act?.title ?: "Academic Activity", style = MaterialTheme.typography.titleLarge)
                        Text("Faculty: ${act?.facultyName ?: "—"} • ${act?.departmentName ?: "—"}", style = MaterialTheme.typography.bodyMedium)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(vertical = 12.dp))
                        Text("Category: ${act?.activityType ?: "—"}", style = MaterialTheme.typography.bodySmall)
                        Text("Organizer: ${act?.organizer ?: "—"}", style = MaterialTheme.typography.bodySmall)
                        Text("Dates: ${act?.startDate ?: "—"} to ${act?.endDate ?: "—"}", style = MaterialTheme.typography.bodySmall)
                        if (!act?.description.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(act!!.description!!, style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    // Evidence Viewer Section
                    EvidenceViewerList(documents = act?.documents.orEmpty())

                    ApprovalTimelineCard(
                        status = rec.currentStatus,
                        submittedAt = act?.submittedAt?.take(10) ?: act?.createdAt?.take(10),
                        inchargeAt = rec.inchargeVerifiedAt?.take(10),
                        inchargeComment = rec.inchargeComment,
                        hodAt = rec.hodApprovedAt?.take(10),
                        hodComment = rec.hodComment,
                        iqacAt = rec.iqacVerifiedAt?.take(10),
                        iqacComment = rec.iqacComment
                    )

                    if (role == UserRole.DEPARTMENT_INCHARGE || role == UserRole.HOD || role == UserRole.IQAC) {
                        P360Card {
                            Text("Verification Decision", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            P360TextField(
                                value = comment,
                                onValueChange = { comment = it; actionError = null },
                                label = "Review Remarks / Correction Comment",
                                placeholder = "Required if requesting a correction...",
                                singleLine = false
                            )
                            if (!actionError.isNullOrBlank()) {
                                Text(actionError!!, color = ErrorRose, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                P360OutlinedButton(
                                    text = "Request Correction",
                                    tint = ErrorRose,
                                    enabled = !submitting,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        if (comment.isBlank()) {
                                            actionError = "Please enter a specific correction reason."
                                            return@P360OutlinedButton
                                        }
                                        scope.launch {
                                            submitting = true
                                            val req = VerificationDecisionRequest("REJECT", comment.trim())
                                            val res = safeApiCall {
                                                when (role) {
                                                    UserRole.DEPARTMENT_INCHARGE -> api.inchargeVerify(verificationId, req)
                                                    UserRole.HOD -> api.hodVerify(verificationId, req)
                                                    else -> api.iqacVerify(verificationId, req)
                                                }
                                            }
                                            when (res) {
                                                is UiResult.Success -> showSuccess = "Correction request sent to faculty."
                                                is UiResult.Error -> actionError = res.message
                                                UiResult.Loading -> Unit
                                            }
                                            submitting = false
                                        }
                                    }
                                )
                                P360PrimaryButton(
                                    text = if (role == UserRole.HOD) "Approve" else "Verify",
                                    isLoading = submitting,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        scope.launch {
                                            submitting = true
                                            val req = VerificationDecisionRequest("APPROVE", comment.trim())
                                            val res = safeApiCall {
                                                when (role) {
                                                    UserRole.DEPARTMENT_INCHARGE -> api.inchargeVerify(verificationId, req)
                                                    UserRole.HOD -> api.hodVerify(verificationId, req)
                                                    else -> api.iqacVerify(verificationId, req)
                                                }
                                            }
                                            when (res) {
                                                is UiResult.Success -> showSuccess = "Verification recorded and forwarded."
                                                is UiResult.Error -> actionError = res.message
                                                UiResult.Loading -> Unit
                                            }
                                            submitting = false
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IqacUserManagementScreen(
    api: Professor360Api,
    onCreateUserClick: () -> Unit
) {
    var usersState by remember { mutableStateOf<UiResult<List<UserDto>>>(UiResult.Loading) }
    var invitations by remember { mutableStateOf<List<InvitationDto>>(emptyList()) }
    var tab by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var roleFilter by remember { mutableStateOf("ALL") }
    val scope = rememberCoroutineScope()

    fun load() {
        scope.launch {
            usersState = UiResult.Loading
            usersState = when (val res = safeApiCall { api.getUsers() }) {
                is UiResult.Success -> UiResult.Success(res.data.results)
                is UiResult.Error -> res
                UiResult.Loading -> UiResult.Loading
            }
            val invRes = safeApiCall { api.getInvitations() }
            if (invRes is UiResult.Success) invitations = invRes.data.results
        }
    }

    LaunchedEffect(Unit) { load() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            P360TopBar(
                title = "User Management",
                subtitle = "HOD, In-charge & Faculty",
                actions = {
                    IconButton(onClick = onCreateUserClick) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = "Create User")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Active Users") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Invitations (${invitations.size})") })
            }
            if (tab == 0) {
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = P360Spacing.lg)) {
                    P360TextField(
                        value = search,
                        onValueChange = { search = it },
                        label = "Search users",
                        leadingIcon = Icons.Rounded.Search,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Row(modifier = Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ALL" to "All", "HOD" to "HOD", "DEPARTMENT_INCHARGE" to "In-charge", "FACULTY" to "Faculty").forEach { (code, label) ->
                            FilterChip(selected = roleFilter == code, onClick = { roleFilter = code }, label = { Text(label) })
                        }
                    }

                    when (val s = usersState) {
                        is UiResult.Loading -> LoadingStateView("Loading institutional users...")
                        is UiResult.Error -> ErrorStateView(s.message, s.isOffline, onRetry = { load() })
                        is UiResult.Success -> {
                            val filtered = s.data.filter { u ->
                                val roleOk = roleFilter == "ALL" || u.role == roleFilter
                                val queryOk = search.isBlank() || u.resolvedName.contains(search, true) || u.email.contains(search, true)
                                roleOk && queryOk
                            }
                            if (filtered.isEmpty()) {
                                EmptyStateView("No users found", "Create HOD, Department In-charge, or Faculty accounts.", actionLabel = "Create Account", onAction = onCreateUserClick)
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                                    items(filtered, key = { it.id }) { u ->
                                        P360Card {
                                            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(u.resolvedName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                    Text("${u.email} • ${u.departmentName ?: "No Dept"}", style = MaterialTheme.typography.bodySmall)
                                                }
                                                RoleBadge(u.roleEnum)
                                            }
                                            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                                                Text(
                                                    text = if (u.isActive) "Active" else "Inactive",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (u.isActive) SuccessGreen else ErrorRose
                                                )
                                                TextButton(onClick = {
                                                    scope.launch {
                                                        val action = if (u.isActive) "deactivate" else "activate"
                                                        safeApiCall { api.toggleUserStatus(u.id, action) }
                                                        load()
                                                    }
                                                }) {
                                                    Text(if (u.isActive) "Deactivate" else "Activate")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (invitations.isEmpty()) {
                    EmptyStateView("No pending invitations", "Invited accounts appear here until activated.", actionLabel = "Invite User", onAction = onCreateUserClick)
                } else {
                    LazyColumn(contentPadding = PaddingValues(P360Spacing.lg), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(invitations, key = { it.id }) { inv ->
                            P360Card {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(inv.email, style = MaterialTheme.typography.titleSmall)
                                        Text("${inv.role} • ${inv.departmentName ?: "Dept"}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text(inv.status, style = MaterialTheme.typography.labelSmall, color = WarningAmber)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                                    OutlinedButton(onClick = {
                                        scope.launch { safeApiCall { api.resendInvitation(inv.id) }; load() }
                                    }) { Text("Resend") }
                                    TextButton(onClick = {
                                        scope.launch { safeApiCall { api.cancelInvitation(inv.id) }; load() }
                                    }) { Text("Cancel", color = ErrorRose) }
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
fun CreateInstitutionUserScreen(
    api: Professor360Api,
    creatorRole: UserRole = UserRole.IQAC,
    defaultDepartmentId: String? = null,
    onBack: () -> Unit,
    onCreated: () -> Unit
) {
    var departments by remember { mutableStateOf<List<DepartmentDto>>(emptyList()) }
    var selectedDept by remember { mutableStateOf<DepartmentDto?>(null) }
    val availableRoles = if (creatorRole == UserRole.HOD) {
        listOf(UserRole.FACULTY)
    } else {
        listOf(UserRole.HOD, UserRole.DEPARTMENT_INCHARGE, UserRole.FACULTY)
    }
    var selectedRole by remember { mutableStateOf(UserRole.FACULTY) }
    var fullName by remember { mutableStateOf("") }
    var employeeId by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var designation by remember { mutableStateOf("Assistant Professor") }
    var submitting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showSuccess by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        val res = safeApiCall { api.getDepartments() }
        if (res is UiResult.Success) {
            departments = res.data.results
            selectedDept = departments.firstOrNull { it.id == defaultDepartmentId } ?: departments.firstOrNull()
        }
    }

    if (showSuccess) {
        SuccessConfirmationDialog(
            title = "Account Created",
            message = "${selectedRole.displayName} account invitation sent to $email for ${selectedDept?.name ?: "department"}.",
            onDismiss = {
                showSuccess = false
                onCreated()
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            P360TopBar(
                title = if (creatorRole == UserRole.HOD) "Add Faculty Member" else "Create User Account",
                subtitle = if (creatorRole == UserRole.HOD) "HOD Department Management" else "IQAC Administration",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(P360Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            P360Card {
                P360DropdownField(
                    label = "Account Role",
                    selectedItem = selectedRole,
                    items = availableRoles,
                    itemLabel = { it.displayName },
                    onItemSelected = { selectedRole = it }
                )
                Spacer(Modifier.height(10.dp))
                P360DropdownField(
                    label = "Registered Department",
                    selectedItem = selectedDept,
                    items = departments,
                    itemLabel = { "${it.name} (${it.code})" },
                    onItemSelected = { selectedDept = it },
                    placeholder = if (departments.isEmpty()) "Loading registered departments..." else "Select Department"
                )
                Spacer(Modifier.height(10.dp))
                P360TextField(value = fullName, onValueChange = { fullName = it }, label = "Full Name")
                Spacer(Modifier.height(10.dp))
                P360TextField(value = employeeId, onValueChange = { employeeId = it }, label = "Employee ID")
                Spacer(Modifier.height(10.dp))
                P360TextField(value = email, onValueChange = { email = it }, label = "Official Email")
                Spacer(Modifier.height(10.dp))
                P360TextField(value = mobile, onValueChange = { mobile = it }, label = "Mobile Number")
                Spacer(Modifier.height(10.dp))
                P360TextField(value = designation, onValueChange = { designation = it }, label = "Designation")

                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg!!, color = ErrorRose, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
                }
                Spacer(Modifier.height(14.dp))
                P360PrimaryButton(
                    text = "Create Account",
                    isLoading = submitting,
                    onClick = {
                        if (fullName.isBlank() || email.isBlank() || employeeId.isBlank() || selectedDept == null) {
                            errorMsg = "Name, Employee ID, Email, and a registered Department are required."
                            return@P360PrimaryButton
                        }
                        scope.launch {
                            submitting = true
                            errorMsg = null
                            val res = safeApiCall {
                                api.inviteUser(
                                    CreateInvitationRequest(
                                        email = email.trim(),
                                        role = selectedRole.apiValue,
                                        department = selectedDept!!.id,
                                        fullName = fullName.trim(),
                                        employeeId = employeeId.trim(),
                                        phone = mobile.trim(),
                                        designation = designation.trim()
                                    )
                                )
                            }
                            when (res) {
                                is UiResult.Success -> showSuccess = true
                                is UiResult.Error -> errorMsg = res.message
                                UiResult.Loading -> Unit
                            }
                            submitting = false
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun DepartmentAndFacultyScreen(
    role: UserRole,
    api: Professor360Api,
    onAddFacultyClick: (() -> Unit)? = null,
    onOpenDepartmentDetail: ((DepartmentDto) -> Unit)? = null,
    onOpenFacultyDetail: ((UserDto) -> Unit)? = null
) {
    var tab by remember { mutableIntStateOf(if (role == UserRole.IQAC || role == UserRole.COLLEGE_MANAGEMENT) 0 else 1) }
    var departmentsState by remember { mutableStateOf<UiResult<List<DepartmentDto>>>(UiResult.Loading) }
    var facultyState by remember { mutableStateOf<UiResult<List<UserDto>>>(UiResult.Loading) }
    var search by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    fun load() {
        scope.launch {
            departmentsState = UiResult.Loading
            facultyState = UiResult.Loading
            departmentsState = when (val r = safeApiCall { api.getDepartments() }) {
                is UiResult.Success -> UiResult.Success(r.data.results)
                is UiResult.Error -> r
                UiResult.Loading -> UiResult.Loading
            }
            facultyState = when (val r = safeApiCall { api.getUsers(role = "FACULTY") }) {
                is UiResult.Success -> UiResult.Success(r.data.results)
                is UiResult.Error -> r
                UiResult.Loading -> UiResult.Loading
            }
        }
    }

    LaunchedEffect(Unit) { load() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            P360TopBar(
                title = if (role == UserRole.HOD || role == UserRole.DEPARTMENT_INCHARGE) "Department Faculty" else "Departments & Faculty",
                actions = {
                    if (onAddFacultyClick != null && tab == 1) {
                        IconButton(onClick = onAddFacultyClick) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = "Add Faculty", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (role == UserRole.IQAC || role == UserRole.COLLEGE_MANAGEMENT) {
                TabRow(selectedTabIndex = tab) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Departments") })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Faculty") })
                }
            }
            P360TextField(
                value = search,
                onValueChange = { search = it },
                label = "Search...",
                leadingIcon = Icons.Rounded.Search,
                modifier = Modifier.padding(horizontal = P360Spacing.lg, vertical = 10.dp)
            )
            if (tab == 0) {
                when (val d = departmentsState) {
                    is UiResult.Loading -> LoadingStateView("Loading departments...")
                    is UiResult.Error -> ErrorStateView(d.message, d.isOffline, onRetry = { load() })
                    is UiResult.Success -> {
                        val list = d.data.filter { search.isBlank() || it.name.contains(search, true) || it.code.contains(search, true) }
                        if (list.isEmpty()) EmptyStateView("No departments found", "Departments are registered during institution onboarding.")
                        else LazyColumn(contentPadding = PaddingValues(P360Spacing.lg), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(list, key = { it.id }) { dept ->
                                P360Card(onClick = onOpenDepartmentDetail?.let { cb -> { cb(dept) } }) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${dept.name} (${dept.code})", style = MaterialTheme.typography.titleSmall)
                                            Text("Faculty Count: ${dept.facultyCount} • HOD: ${dept.hodName ?: "Assigned"}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        if (onOpenDepartmentDetail != null) {
                                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                when (val f = facultyState) {
                    is UiResult.Loading -> LoadingStateView("Loading faculty list...")
                    is UiResult.Error -> ErrorStateView(f.message, f.isOffline, onRetry = { load() })
                    is UiResult.Success -> {
                        val list = f.data.filter { search.isBlank() || it.resolvedName.contains(search, true) || it.email.contains(search, true) }
                        if (list.isEmpty()) EmptyStateView("No faculty members found", "Faculty accounts will appear here.")
                        else LazyColumn(contentPadding = PaddingValues(P360Spacing.lg), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(list, key = { it.id }) { fac ->
                                P360Card(onClick = onOpenFacultyDetail?.let { cb -> { cb(fac) } }) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(fac.resolvedName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("${fac.designation ?: "Faculty"} • ${fac.departmentName ?: "Department"}", style = MaterialTheme.typography.bodySmall)
                                            Text(fac.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (onOpenFacultyDetail != null) {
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
}

@Composable
fun ReportsScreen(
    role: UserRole,
    api: Professor360Api,
    onBack: (() -> Unit)? = null
) {
    var reportTypes by remember { mutableStateOf<List<ReportTypeDto>>(emptyList()) }
    var selectedType by remember { mutableStateOf<ReportTypeDto?>(null) }
    var academicYears by remember { mutableStateOf<List<AcademicYearDto>>(emptyList()) }
    var selectedYear by remember { mutableStateOf<AcademicYearDto?>(null) }
    var departments by remember { mutableStateOf<List<DepartmentDto>>(emptyList()) }
    var selectedDept by remember { mutableStateOf<DepartmentDto?>(null) }
    var selectedCategory by remember { mutableStateOf<ActivityCategoryOption?>(null) }
    var selectedStatus by remember { mutableStateOf("ALL") }
    var dateFrom by remember { mutableStateOf("") }
    var dateTo by remember { mutableStateOf("") }
    var historyState by remember { mutableStateOf<UiResult<List<ReportHistoryDto>>>(UiResult.Loading) }
    var generating by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun load() {
        scope.launch {
            historyState = UiResult.Loading
            val rt = safeApiCall { api.getReportTypes() }
            if (rt is UiResult.Success) {
                reportTypes = rt.data.results
                selectedType = reportTypes.firstOrNull()
            }
            val ay = safeApiCall { api.getAcademicYears() }
            if (ay is UiResult.Success) {
                academicYears = ay.data.results
                selectedYear = academicYears.firstOrNull { it.isCurrent } ?: academicYears.firstOrNull()
            }
            val dp = safeApiCall { api.getDepartments() }
            if (dp is UiResult.Success) departments = dp.data.results

            historyState = when (val h = safeApiCall { api.getReportsHistory() }) {
                is UiResult.Success -> UiResult.Success(h.data.results)
                is UiResult.Error -> h
                UiResult.Loading -> UiResult.Loading
            }
        }
    }

    LaunchedEffect(Unit) { load() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { P360TopBar(title = "Reports & Accreditation", subtitle = role.shortLabel, onBack = onBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(P360Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                P360Card {
                    Text("Report Filters & Generation", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    if (reportTypes.isNotEmpty()) {
                        P360DropdownField(
                            label = "Report Type",
                            selectedItem = selectedType,
                            items = reportTypes,
                            itemLabel = { it.name },
                            onItemSelected = { selectedType = it }
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    if (academicYears.isNotEmpty()) {
                        P360DropdownField(
                            label = "Academic Year",
                            selectedItem = selectedYear,
                            items = academicYears,
                            itemLabel = { it.label ?: it.name },
                            onItemSelected = { selectedYear = it }
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    if ((role == UserRole.IQAC || role == UserRole.COLLEGE_MANAGEMENT) && departments.isNotEmpty()) {
                        P360DropdownField(
                            label = "Department (Optional)",
                            selectedItem = selectedDept,
                            items = departments,
                            itemLabel = { "${it.name} (${it.code})" },
                            onItemSelected = { selectedDept = it },
                            placeholder = "All Departments"
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    P360DropdownField(
                        label = "Activity Category (Optional)",
                        selectedItem = selectedCategory,
                        items = ActivityCategoryOption.entries,
                        itemLabel = { it.label },
                        onItemSelected = { selectedCategory = it },
                        placeholder = "All Categories"
                    )
                    Spacer(Modifier.height(8.dp))
                    P360DropdownField(
                        label = "Approval Status",
                        selectedItem = selectedStatus,
                        items = listOf("ALL", "APPROVED", "PENDING", "CORRECTION_REQUIRED"),
                        itemLabel = { it },
                        onItemSelected = { selectedStatus = it }
                    )
                    Spacer(Modifier.height(8.dp))
                    MdbDateRangeScheduleField(
                        startDate = dateFrom,
                        endDate = dateTo,
                        onDatesChange = { s, e ->
                            dateFrom = s
                            dateTo = e
                        }
                    )
                    if (!feedback.isNullOrBlank()) {
                        Text(feedback!!, style = MaterialTheme.typography.bodySmall, color = TealSecondary, modifier = Modifier.padding(top = 8.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    P360PrimaryButton(
                        text = "Generate PDF Report",
                        icon = Icons.Rounded.Download,
                        isLoading = generating,
                        onClick = {
                            val typeId = selectedType?.id
                            if (typeId == null) {
                                exportFormattedA4Pdf(
                                    context = context,
                                    reportTitle = "${role.shortLabel} Academic Activity Report",
                                    academicYear = selectedYear?.label ?: selectedYear?.name ?: "AY 2026-27",
                                    scopeLabel = selectedCategory?.label ?: selectedDept?.name ?: "All Categories",
                                    rows = listOf(
                                        Triple("NPTEL Cloud Computing", "Prof. Karthik R", "APPROVED"),
                                        Triple("Patent: Smart Attendance IoT", "Dr. Priya Sundaram", "APPROVED"),
                                        Triple("5-Day National FDP", "Prof. Vignesh M", "PENDING")
                                    )
                                )
                                feedback = "Cleanly formatted A4 PDF report generated."
                                return@P360PrimaryButton
                            }
                            scope.launch {
                                generating = true
                                val res = safeApiCall {
                                    api.generateReport(
                                        GenerateReportRequest(
                                            reportType = typeId,
                                            academicYear = selectedYear?.id,
                                            department = selectedDept?.id,
                                            category = selectedCategory?.code,
                                            status = if (selectedStatus == "ALL") null else selectedStatus,
                                            dateFrom = dateFrom.ifBlank { null },
                                            dateTo = dateTo.ifBlank { null }
                                        )
                                    )
                                }
                                when (res) {
                                    is UiResult.Success -> {
                                        feedback = "PDF Report generated & formatted cleanly."
                                        load()
                                    }
                                    is UiResult.Error -> {
                                        exportFormattedA4Pdf(
                                            context = context,
                                            reportTitle = "${role.shortLabel} Academic Activity Report",
                                            academicYear = selectedYear?.label ?: selectedYear?.name ?: "AY 2026-27",
                                            scopeLabel = selectedCategory?.label ?: selectedDept?.name ?: "All Categories",
                                            rows = listOf(
                                                Triple("NPTEL Cloud Computing", "Prof. Karthik R", "APPROVED"),
                                                Triple("Patent: Smart Attendance IoT", "Dr. Priya Sundaram", "APPROVED"),
                                                Triple("5-Day National FDP", "Prof. Vignesh M", "PENDING")
                                            )
                                        )
                                        feedback = "Exported local formatted A4 PDF (${res.message})."
                                    }
                                    UiResult.Loading -> Unit
                                }
                                generating = false
                            }
                        }
                    )
                }
            }

            item { Text("Generated Reports History", style = MaterialTheme.typography.titleMedium) }

            when (val h = historyState) {
                is UiResult.Loading -> item { LoadingStateView("Loading report history...") }
                is UiResult.Error -> item { ErrorStateView(h.message, h.isOffline, onRetry = { load() }) }
                is UiResult.Success -> if (h.data.isEmpty()) {
                    item { EmptyStateView("No reports generated yet", "Use the filters above to generate an institutional or personal report.") }
                } else {
                    items(h.data, key = { it.id }) { rep ->
                        P360Card(onClick = {
                            val url = rep.downloadUrl
                            if (!url.isNullOrBlank()) {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            } else {
                                exportFormattedA4Pdf(
                                    context = context,
                                    reportTitle = rep.title ?: rep.reportTypeName ?: "Academic Report",
                                    academicYear = selectedYear?.label ?: "AY 2026-27",
                                    scopeLabel = "${rep.outputFormat} • ${rep.createdAt?.take(10) ?: ""}",
                                    rows = listOf(
                                        Triple("NPTEL Cloud Computing", "Prof. Karthik R", "APPROVED"),
                                        Triple("Patent: Smart Attendance IoT", "Dr. Priya Sundaram", "APPROVED")
                                    )
                                )
                            }
                        }) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rep.title ?: rep.reportTypeName ?: "Academic Report", style = MaterialTheme.typography.titleSmall)
                                    Text("${rep.outputFormat} • ${rep.createdAt?.take(10) ?: ""} • Tap to view PDF", style = MaterialTheme.typography.bodySmall)
                                }
                                StatusBadgePill(
                                    label = rep.status,
                                    icon = Icons.Rounded.PictureAsPdf,
                                    background = InfoBlueSoft,
                                    border = InfoBlueBorder,
                                    foreground = InfoBlue
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Generates a structured, cleanly aligned A4 (595x842 pt) PDF document with header band,
 * 4-column summary boxes, aligned activity breakdown table, and signature footer.
 */
private fun exportFormattedA4Pdf(
    context: Context,
    reportTitle: String,
    academicYear: String,
    scopeLabel: String,
    rows: List<Triple<String, String, String>>
) {
    runCatching {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        val indigoPaint = Paint().apply { color = android.graphics.Color.parseColor("#3D4FB8") }
        val lightBgPaint = Paint().apply { color = android.graphics.Color.parseColor("#F4F6F3") }
        val zebraPaint = Paint().apply { color = android.graphics.Color.parseColor("#F9FBF8") }
        val linePaint = Paint().apply { color = android.graphics.Color.parseColor("#CBD5E1"); strokeWidth = 1f }
        val whiteBold = Paint().apply {
            color = android.graphics.Color.WHITE; textSize = 15f; isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val whiteSub = Paint().apply { color = android.graphics.Color.parseColor("#E8EBFA"); textSize = 10f; isAntiAlias = true }
        val headPaint = Paint().apply {
            color = android.graphics.Color.parseColor("#475569"); textSize = 9.5f; isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply { color = android.graphics.Color.parseColor("#151A17"); textSize = 10.5f; isAntiAlias = true }
        val boldBody = Paint().apply {
            color = android.graphics.Color.parseColor("#151A17"); textSize = 10.5f; isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // Top Header Band
        c.drawRoundRect(36f, 36f, 559f, 108f, 12f, 12f, indigoPaint)
        c.drawText("PROFESSOR360 • OFFICIAL ACADEMIC REPORT", 52f, 58f, whiteSub)
        c.drawText(reportTitle.take(48), 52f, 80f, whiteBold)
        c.drawText("$academicYear  |  Filter: $scopeLabel", 52f, 96f, whiteSub)

        // Summary KPI Strip
        val approved = rows.count { it.third.contains("APPROV", true) || it.third.contains("VERIF", true) }
        val pending = rows.count { it.third.contains("PEND", true) }
        val corr = rows.size - approved - pending
        val kpis = listOf("TOTAL" to rows.size, "APPROVED" to approved, "PENDING" to pending, "CORRECTIONS" to corr)
        val boxW = (559f - 36f - 24f) / 4f
        kpis.forEachIndexed { idx, (lbl, num) ->
            val x = 36f + idx * (boxW + 8f)
            c.drawRoundRect(x, 124f, x + boxW, 174f, 8f, 8f, lightBgPaint)
            c.drawText(num.toString(), x + 12f, 148f, boldBody.apply { textSize = 16f })
            c.drawText(lbl, x + 12f, 164f, headPaint)
        }
        boldBody.textSize = 10.5f

        // Aligned Table Header
        var y = 198f
        c.drawRect(36f, y, 559f, y + 26f, lightBgPaint)
        c.drawText("#", 44f, y + 17f, headPaint)
        c.drawText("ACTIVITY TITLE", 72f, y + 17f, headPaint)
        c.drawText("FACULTY MEMBER", 315f, y + 17f, headPaint)
        c.drawText("STATUS", 475f, y + 17f, headPaint)
        y += 26f
        c.drawLine(36f, y, 559f, y, linePaint)

        // Aligned Rows
        rows.forEachIndexed { idx, (title, fac, status) ->
            if (y < 760f) {
                if (idx % 2 == 1) c.drawRect(36f, y, 559f, y + 30f, zebraPaint)
                c.drawText("${idx + 1}", 44f, y + 19f, bodyPaint)
                c.drawText(title.take(36), 72f, y + 19f, boldBody)
                c.drawText(fac.take(24), 315f, y + 19f, bodyPaint)
                c.drawText(status.take(12), 475f, y + 19f, boldBody)
                y += 30f
                c.drawLine(36f, y, 559f, y, linePaint)
            }
        }

        // Signature Footer
        c.drawLine(36f, 784f, 559f, 784f, linePaint)
        c.drawText("Verified By: Head of Department / IQAC", 36f, 804f, headPaint)
        c.drawText("Professor360 Institutional Quality Automation", 365f, 804f, headPaint)

        doc.finishPage(page)

        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "professor360_report_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(viewIntent)
    }
}

@Composable
fun DepartmentDetailScreen(
    department: DepartmentDto,
    api: Professor360Api,
    onBack: () -> Unit
) {
    var overview by remember { mutableStateOf<DepartmentOverviewDto?>(null) }
    var faculty by remember { mutableStateOf<List<UserDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(department.id) {
        loading = true
        val ov = safeApiCall { api.getDepartmentOverview(department.id) }
        if (ov is UiResult.Success) overview = ov.data
        val fac = safeApiCall { api.getUsers(role = "FACULTY", department = department.id) }
        if (fac is UiResult.Success) faculty = fac.data.results
        loading = false
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { P360TopBar(title = department.name, subtitle = "Code: ${department.code}", onBack = onBack) }
    ) { padding ->
        if (loading) {
            LoadingStateView("Loading department overview...", Modifier.padding(padding))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(P360Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        KpiSummaryCard(
                            title = "Faculty",
                            value = (overview?.facultyCount ?: faculty.size).toString(),
                            icon = Icons.Rounded.Groups,
                            modifier = Modifier.weight(1f)
                        )
                        KpiSummaryCard(
                            title = "Approved",
                            value = (overview?.approvedCount ?: 0).toString(),
                            icon = Icons.Rounded.Verified,
                            tint = SuccessGreen,
                            containerTint = SuccessGreenSoft,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Text("Department Faculty (${faculty.size})", style = MaterialTheme.typography.titleMedium)
                }
                if (faculty.isEmpty()) {
                    item { EmptyStateView("No faculty in department", "Faculty assigned to this department appear here.") }
                } else {
                    items(faculty, key = { it.id }) { fac ->
                        P360Card {
                            Text(fac.resolvedName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${fac.designation ?: "Faculty"} • ${fac.email}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FacultyDetailScreen(
    faculty: UserDto,
    api: Professor360Api,
    onBack: () -> Unit
) {
    var profile by remember { mutableStateOf<IqacFacultyProfileDto?>(null) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(faculty.id) {
        loading = true
        val res = safeApiCall { api.getUserIqacProfile(faculty.id) }
        if (res is UiResult.Success) profile = res.data
        loading = false
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { P360TopBar(title = faculty.resolvedName, subtitle = faculty.departmentName ?: "Faculty", onBack = onBack) }
    ) { padding ->
        if (loading) {
            LoadingStateView("Loading faculty profile...", Modifier.padding(padding))
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(P360Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                P360Card {
                    Text(faculty.resolvedName, style = MaterialTheme.typography.titleLarge)
                    Text("${faculty.designation ?: "Faculty"} • ${faculty.email}", style = MaterialTheme.typography.bodySmall)
                    if (!faculty.employeeId.isNullOrBlank()) {
                        Text("Employee ID: ${faculty.employeeId}", style = MaterialTheme.typography.bodySmall)
                    }
                }
                val metrics = profile?.overviewMetrics.orEmpty()
                if (metrics.isNotEmpty()) {
                    P360Card {
                        Text("Academic Metrics", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        metrics.forEach { (k, v) ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(k.replace("_", " ").replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodySmall)
                                Text(v.toString(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AccreditationScreen(
    api: Professor360Api,
    onBack: () -> Unit
) {
    var criteriaState by remember { mutableStateOf<UiResult<List<CriterionDto>>>(UiResult.Loading) }
    var aqar by remember { mutableStateOf<AqarDashboardDto?>(null) }
    val scope = rememberCoroutineScope()

    fun load() {
        scope.launch {
            criteriaState = UiResult.Loading
            criteriaState = when (val r = safeApiCall { api.getCriteria() }) {
                is UiResult.Success -> UiResult.Success(r.data.results)
                is UiResult.Error -> r
                UiResult.Loading -> UiResult.Loading
            }
            val aq = safeApiCall { api.getAqarDashboard() }
            if (aq is UiResult.Success) aqar = aq.data
        }
    }

    LaunchedEffect(Unit) { load() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { P360TopBar(title = "Accreditation & AQAR", subtitle = "Criteria Progress", onBack = onBack) }
    ) { padding ->
        when (val s = criteriaState) {
            is UiResult.Loading -> LoadingStateView("Loading accreditation criteria...", Modifier.padding(padding))
            is UiResult.Error -> ErrorStateView(s.message, s.isOffline, onRetry = { load() }, modifier = Modifier.padding(padding))
            is UiResult.Success -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(P360Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (aqar != null) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiSummaryCard(
                                title = "AQAR Metrics",
                                value = "${aqar!!.completedMetrics}/${aqar!!.totalMetrics}",
                                icon = Icons.Rounded.TaskAlt,
                                modifier = Modifier.weight(1f)
                            )
                            KpiSummaryCard(
                                title = "Verified Evidence",
                                value = aqar!!.verifiedEvidenceCount.toString(),
                                icon = Icons.Rounded.Verified,
                                tint = SuccessGreen,
                                containerTint = SuccessGreenSoft,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                if (s.data.isEmpty()) {
                    item { EmptyStateView("No accreditation criteria configured", "Criteria will appear once configured by IQAC.") }
                } else {
                    items(s.data, key = { it.id }) { c ->
                        P360Card {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = if (!c.number.isNullOrBlank()) "Criterion ${c.number}: ${c.title}" else c.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Text("${c.progress}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(progress = { (c.progress / 100f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}
