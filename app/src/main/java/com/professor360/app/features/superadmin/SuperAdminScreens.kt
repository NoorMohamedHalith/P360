package com.professor360.app.features.superadmin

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.professor360.app.core.designsystem.*
import com.professor360.app.core.model.*
import com.professor360.app.core.network.Professor360Api
import com.professor360.app.core.network.UiResult
import com.professor360.app.core.network.safeApiCall
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private fun formatValidityRemaining(rawDate: String?): String {
    val datePart = rawDate?.take(10) ?: return "—"
    return runCatching {
        val target = LocalDate.parse(datePart)
        val days = ChronoUnit.DAYS.between(LocalDate.now(), target)
        when {
            days > 0 -> "$days days remaining"
            days == 0L -> "Expires today"
            else -> "Expired ${-days} days ago"
        }
    }.getOrElse { datePart }
}

@Composable
private fun SubscriptionDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SuperAdminDashboardScreen(
    api: Professor360Api,
    unreadCount: Int,
    onNotificationsClick: () -> Unit,
    onProfileClick: () -> Unit,
    onNavigateInstitutions: () -> Unit,
    onNavigateRegisterInstitution: () -> Unit,
    onNavigateSubscriptions: () -> Unit,
    onOpenInstitutionDetail: (InstitutionDto) -> Unit
) {
    var collegesState by remember { mutableStateOf<UiResult<List<InstitutionDto>>>(UiResult.Loading) }
    var billingSummary by remember { mutableStateOf<AdminBillingSummaryDto?>(null) }
    val scope = rememberCoroutineScope()

    fun load() {
        scope.launch {
            collegesState = UiResult.Loading
            val colRes = safeApiCall { api.getColleges() }
            collegesState = when (colRes) {
                is UiResult.Success -> UiResult.Success(colRes.data.results)
                is UiResult.Error -> colRes
                UiResult.Loading -> UiResult.Loading
            }
            val billRes = safeApiCall { api.getAdminBillingSummary() }
            if (billRes is UiResult.Success) {
                billingSummary = billRes.data
            }
        }
    }

    LaunchedEffect(Unit) { load() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            P360TopBar(
                title = "Platform Administration",
                subtitle = "Super Admin Console",
                unreadCount = unreadCount,
                onNotificationsClick = onNotificationsClick,
                onProfileClick = onProfileClick
            )
        }
    ) { padding ->
        when (val s = collegesState) {
            is UiResult.Loading -> LoadingStateView("Loading platform metrics...", Modifier.padding(padding))
            is UiResult.Error -> ErrorStateView(s.message, s.isOffline, onRetry = { load() }, modifier = Modifier.padding(padding))
            is UiResult.Success -> {
                val colleges = s.data
                val activeInsts = colleges.count { it.isActive || it.status.equals("ACTIVE", true) }
                val activeSubs = billingSummary?.activeSubscriptions ?: colleges.count { it.subscriptionStatus.equals("ACTIVE", true) }
                val pendingSubs = billingSummary?.pendingSubscriptions ?: colleges.count { it.subscriptionStatus.equals("PENDING", true) }
                val expiredSubs = billingSummary?.expiredSubscriptions ?: colleges.count { it.subscriptionStatus.equals("EXPIRED", true) }

                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(P360Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        P360Card(containerColor = MaterialTheme.colorScheme.primaryContainer, borderColor = IndigoAccent.copy(alpha = 0.2f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    "Platform privacy active: Institutional faculty activities, certificates, and academic records are strictly isolated from Super Admin.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiSummaryCard(
                                title = "Registered Institutions",
                                value = colleges.size.toString(),
                                icon = Icons.Rounded.AccountBalance,
                                modifier = Modifier.weight(1f),
                                onClick = onNavigateInstitutions
                            )
                            KpiSummaryCard(
                                title = "Active Institutions",
                                value = activeInsts.toString(),
                                icon = Icons.Rounded.CheckCircle,
                                tint = SuccessGreen,
                                containerTint = SuccessGreenSoft,
                                modifier = Modifier.weight(1f),
                                onClick = onNavigateInstitutions
                            )
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiSummaryCard(
                                title = "Active Subs",
                                value = activeSubs.toString(),
                                icon = Icons.Rounded.CreditScore,
                                tint = TealSecondary,
                                containerTint = TealSoft,
                                modifier = Modifier.weight(1f),
                                onClick = onNavigateSubscriptions
                            )
                            KpiSummaryCard(
                                title = "Pending / Expired",
                                value = "$pendingSubs / $expiredSubs",
                                icon = Icons.Rounded.Schedule,
                                tint = WarningAmber,
                                containerTint = WarningAmberSoft,
                                modifier = Modifier.weight(1f),
                                onClick = onNavigateSubscriptions
                            )
                        }
                    }

                    if (billingSummary != null) {
                        item {
                            KpiSummaryCard(
                                title = "Total Platform Revenue",
                                value = "₹${billingSummary!!.totalRevenue.toLong()}",
                                icon = Icons.Rounded.Payments,
                                tint = NavyPrimary,
                                containerTint = MaterialTheme.colorScheme.primaryContainer,
                                onClick = onNavigateSubscriptions
                            )
                        }
                    }

                    item {
                        P360PrimaryButton(
                            text = "Register New Institution",
                            icon = Icons.Rounded.AddBusiness,
                            onClick = onNavigateRegisterInstitution
                        )
                    }

                    item {
                        Text("Recent Institution Registrations", style = MaterialTheme.typography.titleMedium)
                    }

                    if (colleges.isEmpty()) {
                        item {
                            EmptyStateView("No institutions registered", "Register an institution to begin onboarding.", Icons.Rounded.AccountBalance)
                        }
                    } else {
                        items(colleges.take(6), key = { it.id }) { inst ->
                            P360Card(onClick = { onOpenInstitutionDetail(inst) }) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(inst.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("Code: ${inst.code} • ${inst.state ?: inst.city ?: "India"}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    SubscriptionStatusBadge(inst.subscriptionStatus ?: if (inst.isActive) "ACTIVE" else "PENDING")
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
fun InstitutionListScreen(
    api: Professor360Api,
    onRegisterClick: () -> Unit,
    onOpenDetail: (InstitutionDto) -> Unit
) {
    var state by remember { mutableStateOf<UiResult<List<InstitutionDto>>>(UiResult.Loading) }
    var search by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    fun load() {
        scope.launch {
            state = UiResult.Loading
            state = when (val res = safeApiCall { api.getColleges() }) {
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
                title = "Institutions",
                actions = {
                    IconButton(onClick = onRegisterClick) {
                        Icon(Icons.Rounded.Add, contentDescription = "Register Institution")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = P360Spacing.lg)) {
            P360TextField(
                value = search,
                onValueChange = { search = it },
                label = "Filter institutions",
                leadingIcon = Icons.Rounded.Search,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            when (val s = state) {
                is UiResult.Loading -> LoadingStateView("Loading institutions...")
                is UiResult.Error -> ErrorStateView(s.message, s.isOffline, onRetry = { load() })
                is UiResult.Success -> {
                    val filtered = s.data.filter {
                        search.isBlank() || it.name.contains(search, true) || it.code.contains(search, true)
                    }
                    if (filtered.isEmpty()) {
                        EmptyStateView("No institutions match", "Try a different search or register a new institution.", actionLabel = "Register Institution", onAction = onRegisterClick)
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                            items(filtered, key = { it.id }) { inst ->
                                P360Card(onClick = { onOpenDetail(inst) }) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(inst.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("Code: ${inst.code} • ${inst.institutionType ?: "Higher Education"}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        SubscriptionStatusBadge(inst.subscriptionStatus ?: if (inst.isActive) "ACTIVE" else "SUSPENDED")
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
fun InstitutionDetailScreen(
    api: Professor360Api,
    institution: InstitutionDto,
    onBack: () -> Unit
) {
    var currentInst by remember { mutableStateOf(institution) }
    var busy by remember { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    if (confirmRemove) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            title = { Text("Remove Institution?") },
            text = { Text("Remove ${currentInst.name} (${currentInst.code}) from registered institutions?") },
            confirmButton = {
                TextButton(onClick = {
                    confirmRemove = false
                    scope.launch {
                        busy = true
                        when (val res = safeApiCall { api.deleteCollege(currentInst.id) }) {
                            is UiResult.Success -> onBack()
                            is UiResult.Error -> message = res.message
                            UiResult.Loading -> Unit
                        }
                        busy = false
                    }
                }) { Text("Remove", color = ErrorRose) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemove = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { P360TopBar(title = "Institution Details", onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(P360Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            P360Card {
                Text(currentInst.name, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                SubscriptionStatusBadge(currentInst.subscriptionStatus ?: if (currentInst.isActive) "ACTIVE" else "SUSPENDED")
                HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(vertical = 12.dp))
                DetailRow("Institution Code", currentInst.code)
                DetailRow("Type", currentInst.institutionType ?: "—")
                DetailRow("Affiliated University", currentInst.affiliatedUniversity ?: "—")
                DetailRow("Official Email", currentInst.officialEmail ?: currentInst.adminEmail ?: "—")
                DetailRow("Location", listOfNotNull(currentInst.city, currentInst.district, currentInst.state).joinToString(", ").ifBlank { "—" })
                DetailRow("Registered Departments", currentInst.departments.size.toString())
            }

            if (currentInst.departments.isNotEmpty()) {
                P360Card {
                    Text("Registered Departments", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    currentInst.departments.forEach { dept ->
                        Text("• ${dept.name} (${dept.code})", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (!message.isNullOrBlank()) {
                Text(message!!, style = MaterialTheme.typography.bodySmall, color = TealSecondary)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                P360PrimaryButton(
                    text = if (currentInst.isActive) "Suspend" else "Activate",
                    isLoading = busy,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        scope.launch {
                            busy = true
                            val res = if (currentInst.isActive) {
                                safeApiCall { api.suspendCollege(currentInst.id, mapOf("reason" to "Administrative review")) }
                            } else {
                                safeApiCall { api.activateCollege(currentInst.id) }
                            }
                            when (res) {
                                is UiResult.Success -> {
                                    currentInst = currentInst.copy(isActive = !currentInst.isActive)
                                    message = "Institution status updated."
                                }
                                is UiResult.Error -> message = res.message
                                UiResult.Loading -> Unit
                            }
                            busy = false
                        }
                    }
                )
                P360OutlinedButton(
                    text = "Remove",
                    icon = Icons.Rounded.DeleteOutline,
                    modifier = Modifier.weight(1f),
                    onClick = { confirmRemove = true }
                )
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun InstitutionRegistrationScreen(
    api: Professor360Api,
    onBack: () -> Unit,
    onCompleted: () -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var instType by remember { mutableStateOf("Engineering College") }
    var university by remember { mutableStateOf("") }
    var officialEmail by remember { mutableStateOf("") }
    var contactNumber by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var mgmtName by remember { mutableStateOf("") }
    var mgmtEmail by remember { mutableStateOf("") }
    var mgmtPhone by remember { mutableStateOf("") }

    val departmentCatalogue = remember {
        listOf(
            "Computer Science & Engineering",
            "Information Technology",
            "Electronics & Communication Engineering",
            "Electrical & Electronics Engineering",
            "Mechanical Engineering",
            "Civil Engineering",
            "Artificial Intelligence & Data Science",
            "Mathematics",
            "Physics",
            "Chemistry",
            "Commerce & Management",
            "English & Humanities"
        )
    }
    var selectedDepts by remember { mutableStateOf(setOf("Computer Science & Engineering", "Information Technology")) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showConfirmation by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    if (showConfirmation) {
        SuccessConfirmationDialog(
            title = "Institution Registered",
            message = "$name ($code) has been onboarded with ${selectedDepts.size} departments and Management representative $mgmtName.",
            onDismiss = {
                showConfirmation = false
                onCompleted()
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { P360TopBar(title = "Institution Onboarding", subtitle = "Step $step of 4", onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(P360Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LinearProgressIndicator(progress = { step / 4f }, modifier = Modifier.fillMaxWidth())

            P360Card {
                when (step) {
                    1 -> {
                        Text("Step 1: Institution Details", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(12.dp))
                        P360TextField(value = name, onValueChange = { name = it }, label = "Institution Name")
                        Spacer(Modifier.height(10.dp))
                        P360TextField(value = code, onValueChange = { code = it }, label = "Institution Code")
                        Spacer(Modifier.height(10.dp))
                        P360DropdownField(
                            label = "Institution Type",
                            selectedItem = instType,
                            items = listOf("Engineering College", "Arts and Science College", "Polytechnic College", "University", "Other Higher Education"),
                            itemLabel = { it },
                            onItemSelected = { instType = it }
                        )
                        Spacer(Modifier.height(10.dp))
                        P360TextField(value = university, onValueChange = { university = it }, label = "Affiliated University")
                    }
                    2 -> {
                        Text("Step 2: Contact & Location", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(12.dp))
                        P360TextField(value = officialEmail, onValueChange = { officialEmail = it }, label = "Official Email")
                        Spacer(Modifier.height(10.dp))
                        P360TextField(value = contactNumber, onValueChange = { contactNumber = it }, label = "Contact Number")
                        Spacer(Modifier.height(10.dp))
                        P360TextField(value = address, onValueChange = { address = it }, label = "Institution Address", singleLine = false)
                        Spacer(Modifier.height(10.dp))
                        P360TextField(value = state, onValueChange = { state = it }, label = "State")
                        Spacer(Modifier.height(10.dp))
                        P360TextField(value = district, onValueChange = { district = it }, label = "District")
                    }
                    3 -> {
                        Text("Step 3: Department Selection", style = MaterialTheme.typography.titleMedium)
                        Text("Selected departments are automatically registered for the institution.", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(10.dp))
                        departmentCatalogue.forEach { dept ->
                            MdbJellyCheckbox(
                                checked = selectedDepts.contains(dept),
                                onCheckedChange = { checked ->
                                    selectedDepts = if (checked) selectedDepts + dept else selectedDepts - dept
                                },
                                label = dept,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    4 -> {
                        Text("Step 4: Initial Management Representative", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(12.dp))
                        P360TextField(value = mgmtName, onValueChange = { mgmtName = it }, label = "Management Representative Name")
                        Spacer(Modifier.height(10.dp))
                        P360TextField(value = mgmtEmail, onValueChange = { mgmtEmail = it }, label = "Management Email")
                        Spacer(Modifier.height(10.dp))
                        P360TextField(value = mgmtPhone, onValueChange = { mgmtPhone = it }, label = "Management Contact Number")
                    }
                }

                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg!!, color = ErrorRose, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                if (step > 1) {
                    P360OutlinedButton(text = "Previous", onClick = { step-- }, modifier = Modifier.weight(1f))
                }
                if (step < 4) {
                    P360PrimaryButton(
                        text = "Next",
                        onClick = {
                            errorMsg = null
                            if (step == 1 && (name.isBlank() || code.isBlank())) {
                                errorMsg = "Institution name and code are required."
                                return@P360PrimaryButton
                            }
                            if (step == 3 && selectedDepts.isEmpty()) {
                                errorMsg = "Select at least one department."
                                return@P360PrimaryButton
                            }
                            step++
                        },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    P360PrimaryButton(
                        text = "Complete Registration",
                        isLoading = isSubmitting,
                        onClick = {
                            if (mgmtName.isBlank() || mgmtEmail.isBlank()) {
                                errorMsg = "Management name and email are required."
                                return@P360PrimaryButton
                            }
                            scope.launch {
                                isSubmitting = true
                                errorMsg = null
                                val req = CreateCollegeRequest(
                                    name = name.trim(),
                                    code = code.trim().uppercase(),
                                    institutionType = instType,
                                    affiliatedUniversity = university.trim().ifBlank { null },
                                    officialEmail = officialEmail.trim().ifBlank { mgmtEmail.trim() },
                                    contactNumber = contactNumber.trim().ifBlank { null },
                                    address = address.trim().ifBlank { null },
                                    district = district.trim().ifBlank { null },
                                    city = district.trim().ifBlank { null },
                                    state = state.trim().ifBlank { null },
                                    adminName = mgmtName.trim(),
                                    adminEmail = mgmtEmail.trim(),
                                    adminPhone = mgmtPhone.trim().ifBlank { null },
                                    departments = selectedDepts.toList()
                                )
                                when (val res = safeApiCall { api.createCollege(req) }) {
                                    is UiResult.Success -> {
                                        safeApiCall { api.completeCollegeSetup(res.data.id) }
                                        showConfirmation = true
                                    }
                                    is UiResult.Error -> errorMsg = res.message
                                    UiResult.Loading -> Unit
                                }
                                isSubmitting = false
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun SuperAdminSubscriptionsScreen(api: Professor360Api) {
    var tab by remember { mutableIntStateOf(0) }
    var plansState by remember { mutableStateOf<UiResult<List<SubscriptionPlanDto>>>(UiResult.Loading) }
    var subsState by remember { mutableStateOf<UiResult<List<SubscriptionDto>>>(UiResult.Loading) }
    var paymentsState by remember { mutableStateOf<UiResult<List<PaymentDto>>>(UiResult.Loading) }
    var editingPlan by remember { mutableStateOf<SubscriptionPlanDto?>(null) }
    var showCreatePlan by remember { mutableStateOf(false) }
    var selectedSubDetail by remember { mutableStateOf<SubscriptionDto?>(null) }
    val scope = rememberCoroutineScope()

    fun load() {
        scope.launch {
            plansState = UiResult.Loading
            subsState = UiResult.Loading
            paymentsState = UiResult.Loading
            plansState = safeApiCall { api.getPlatformPlans() }
            subsState = when (val r = safeApiCall { api.getAllSubscriptions() }) {
                is UiResult.Success -> UiResult.Success(r.data.results)
                is UiResult.Error -> r
                UiResult.Loading -> UiResult.Loading
            }
            paymentsState = safeApiCall { api.getPayments() }
        }
    }

    LaunchedEffect(Unit) { load() }

    if (showCreatePlan || editingPlan != null) {
        PlanEditorDialog(
            api = api,
            existing = editingPlan,
            onDismiss = {
                showCreatePlan = false
                editingPlan = null
            },
            onSaved = {
                showCreatePlan = false
                editingPlan = null
                load()
            }
        )
    }

    selectedSubDetail?.let { detailSub ->
        val effectiveExpiry = detailSub.expiresAt ?: detailSub.endDate
        val planLabel = detailSub.planName ?: detailSub.plan?.name ?: detailSub.planCode ?: "Plan"
        val priceText = detailSub.plan?.let { p ->
            (p.annualPrice ?: p.monthlyPrice ?: p.price)?.let { amt ->
                "${p.currency} $amt / ${p.billingCycle ?: "term"}"
            }
        }
        AlertDialog(
            onDismissRequest = { selectedSubDetail = null },
            title = { Text(detailSub.collegeName ?: "Institution Subscription") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SubscriptionDetailRow("Active Plan", planLabel)
                    if (!detailSub.planCode.isNullOrBlank()) {
                        SubscriptionDetailRow("Plan Code", detailSub.planCode)
                    }
                    SubscriptionDetailRow("Validity Left", formatValidityRemaining(effectiveExpiry))
                    SubscriptionDetailRow("Status", detailSub.status + if (detailSub.isTrial) " (Trial)" else "")
                    SubscriptionDetailRow("Start Date", detailSub.startDate?.take(10) ?: "—")
                    SubscriptionDetailRow("Valid Until", effectiveExpiry?.take(10) ?: "—")
                    SubscriptionDetailRow("Renewal", if (detailSub.autoRenew) "Auto-Renew ON" else "Manual Renewal")
                    if (priceText != null) {
                        SubscriptionDetailRow("Plan Price", priceText)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedSubDetail = null }) { Text("Close") }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            P360TopBar(
                title = "Plans & Subscriptions",
                actions = {
                    if (tab == 1) {
                        IconButton(onClick = { showCreatePlan = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Create Plan")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Subscriptions") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Plans") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Payments") })
            }
            when (tab) {
                0 -> when (val s = subsState) {
                    is UiResult.Loading -> LoadingStateView("Loading subscriptions...")
                    is UiResult.Error -> ErrorStateView(s.message, s.isOffline, onRetry = { load() })
                    is UiResult.Success -> if (s.data.isEmpty()) {
                        EmptyStateView("No subscriptions", "Subscriptions will appear once institutions activate plans.")
                    } else {
                        LazyColumn(contentPadding = PaddingValues(P360Spacing.lg), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(s.data, key = { it.id }) { sub ->
                                val effectiveExpiry = sub.expiresAt ?: sub.endDate
                                val validityText = formatValidityRemaining(effectiveExpiry)
                                P360Card(onClick = { selectedSubDetail = sub }) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(sub.collegeName ?: "Institution", style = MaterialTheme.typography.titleSmall)
                                            Text(sub.planName ?: sub.plan?.name ?: sub.planCode ?: "Plan", style = MaterialTheme.typography.bodySmall)
                                        }
                                        SubscriptionStatusBadge(sub.status)
                                    }
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                                        Text("$validityText (${effectiveExpiry?.take(10) ?: "—"})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                                        Text(if (sub.autoRenew) "Auto-Renew: ON" else "Manual Renewal", style = MaterialTheme.typography.labelSmall, color = TealSecondary)
                                    }
                                    Text("Tap to view subscription details", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                                }
                            }
                        }
                    }
                }
                1 -> when (val p = plansState) {
                    is UiResult.Loading -> LoadingStateView("Loading plans...")
                    is UiResult.Error -> ErrorStateView(p.message, p.isOffline, onRetry = { load() })
                    is UiResult.Success -> if (p.data.isEmpty()) {
                        EmptyStateView("No subscription plans", "Create a subscription plan.", actionLabel = "Create Plan", onAction = { showCreatePlan = true })
                    } else {
                        LazyColumn(contentPadding = PaddingValues(P360Spacing.lg), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            item {
                                P360PrimaryButton(text = "Create Subscription Plan", icon = Icons.Rounded.Add, onClick = { showCreatePlan = true })
                            }
                            items(p.data, key = { it.id.ifBlank { it.code } }) { plan ->
                                P360Card(onClick = { editingPlan = plan }) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text(plan.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                        Text("Edit", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    }
                                    val priceVal = plan.annualPrice ?: plan.monthlyPrice ?: plan.price
                                    Text(
                                        text = if (priceVal != null) "${plan.currency} $priceVal / ${plan.billingCycle ?: "term"}" else "Configured on backend",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (!plan.description.isNullOrBlank()) {
                                        Text(plan.description, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                else -> when (val pay = paymentsState) {
                    is UiResult.Loading -> LoadingStateView("Loading platform payment history...")
                    is UiResult.Error -> ErrorStateView(pay.message, pay.isOffline, onRetry = { load() })
                    is UiResult.Success -> if (pay.data.isEmpty()) {
                        EmptyStateView("No payments yet", "Institutional subscription payments will appear here.")
                    } else {
                        LazyColumn(contentPadding = PaddingValues(P360Spacing.lg), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(pay.data, key = { it.id }) { item ->
                                P360Card {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text(item.planName ?: "Institutional Subscription", style = MaterialTheme.typography.titleSmall)
                                        Text("${item.currency} ${item.amount}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    }
                                    Text("Status: ${item.status} • ${item.paidAt?.take(10) ?: item.createdAt?.take(10) ?: ""}", style = MaterialTheme.typography.bodySmall)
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
private fun PlanEditorDialog(
    api: Professor360Api,
    existing: SubscriptionPlanDto?,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var code by remember { mutableStateOf(existing?.code ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var annualPrice by remember { mutableStateOf(existing?.annualPrice?.toString() ?: "") }
    var durationDays by remember { mutableStateOf((existing?.durationDays ?: 365).toString()) }
    var saving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Create Subscription Plan" else "Edit Plan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                P360TextField(value = name, onValueChange = { name = it }, label = "Plan Name")
                P360TextField(value = code, onValueChange = { code = it }, label = "Plan Code")
                P360TextField(value = annualPrice, onValueChange = { annualPrice = it }, label = "Annual Price (Optional)")
                P360TextField(value = durationDays, onValueChange = { durationDays = it }, label = "Validity (Days)")
                P360TextField(value = description, onValueChange = { description = it }, label = "Description", singleLine = false)
                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg!!, color = ErrorRose, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            P360PrimaryButton(
                text = "Save",
                enabled = !saving,
                isLoading = saving,
                onClick = {
                    if (name.isBlank() || code.isBlank()) {
                        errorMsg = "Name and Code are required."
                        return@P360PrimaryButton
                    }
                    scope.launch {
                        saving = true
                        val req = CreatePlanRequest(
                            name = name.trim(),
                            code = code.trim().uppercase(),
                            description = description.trim(),
                            annualPrice = annualPrice.toDoubleOrNull(),
                            durationDays = durationDays.toIntOrNull() ?: 365
                        )
                        val res = safeApiCall {
                            if (existing == null) api.createPlan(req)
                            else api.updatePlan(existing.id, req)
                        }
                        when (res) {
                            is UiResult.Success -> onSaved()
                            is UiResult.Error -> errorMsg = res.message
                            UiResult.Loading -> Unit
                        }
                        saving = false
                    }
                },
                modifier = Modifier.widthIn(min = 100.dp)
            )
        },
        dismissButton = {
            P360OutlinedButton(
                text = "Cancel",
                onClick = onDismiss,
                modifier = Modifier.widthIn(min = 90.dp)
            )
        }
    )
}

@Composable
fun PlatformSettingsScreen(
    api: Professor360Api,
    onBack: () -> Unit
) {
    var health by remember { mutableStateOf<SystemHealthDto?>(null) }
    var maintenance by remember { mutableStateOf(MaintenanceModeDto()) }
    var reason by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        val h = safeApiCall { api.getSystemHealth() }
        if (h is UiResult.Success) health = h.data
        val m = safeApiCall { api.getMaintenanceMode() }
        if (m is UiResult.Success) {
            maintenance = m.data
            reason = m.data.reason
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { P360TopBar(title = "Platform Settings", subtitle = "Health & Maintenance", onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(P360Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            P360Card {
                Text("System Health", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text("Status: ${health?.status ?: "Unknown"}", style = MaterialTheme.typography.bodyMedium, color = SuccessGreen)
                if (!health?.database.isNullOrBlank()) {
                    Text("Database: ${health!!.database}", style = MaterialTheme.typography.bodySmall)
                }
            }
            P360Card {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Maintenance Mode", style = MaterialTheme.typography.titleMedium)
                    MdbJellySwitch(
                        checked = maintenance.isEnabled,
                        onCheckedChange = { enabled ->
                            maintenance = maintenance.copy(isEnabled = enabled)
                        }
                    )
                }
                Spacer(Modifier.height(8.dp))
                P360TextField(value = reason, onValueChange = { reason = it }, label = "Maintenance Notice")
                if (!feedback.isNullOrBlank()) {
                    Text(feedback!!, style = MaterialTheme.typography.bodySmall, color = TealSecondary, modifier = Modifier.padding(top = 6.dp))
                }
                Spacer(Modifier.height(10.dp))
                P360PrimaryButton(
                    text = "Save Platform Settings",
                    isLoading = saving,
                    onClick = {
                        scope.launch {
                            saving = true
                            val res = safeApiCall {
                                api.setMaintenanceMode(SetMaintenanceRequest(maintenance.isEnabled, reason.ifBlank { "Scheduled maintenance" }))
                            }
                            feedback = when (res) {
                                is UiResult.Success -> "Maintenance settings updated."
                                is UiResult.Error -> res.message
                                UiResult.Loading -> null
                            }
                            saving = false
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun SuperAdminSupportScreen(
    api: Professor360Api,
    onBack: () -> Unit
) {
    var state by remember { mutableStateOf<UiResult<List<SupportTicketDto>>>(UiResult.Loading) }
    val scope = rememberCoroutineScope()

    fun load() {
        scope.launch {
            state = UiResult.Loading
            state = when (val r = safeApiCall { api.getTickets() }) {
                is UiResult.Success -> UiResult.Success(r.data.results)
                is UiResult.Error -> r
                UiResult.Loading -> UiResult.Loading
            }
        }
    }

    LaunchedEffect(Unit) { load() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { P360TopBar(title = "Technical Support", subtitle = "Platform Tickets", onBack = onBack) }
    ) { padding ->
        when (val s = state) {
            is UiResult.Loading -> LoadingStateView("Loading support tickets...", Modifier.padding(padding))
            is UiResult.Error -> ErrorStateView(s.message, s.isOffline, onRetry = { load() }, modifier = Modifier.padding(padding))
            is UiResult.Success -> if (s.data.isEmpty()) {
                EmptyStateView("No open tickets", "All institutional support requests are resolved.", Icons.Rounded.SupportAgent, modifier = Modifier.padding(padding))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(P360Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(s.data, key = { it.id }) { t ->
                        P360Card {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(t.subject, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Text(t.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            Text("${t.category} • Priority: ${t.priority}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(t.description, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                P360OutlinedButton(
                                    text = "Resolve",
                                    onClick = { scope.launch { safeApiCall { api.resolveTicket(t.id) }; load() } },
                                    modifier = Modifier.weight(1f)
                                )
                                P360OutlinedButton(
                                    text = "Close",
                                    tint = ErrorRose,
                                    onClick = { scope.launch { safeApiCall { api.closeTicket(t.id) }; load() } },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
