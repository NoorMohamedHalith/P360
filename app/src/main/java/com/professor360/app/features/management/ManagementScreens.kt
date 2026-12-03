package com.professor360.app.features.management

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

/**
 * Stage 1 of Management First-Time Login Workflow:
 * Display plans from backend (never hardcoded prices), checkout summary, payment status.
 */
@Composable
fun ManagementSubscriptionGateScreen(
    api: Professor360Api,
    currentSubscription: SubscriptionDto?,
    onSubscriptionActivated: (SubscriptionDto?) -> Unit,
    onLogoutClick: () -> Unit
) {
    var plansState by remember { mutableStateOf<UiResult<List<SubscriptionPlanDto>>>(UiResult.Loading) }
    var selectedPlan by remember { mutableStateOf<SubscriptionPlanDto?>(null) }
    var checkoutStatus by remember { mutableStateOf<String?>(null) } // null, PROCESSING, SUCCESS, FAILED, PENDING
    var statusMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun loadPlans() {
        scope.launch {
            plansState = UiResult.Loading
            plansState = safeApiCall { api.getBillingPlans() }
        }
    }

    LaunchedEffect(Unit) { loadPlans() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            P360TopBar(
                title = "Activate Subscription",
                subtitle = "Step 1 of 2 • Institutional Setup",
                actions = {
                    TextButton(onClick = onLogoutClick) { Text("Log Out") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(P360Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            P360Card(containerColor = WarningAmberSoft, borderColor = WarningAmberBorder) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = WarningAmber)
                    Column {
                        Text("Institution Subscription Required", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Select an institutional plan to unlock IQAC setup and department workflows. Individual faculty are never charged separately.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (currentSubscription != null) {
                P360Card {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Current Status", style = MaterialTheme.typography.titleSmall)
                        SubscriptionStatusBadge(currentSubscription.status)
                    }
                }
            }

            when (val s = plansState) {
                is UiResult.Loading -> LoadingStateView("Loading available subscription plans...")
                is UiResult.Error -> ErrorStateView(s.message, s.isOffline, onRetry = { loadPlans() })
                is UiResult.Success -> {
                    if (s.data.isEmpty()) {
                        EmptyStateView("No plans available", "Please contact Professor360 platform support.")
                    } else {
                        s.data.forEach { plan ->
                            val isSelected = selectedPlan?.id == plan.id
                            P360Card(
                                onClick = { selectedPlan = plan },
                                borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface
                            ) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(plan.name, style = MaterialTheme.typography.titleMedium)
                                    RadioButton(selected = isSelected, onClick = { selectedPlan = plan })
                                }
                                val displayPrice = plan.annualPrice ?: plan.monthlyPrice ?: plan.price
                                Text(
                                    text = if (displayPrice != null) "${plan.currency} $displayPrice" else "Contact sales / configured pricing",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (plan.durationDays != null) {
                                    Text("Validity: ${plan.durationDays} days", style = MaterialTheme.typography.bodySmall)
                                }
                                if (plan.features.isNotEmpty()) {
                                    Spacer(Modifier.height(6.dp))
                                    plan.features.forEach { feat ->
                                        Text("✓ $feat", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }

                        if (selectedPlan != null) {
                            P360Card {
                                Text("Checkout Summary", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(6.dp))
                                Text("Selected Plan: ${selectedPlan!!.name}", style = MaterialTheme.typography.bodyMedium)
                                Text("Payment Gateway: Razorpay (deferred in QA)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (!statusMessage.isNullOrBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        statusMessage!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (checkoutStatus == "FAILED") ErrorRose else SuccessGreen
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                P360PrimaryButton(
                                    text = "Proceed to Payment",
                                    isLoading = checkoutStatus == "PROCESSING",
                                    onClick = {
                                        scope.launch {
                                            checkoutStatus = "PROCESSING"
                                            when (val res = safeApiCall { api.createCheckout(CheckoutRequest(selectedPlan!!.id)) }) {
                                                is UiResult.Success -> {
                                                    val st = res.data.status.uppercase()
                                                    checkoutStatus = st
                                                    statusMessage = res.data.message ?: "Checkout status: $st"
                                                    if (st == "ACTIVE" || st == "SUCCESS" || st == "COMPLETED") {
                                                        val sub = (safeApiCall { api.getCurrentSubscription() } as? UiResult.Success)?.data
                                                        onSubscriptionActivated(sub)
                                                    }
                                                }
                                                is UiResult.Error -> {
                                                    checkoutStatus = "FAILED"
                                                    statusMessage = res.message
                                                }
                                                UiResult.Loading -> Unit
                                            }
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

/**
 * Stage 2 of Management First-Time Login Workflow:
 * Create exactly ONE IQAC Coordinator account. Disappears permanently once created.
 */
@Composable
fun OneTimeIqacSetupScreen(
    api: Professor360Api,
    onIqacCreated: () -> Unit,
    onLogoutClick: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var employeeId by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var designation by remember { mutableStateOf("IQAC Coordinator") }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showSuccess by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    if (showSuccess) {
        SuccessConfirmationDialog(
            title = "IQAC Coordinator Created",
            message = "Your institution's IQAC Coordinator account is ready. This setup screen will no longer appear.",
            onDismiss = {
                showSuccess = false
                onIqacCreated()
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            P360TopBar(
                title = "Create IQAC Coordinator",
                subtitle = "One-Time Institutional Setup",
                actions = { TextButton(onClick = onLogoutClick) { Text("Log Out") } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(P360Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            P360Card(containerColor = MaterialTheme.colorScheme.primaryContainer, borderColor = IndigoAccent.copy(alpha = 0.25f)) {
                Text(
                    "Management creates exactly one IQAC Coordinator account. After creation, the IQAC Coordinator manages HOD, Department In-charge, and Faculty accounts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            P360Card {
                P360TextField(value = name, onValueChange = { name = it }, label = "Coordinator Name")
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
                Spacer(Modifier.height(16.dp))
                P360PrimaryButton(
                    text = "Create IQAC Coordinator",
                    isLoading = isSubmitting,
                    onClick = {
                        if (name.isBlank() || employeeId.isBlank() || email.isBlank() || mobile.isBlank()) {
                            errorMsg = "All fields are required."
                            return@P360PrimaryButton
                        }
                        scope.launch {
                            isSubmitting = true
                            errorMsg = null
                            val res = safeApiCall {
                                api.inviteUser(
                                    CreateInvitationRequest(
                                        email = email.trim(),
                                        role = "IQAC",
                                        fullName = name.trim(),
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
                            isSubmitting = false
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun ManagementDashboardScreen(
    api: Professor360Api,
    unreadCount: Int,
    onNotificationsClick: () -> Unit,
    onProfileClick: () -> Unit,
    onOpenDepartments: () -> Unit,
    onOpenBilling: () -> Unit,
    onOpenReports: () -> Unit
) {
    var analytics by remember { mutableStateOf<ExecutiveAnalyticsDto?>(null) }
    var deptPerf by remember { mutableStateOf<List<DepartmentOverviewDto>>(emptyList()) }
    var subscription by remember { mutableStateOf<SubscriptionDto?>(null) }
    var state by remember { mutableStateOf<UiResult<Unit>>(UiResult.Loading) }
    val scope = rememberCoroutineScope()

    fun load() {
        scope.launch {
            state = UiResult.Loading
            val execRes = safeApiCall { api.getExecutiveAnalytics() }
            val deptRes = safeApiCall { api.getDepartmentComparison() }
            val subRes = safeApiCall { api.getCurrentSubscription() }

            if (execRes is UiResult.Success) analytics = execRes.data
            if (deptRes is UiResult.Success) deptPerf = deptRes.data
            if (subRes is UiResult.Success) subscription = subRes.data

            state = if (execRes is UiResult.Error && execRes.isOffline) execRes else UiResult.Success(Unit)
        }
    }

    LaunchedEffect(Unit) { load() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            P360TopBar(
                title = "Management Overview",
                subtitle = "Institutional Monitoring",
                unreadCount = unreadCount,
                onNotificationsClick = onNotificationsClick,
                onProfileClick = onProfileClick
            )
        }
    ) { padding ->
        when (val s = state) {
            is UiResult.Loading -> LoadingStateView("Loading institutional overview...", Modifier.padding(padding))
            is UiResult.Error -> ErrorStateView(s.message, s.isOffline, onRetry = { load() }, modifier = Modifier.padding(padding))
            is UiResult.Success -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(P360Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        P360Card(onClick = onOpenBilling) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column {
                                    Text("Institutional Subscription", style = MaterialTheme.typography.titleSmall)
                                    Text(subscription?.planName ?: "Active Institutional Plan", style = MaterialTheme.typography.bodySmall)
                                }
                                SubscriptionStatusBadge(subscription?.status ?: "ACTIVE")
                            }
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiSummaryCard(
                                title = "Departments",
                                value = (analytics?.totalDepartments ?: deptPerf.size).toString(),
                                icon = Icons.Rounded.Apartment,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenDepartments
                            )
                            KpiSummaryCard(
                                title = "Total Faculty",
                                value = (analytics?.totalFaculty ?: 0).toString(),
                                icon = Icons.Rounded.Groups,
                                tint = TealSecondary,
                                containerTint = TealSoft,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiSummaryCard(
                                title = "Verified Activities",
                                value = (analytics?.verifiedActivities ?: 0).toString(),
                                icon = Icons.Rounded.Verified,
                                tint = SuccessGreen,
                                containerTint = SuccessGreenSoft,
                                modifier = Modifier.weight(1f)
                            )
                            KpiSummaryCard(
                                title = "Pending Approvals",
                                value = (analytics?.pendingActivities ?: 0).toString(),
                                icon = Icons.Rounded.PendingActions,
                                tint = WarningAmber,
                                containerTint = WarningAmberSoft,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        P360OutlinedButton(
                            text = "View Institutional & IQAC Reports",
                            icon = Icons.Rounded.Assessment,
                            onClick = onOpenReports
                        )
                    }

                    item {
                        Text("Department Performance", style = MaterialTheme.typography.titleMedium)
                    }

                    if (deptPerf.isEmpty()) {
                        item {
                            EmptyStateView("No department performance data", "Metrics will populate as faculty activities are verified.")
                        }
                    } else {
                        items(deptPerf, key = { it.id.ifBlank { it.code } }) { dept ->
                            P360Card {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("${dept.name} (${dept.code})", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    Text("${dept.approvedCount}/${dept.totalSubmissions} Approved", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                                }
                                Spacer(Modifier.height(6.dp))
                                val ratio = if (dept.totalSubmissions > 0) dept.approvedCount.toFloat() / dept.totalSubmissions else 0f
                                LinearProgressIndicator(progress = { ratio }, modifier = Modifier.fillMaxWidth())
                                Text("Faculty: ${dept.facultyCount} • Pending: ${dept.pendingCount}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ManagementBillingScreen(api: Professor360Api) {
    var sub by remember { mutableStateOf<SubscriptionDto?>(null) }
    var payments by remember { mutableStateOf<List<PaymentDto>>(emptyList()) }
    var invoices by remember { mutableStateOf<List<InvoiceDto>>(emptyList()) }
    var state by remember { mutableStateOf<UiResult<Unit>>(UiResult.Loading) }
    var tab by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    fun load() {
        scope.launch {
            state = UiResult.Loading
            val sRes = safeApiCall { api.getCurrentSubscription() }
            val pRes = safeApiCall { api.getPayments() }
            val iRes = safeApiCall { api.getInvoices() }
            if (sRes is UiResult.Success) sub = sRes.data
            if (pRes is UiResult.Success) payments = pRes.data
            if (iRes is UiResult.Success) invoices = iRes.data
            state = if (sRes is UiResult.Error && sRes.isOffline) sRes else UiResult.Success(Unit)
        }
    }

    LaunchedEffect(Unit) { load() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { P360TopBar(title = "Subscription & Billing") }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Subscription") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Payments") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Invoices") })
            }
            when (val st = state) {
                is UiResult.Loading -> LoadingStateView("Loading billing details...")
                is UiResult.Error -> ErrorStateView(st.message, st.isOffline, onRetry = { load() })
                is UiResult.Success -> when (tab) {
                    0 -> Column(modifier = Modifier.padding(P360Spacing.lg), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        P360Card {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(sub?.planName ?: "Current Plan", style = MaterialTheme.typography.titleMedium)
                                SubscriptionStatusBadge(sub?.status)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("Start Date: ${sub?.startDate?.take(10) ?: "—"}", style = MaterialTheme.typography.bodySmall)
                            Text("Expires At: ${sub?.expiresAt?.take(10) ?: "—"}", style = MaterialTheme.typography.bodySmall)
                            Text("Auto Renew: ${if (sub?.autoRenew == true) "Enabled" else "Disabled"}", style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(12.dp))
                            P360OutlinedButton(
                                text = "Renew / Reactivate Subscription",
                                icon = Icons.Rounded.Autorenew,
                                onClick = {
                                    scope.launch {
                                        safeApiCall { api.reactivateSubscription() }
                                        load()
                                    }
                                }
                            )
                        }
                    }
                    1 -> if (payments.isEmpty()) {
                        EmptyStateView("No payment history", "Completed institutional payments will appear here.")
                    } else {
                        LazyColumn(contentPadding = PaddingValues(P360Spacing.lg), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(payments, key = { it.id }) { pay ->
                                P360Card {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text(pay.planName ?: "Subscription Payment", style = MaterialTheme.typography.titleSmall)
                                        Text("${pay.currency} ${pay.amount}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    }
                                    Text("Status: ${pay.status} • ${pay.paidAt?.take(10) ?: pay.createdAt?.take(10) ?: ""}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    else -> if (invoices.isEmpty()) {
                        EmptyStateView("No invoices available", "Receipts are generated after payment confirmation.")
                    } else {
                        LazyColumn(contentPadding = PaddingValues(P360Spacing.lg), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(invoices, key = { it.id }) { inv ->
                                P360Card {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text("Invoice #${inv.invoiceNumber}", style = MaterialTheme.typography.titleSmall)
                                        Text("${inv.currency} ${inv.amount}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Text("Status: ${inv.status} • Issued: ${inv.issuedAt?.take(10) ?: "—"}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
