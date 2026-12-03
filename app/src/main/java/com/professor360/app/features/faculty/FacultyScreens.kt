package com.professor360.app.features.faculty

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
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
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

@Composable
fun FacultyDashboardScreen(
    api: Professor360Api,
    user: UserDto,
    unreadCount: Int,
    onNotificationsClick: () -> Unit,
    onProfileClick: () -> Unit,
    onQuickAddActivity: () -> Unit,
    onOpenActivities: (String) -> Unit,
    onOpenActivityDetail: (ActivityDto) -> Unit,
    onOpenReports: () -> Unit
) {
    var activitiesState by remember { mutableStateOf<UiResult<List<ActivityDto>>>(UiResult.Loading) }
    val scope = rememberCoroutineScope()

    fun load() {
        scope.launch {
            activitiesState = UiResult.Loading
            activitiesState = when (val res = safeApiCall { api.getActivities() }) {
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
                title = "Faculty Home",
                subtitle = user.departmentName ?: user.collegeName ?: user.resolvedName,
                unreadCount = unreadCount,
                onNotificationsClick = onNotificationsClick,
                onProfileClick = onProfileClick
            )
        }
    ) { padding ->
        when (val s = activitiesState) {
            is UiResult.Loading -> LoadingStateView("Loading your academic summary...", Modifier.padding(padding))
            is UiResult.Error -> ErrorStateView(s.message, s.isOffline, onRetry = { load() }, modifier = Modifier.padding(padding))
            is UiResult.Success -> {
                val list = s.data
                val drafts = list.count { AcademicStatus.fromApi(it.status) == AcademicStatus.DRAFT }
                val approved = list.count { it.isVerified || AcademicStatus.fromApi(it.status).isApproved }
                val corrections = list.count { AcademicStatus.fromApi(it.status).isCorrectionRequired }
                val pending = list.count {
                    val st = AcademicStatus.fromApi(it.status)
                    !st.isApproved && !st.isCorrectionRequired && st != AcademicStatus.DRAFT
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(P360Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        P360PrimaryButton(
                            text = "Add Academic Activity",
                            icon = Icons.Rounded.AddCircleOutline,
                            onClick = onQuickAddActivity
                        )
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiSummaryCard(
                                title = "Total Activities",
                                value = list.size.toString(),
                                icon = Icons.Rounded.FolderCopy,
                                modifier = Modifier.weight(1f),
                                onClick = { onOpenActivities("ALL") }
                            )
                            KpiSummaryCard(
                                title = "Approved",
                                value = approved.toString(),
                                icon = Icons.Rounded.Verified,
                                tint = SuccessGreen,
                                containerTint = SuccessGreenSoft,
                                modifier = Modifier.weight(1f),
                                onClick = { onOpenActivities("APPROVED") }
                            )
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiSummaryCard(
                                title = "Pending Review",
                                value = pending.toString(),
                                icon = Icons.Rounded.PendingActions,
                                tint = WarningAmber,
                                containerTint = WarningAmberSoft,
                                modifier = Modifier.weight(1f),
                                onClick = { onOpenActivities("PENDING") }
                            )
                            KpiSummaryCard(
                                title = "Correction Required",
                                value = corrections.toString(),
                                icon = Icons.Rounded.ErrorOutline,
                                tint = ErrorRose,
                                containerTint = ErrorRoseSoft,
                                modifier = Modifier.weight(1f),
                                onClick = { onOpenActivities("CORRECTION") }
                            )
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiSummaryCard(
                                title = "Drafts",
                                value = drafts.toString(),
                                icon = Icons.Rounded.EditNote,
                                modifier = Modifier.weight(1f),
                                onClick = { onOpenActivities("DRAFT") }
                            )
                            P360Card(modifier = Modifier.weight(1f), onClick = onOpenReports) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Rounded.Assessment, contentDescription = null, tint = TealSecondary)
                                    Text("Personal Reports", style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Recent Activities", style = MaterialTheme.typography.titleMedium)
                            P360OutlinedButton(
                                text = "View All",
                                onClick = { onOpenActivities("ALL") },
                                modifier = Modifier.widthIn(min = 96.dp)
                            )
                        }
                    }

                    if (list.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "No academic activities yet",
                                description = "Tap 'Add Academic Activity' to record FDPs, publications, workshops, or certifications.",
                                icon = Icons.Rounded.PostAdd,
                                actionLabel = "Add Activity",
                                onAction = onQuickAddActivity
                            )
                        }
                    } else {
                        items(list.take(6), key = { it.id }) { act ->
                            ActivityCardItem(act = act, onClick = { onOpenActivityDetail(act) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MyActivitiesScreen(
    api: Professor360Api,
    initialFilter: String = "ALL",
    onAddClick: () -> Unit,
    onOpenDetail: (ActivityDto) -> Unit
) {
    var state by remember { mutableStateOf<UiResult<List<ActivityDto>>>(UiResult.Loading) }
    var filter by remember { mutableStateOf(initialFilter) }
    var search by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    fun load() {
        scope.launch {
            state = UiResult.Loading
            state = when (val res = safeApiCall { api.getActivities() }) {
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
                title = "My Academic Activities",
                actions = {
                    IconButton(onClick = onAddClick) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add Activity")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = P360Spacing.lg)) {
            MdbSearchBar(
                value = search,
                onValueChange = { search = it },
                placeholder = "Search activities...",
                modifier = Modifier.padding(top = 10.dp)
            )
            val allList = (state as? UiResult.Success)?.data.orEmpty()
            val pendingCount = allList.count {
                val st = AcademicStatus.fromApi(it.status)
                !it.isVerified && !st.isApproved && !st.isCorrectionRequired && st != AcademicStatus.DRAFT
            }
            val approvedCount = allList.count { it.isVerified || AcademicStatus.fromApi(it.status).isApproved }
            val correctionCount = allList.count { AcademicStatus.fromApi(it.status).isCorrectionRequired }
            val draftCount = allList.count { AcademicStatus.fromApi(it.status) == AcademicStatus.DRAFT }

            MdbFilterChips(
                items = listOf(
                    MdbFilterChipItem("ALL", "All", count = allList.size.takeIf { state is UiResult.Success }),
                    MdbFilterChipItem("PENDING", "Pending", count = pendingCount.takeIf { state is UiResult.Success }, dotColor = WarningAmberBorder),
                    MdbFilterChipItem("APPROVED", "Approved", count = approvedCount.takeIf { state is UiResult.Success }, dotColor = SuccessGreen),
                    MdbFilterChipItem("CORRECTION", "Correction", count = correctionCount.takeIf { state is UiResult.Success }, dotColor = ErrorRose),
                    MdbFilterChipItem("DRAFT", "Draft", count = draftCount.takeIf { state is UiResult.Success })
                ),
                selectedValue = filter,
                onSelect = { filter = it },
                modifier = Modifier.padding(vertical = 10.dp)
            )

            when (val s = state) {
                is UiResult.Loading -> LoadingStateView("Loading activities...")
                is UiResult.Error -> ErrorStateView(s.message, s.isOffline, onRetry = { load() })
                is UiResult.Success -> {
                    val filtered = s.data.filter { act ->
                        val st = AcademicStatus.fromApi(act.status)
                        val matchStatus = when (filter) {
                            "APPROVED" -> act.isVerified || st.isApproved
                            "CORRECTION" -> st.isCorrectionRequired
                            "DRAFT" -> st == AcademicStatus.DRAFT
                            "PENDING" -> !act.isVerified && !st.isApproved && !st.isCorrectionRequired && st != AcademicStatus.DRAFT
                            else -> true
                        }
                        val matchSearch = search.isBlank() || act.title.contains(search, true) || act.activityType.contains(search, true)
                        matchStatus && matchSearch
                    }
                    if (filtered.isEmpty()) {
                        EmptyStateView("No matching activities", "Add a new activity or adjust your status filter.", actionLabel = "Add Activity", onAction = onAddClick)
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                            items(filtered, key = { it.id }) { act ->
                                ActivityCardItem(act = act, onClick = { onOpenDetail(act) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityCardItem(act: ActivityDto, onClick: () -> Unit) {
    P360Card(onClick = onClick) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(act.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("${act.activityType} • ${act.organizer ?: "Organizer"}", style = MaterialTheme.typography.bodySmall)
                if (!act.startDate.isNullOrBlank()) {
                    Text("Date: ${act.startDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.width(8.dp))
            AcademicStatusBadge(if (act.isVerified) "IQAC_VERIFIED" else act.status)
        }
        if (!act.correctionComment.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Surface(color = ErrorRoseSoft, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                Text("Correction: ${act.correctionComment}", style = MaterialTheme.typography.bodySmall, color = ErrorRose, modifier = Modifier.padding(8.dp))
            }
        }
    }
}

@Composable
fun AddEditActivityScreen(
    api: Professor360Api,
    existingActivity: ActivityDto? = null,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedCategory by remember {
        mutableStateOf(
            ActivityCategoryOption.entries.firstOrNull { it.code == existingActivity?.activityType }
                ?: ActivityCategoryOption.FDP
        )
    }
    var title by remember { mutableStateOf(existingActivity?.title ?: "") }
    var organizer by remember { mutableStateOf(existingActivity?.organizer ?: "") }
    var venue by remember { mutableStateOf(existingActivity?.venue ?: "") }
    var startDate by remember { mutableStateOf(existingActivity?.startDate ?: "") }
    var endDate by remember { mutableStateOf(existingActivity?.endDate ?: "") }
    var participationType by remember { mutableStateOf(existingActivity?.participationType ?: "Participant") }
    var certificateNumber by remember { mutableStateOf(existingActivity?.certificateNumber ?: "") }
    var description by remember { mutableStateOf(existingActivity?.description ?: "") }
    var isOnline by remember { mutableStateOf(existingActivity?.isOnline ?: false) }

    var attachment by remember { mutableStateOf(EvidenceAttachmentState()) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var submitting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showSuccess by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val meta = readUriMeta(context, uri)
            val maxBytes = 10L * 1024L * 1024L
            attachment = if (meta.second > maxBytes) {
                EvidenceAttachmentState(
                    uri = null,
                    fileName = meta.first,
                    fileSizeBytes = meta.second,
                    mimeType = meta.third,
                    uploadError = "File exceeds 10 MB limit. Please select a smaller PDF or image."
                )
            } else {
                EvidenceAttachmentState(
                    uri = uri,
                    fileName = meta.first,
                    fileSizeBytes = meta.second,
                    mimeType = meta.third
                )
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok && pendingCameraUri != null) {
            val meta = readUriMeta(context, pendingCameraUri!!)
            attachment = EvidenceAttachmentState(
                uri = pendingCameraUri,
                fileName = meta.first.ifBlank { "certificate_photo.jpg" },
                fileSizeBytes = meta.second,
                mimeType = "image/jpeg"
            )
        }
    }

    if (showSuccess) {
        SuccessConfirmationDialog(
            title = if (existingActivity == null) "Activity Submitted" else "Activity Resubmitted",
            message = "Your academic activity '$title' has been saved and routed to the approval workflow.",
            onDismiss = {
                showSuccess = false
                onSaved()
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            P360TopBar(
                title = if (existingActivity == null) "Add Academic Activity" else "Edit & Resubmit",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(P360Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            P360Card {
                Text("Activity Category & Details", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                P360DropdownField(
                    label = "Activity Category",
                    selectedItem = selectedCategory,
                    items = ActivityCategoryOption.entries,
                    itemLabel = { it.label },
                    onItemSelected = { selectedCategory = it }
                )
                Spacer(Modifier.height(10.dp))
                P360TextField(value = title, onValueChange = { title = it }, label = "Activity Title")
                Spacer(Modifier.height(10.dp))
                P360TextField(value = organizer, onValueChange = { organizer = it }, label = "Organizing Institution / Publisher")
                Spacer(Modifier.height(10.dp))
                P360TextField(value = venue, onValueChange = { venue = it }, label = "Venue / ${selectedCategory.extraFieldHint}")
                Spacer(Modifier.height(10.dp))
                MdbDateRangeScheduleField(
                    startDate = startDate,
                    endDate = endDate,
                    onDatesChange = { s, e ->
                        startDate = s
                        endDate = e
                    }
                )
                Spacer(Modifier.height(10.dp))
                P360DropdownField(
                    label = "Participation Type",
                    selectedItem = participationType,
                    items = listOf("Participant", "Presenter", "Resource Person", "Organizer", "Author", "Principal Investigator"),
                    itemLabel = { it },
                    onItemSelected = { participationType = it }
                )
                Spacer(Modifier.height(10.dp))
                P360TextField(value = certificateNumber, onValueChange = { certificateNumber = it }, label = "Certificate / Reference Number")
                Spacer(Modifier.height(10.dp))
                P360TextField(value = description, onValueChange = { description = it }, label = "Description / Summary", singleLine = false)
                Spacer(Modifier.height(8.dp))
                MdbJellyCheckbox(
                    checked = isOnline,
                    onCheckedChange = { isOnline = it },
                    label = "Online / Virtual Mode",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            EvidenceUploadCard(
                state = attachment,
                onPickFile = { filePicker.launch(arrayOf("application/pdf", "image/*")) },
                onCaptureCamera = {
                    val camDir = File(context.cacheDir, "camera").apply { mkdirs() }
                    val photoFile = File(camDir, "evidence_${System.currentTimeMillis()}.jpg")
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
                    pendingCameraUri = uri
                    cameraLauncher.launch(uri)
                },
                onRetryUpload = { /* retried on submit */ },
                onRemove = { attachment = EvidenceAttachmentState() }
            )

            if (!errorMsg.isNullOrBlank()) {
                Text(errorMsg!!, color = ErrorRose, style = MaterialTheme.typography.bodySmall)
            }

            fun persistActivity(submitNow: Boolean) {
                if (title.isBlank()) {
                    errorMsg = "Activity Title is required."
                    return
                }
                scope.launch {
                    submitting = true
                    errorMsg = null
                    val req = CreateActivityRequest(
                        title = title.trim(),
                        activityType = selectedCategory.code,
                        organizer = organizer.trim().ifBlank { null },
                        venue = venue.trim().ifBlank { null },
                        startDate = startDate.trim().ifBlank { null },
                        endDate = endDate.trim().ifBlank { null },
                        participationType = participationType,
                        certificateNumber = certificateNumber.trim().ifBlank { null },
                        description = description.trim().ifBlank { null },
                        isOnline = isOnline
                    )
                    val saveRes = safeApiCall {
                        if (existingActivity == null) api.createActivity(req)
                        else api.updateActivity(existingActivity.id, req)
                    }
                    when (saveRes) {
                        is UiResult.Success -> {
                            val activityId = saveRes.data.id
                            val uri = attachment.uri
                            if (uri != null) {
                                attachment = attachment.copy(isUploading = true, uploadProgress = 0.5f, uploadError = null)
                                val uploadRes = uploadEvidenceUri(context, api, activityId, uri, attachment)
                                if (uploadRes is UiResult.Error) {
                                    attachment = attachment.copy(isUploading = false, uploadError = uploadRes.message)
                                    errorMsg = "Activity saved, but evidence upload failed: ${uploadRes.message}"
                                    submitting = false
                                    return@launch
                                }
                                attachment = attachment.copy(isUploading = false, uploadProgress = 1f, uploadedSuccess = true)
                            }
                            if (submitNow) {
                                safeApiCall { api.submitActivity(activityId) }
                            }
                            showSuccess = true
                        }
                        is UiResult.Error -> errorMsg = saveRes.message
                        UiResult.Loading -> Unit
                    }
                    submitting = false
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                P360OutlinedButton(
                    text = "Save Draft",
                    enabled = !submitting,
                    icon = Icons.Rounded.EditNote,
                    modifier = Modifier.weight(1f),
                    onClick = { persistActivity(submitNow = false) }
                )
                P360PrimaryButton(
                    text = if (existingActivity == null) "Submit" else "Resubmit",
                    isLoading = submitting,
                    icon = Icons.AutoMirrored.Rounded.Send,
                    modifier = Modifier.weight(1f),
                    onClick = { persistActivity(submitNow = true) }
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun ActivityDetailScreen(
    api: Professor360Api,
    activity: ActivityDto,
    onBack: () -> Unit,
    onEditAndResubmit: (ActivityDto) -> Unit
) {
    val status = AcademicStatus.fromApi(activity.status)
    var verification by remember { mutableStateOf<VerificationRecordDto?>(null) }

    LaunchedEffect(activity.id) {
        val vRes = safeApiCall { api.getVerifications() }
        if (vRes is UiResult.Success) {
            verification = vRes.data.results.firstOrNull { it.activityDetails?.id == activity.id }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { P360TopBar(title = "Submission Details", onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(P360Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            P360Card {
                AcademicStatusBadge(if (activity.isVerified) "IQAC_VERIFIED" else activity.status)
                Spacer(Modifier.height(8.dp))
                Text(activity.title, style = MaterialTheme.typography.titleLarge)
                Text("${activity.activityType} • ${activity.organizer ?: "—"}", style = MaterialTheme.typography.bodyMedium)
                HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(vertical = 12.dp))
                Text("Start Date: ${activity.startDate ?: "—"}", style = MaterialTheme.typography.bodySmall)
                Text("End Date: ${activity.endDate ?: "—"}", style = MaterialTheme.typography.bodySmall)
                Text("Certificate No: ${activity.certificateNumber ?: "—"}", style = MaterialTheme.typography.bodySmall)
                if (!activity.description.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(activity.description, style = MaterialTheme.typography.bodyMedium)
                }
            }

            if (!activity.correctionComment.isNullOrBlank()) {
                P360Card(containerColor = ErrorRoseSoft, borderColor = ErrorRoseBorder) {
                    Text("Correction Requested", style = MaterialTheme.typography.titleSmall, color = ErrorRose)
                    Text(activity.correctionComment, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                }
            }

            ApprovalTimelineCard(
                status = verification?.currentStatus ?: if (activity.isVerified) "IQAC_VERIFIED" else activity.status,
                submittedAt = activity.submittedAt?.take(10) ?: activity.createdAt?.take(10),
                inchargeAt = verification?.inchargeVerifiedAt?.take(10),
                inchargeComment = verification?.inchargeComment,
                hodAt = verification?.hodApprovedAt?.take(10),
                hodComment = verification?.hodComment,
                iqacAt = verification?.iqacVerifiedAt?.take(10),
                iqacComment = verification?.iqacComment
            )

            EvidenceViewerList(documents = activity.documents)

            if (status.isCorrectionRequired || status == AcademicStatus.DRAFT) {
                P360PrimaryButton(
                    text = if (status.isCorrectionRequired) "Edit & Resubmit Activity" else "Edit & Submit Draft",
                    icon = Icons.Rounded.Edit,
                    onClick = { onEditAndResubmit(activity) }
                )
            }
        }
    }
}

private fun readUriMeta(context: Context, uri: Uri): Triple<String, Long, String> {
    var name = "evidence_file"
    var size = 0L
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
        if (cursor.moveToFirst()) {
            if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
            if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
        }
    }
    val mime = context.contentResolver.getType(uri) ?: "application/pdf"
    return Triple(name, size, mime)
}

private suspend fun uploadEvidenceUri(
    context: Context,
    api: Professor360Api,
    activityId: String,
    uri: Uri,
    meta: EvidenceAttachmentState
): UiResult<EvidenceDocumentDto> {
    return safeApiCall {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Unable to read selected file.")
        val plain = "text/plain".toMediaType()
        val fileBody = bytes.toRequestBody(meta.mimeType.toMediaType())
        val part = MultipartBody.Part.createFormData("file", meta.fileName.ifBlank { "evidence.pdf" }, fileBody)
        api.uploadDocument(
            activityId = activityId.toRequestBody(plain),
            file = part,
            fileName = meta.fileName.ifBlank { "evidence.pdf" }.toRequestBody(plain),
            fileSize = bytes.size.toString().toRequestBody(plain),
            mimeType = meta.mimeType.toRequestBody(plain),
            documentType = "CERTIFICATE".toRequestBody(plain),
            isPrimary = "true".toRequestBody(plain)
        )
    }
}
