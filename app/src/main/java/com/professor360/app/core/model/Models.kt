package com.professor360.app.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class UserRole(val apiValue: String, val displayName: String, val shortLabel: String) {
    SUPER_ADMIN("SUPER_ADMIN", "Super Admin", "Super Admin"),
    COLLEGE_MANAGEMENT("COLLEGE_MANAGEMENT", "College Management", "Management"),
    IQAC("IQAC", "IQAC Coordinator", "IQAC Coord."),
    HOD("HOD", "Head of Department (HOD)", "HOD"),
    DEPARTMENT_INCHARGE("DEPARTMENT_INCHARGE", "Department In-charge", "Dept. Incharge"),
    FACULTY("FACULTY", "Faculty Member", "Faculty");

    companion object {
        fun fromApi(value: String?): UserRole =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: FACULTY
    }
}

enum class AcademicStatus(val apiValue: String, val label: String) {
    DRAFT("DRAFT", "Draft"),
    SUBMITTED("SUBMITTED", "Submitted"),
    PENDING_INCHARGE("PENDING_INCHARGE", "Pending In-charge"),
    INCHARGE_VERIFIED("INCHARGE_VERIFIED", "In-charge Verified"),
    PENDING_HOD("PENDING_HOD", "Pending HOD"),
    HOD_APPROVED("HOD_APPROVED", "HOD Approved"),
    PENDING_IQAC("PENDING_IQAC", "Pending IQAC"),
    IQAC_VERIFIED("IQAC_VERIFIED", "Approved / Verified"),
    VERIFIED_EVIDENCE("VERIFIED_EVIDENCE", "Verified Evidence"),
    REJECTED_INCHARGE("REJECTED_INCHARGE", "Correction Required (In-charge)"),
    REJECTED_HOD("REJECTED_HOD", "Correction Required (HOD)"),
    REJECTED_IQAC("REJECTED_IQAC", "Correction Required (IQAC)"),
    CORRECTION_REQUIRED("CORRECTION_REQUIRED", "Correction Required"),
    RESUBMITTED("RESUBMITTED", "Resubmitted");

    val isCorrectionRequired: Boolean
        get() = this == REJECTED_INCHARGE || this == REJECTED_HOD || this == REJECTED_IQAC || this == CORRECTION_REQUIRED

    val isApproved: Boolean
        get() = this == IQAC_VERIFIED || this == VERIFIED_EVIDENCE

    companion object {
        fun fromApi(value: String?): AcademicStatus =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: DRAFT
    }
}

enum class SubscriptionStatus(val apiValue: String, val label: String) {
    PENDING("PENDING", "Pending"),
    TRIAL("TRIAL", "Trial"),
    ACTIVE("ACTIVE", "Active"),
    EXPIRED("EXPIRED", "Expired"),
    SUSPENDED("SUSPENDED", "Suspended"),
    CANCELLED("CANCELLED", "Cancelled"),
    PAYMENT_FAILED("PAYMENT_FAILED", "Payment Failed");

    companion object {
        fun fromApi(value: String?): SubscriptionStatus =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: PENDING
    }
}

enum class ActivityCategoryOption(val code: String, val label: String, val extraFieldHint: String) {
    FDP("FDP", "Faculty Development Programme (FDP)", "Duration (Days) & Mode"),
    WORKSHOP("WORKSHOP", "Workshop", "Venue & Duration"),
    SEMINAR("SEMINAR", "Seminar", "Topic / Track"),
    CONFERENCE("CONFERENCE", "Conference", "Paper Title & Proceedings"),
    PUBLICATION("PUBLICATION", "Research / Journal Publication", "ISSN / DOI / Indexing"),
    BOOK("BOOK", "Book Publication", "ISBN & Publisher"),
    BOOK_CHAPTER("BOOK_CHAPTER", "Book Chapter", "Book Title & ISBN"),
    PATENT("PATENT", "Patent", "Application / Grant No."),
    RESEARCH("RESEARCH", "Research Project / Grant", "Funding Agency & Grant Amount"),
    CERTIFICATION("CERTIFICATION", "Professional Certification", "Certificate ID & Validity"),
    AWARD("AWARD", "Awards and Achievements", "Awarding Body & Level"),
    GUEST_LECTURE("GUEST_LECTURE", "Guest Lecture", "Host Institution & Audience"),
    RESOURCE_PERSON("RESOURCE_PERSON", "Resource Person Activity", "Session / Event Name"),
    CONSULTANCY("CONSULTANCY", "Consultancy Activity", "Client Organization & Scope"),
    TRAINING("TRAINING", "Training Programme", "Training Provider"),
    OTHER("OTHER", "Other Academic Contribution", "Contribution Details")
}

@Serializable
data class PaginatedResponse<T>(
    val count: Int = 0,
    val next: String? = null,
    val previous: String? = null,
    val results: List<T> = emptyList()
)

@Serializable
data class DepartmentDto(
    val id: String = "",
    val name: String = "",
    val code: String = "",
    @SerialName("hod_name") val hodName: String? = null,
    @SerialName("faculty_count") val facultyCount: Int = 0,
    @SerialName("is_active") val isActive: Boolean = true
)

@Serializable
data class InstitutionDto(
    val id: String = "",
    val name: String = "",
    @SerialName("short_name") val shortName: String? = null,
    val code: String = "",
    @SerialName("institution_type") val institutionType: String? = null,
    @SerialName("affiliated_university") val affiliatedUniversity: String? = null,
    val city: String? = null,
    val district: String? = null,
    val state: String? = null,
    val address: String? = null,
    @SerialName("official_email") val officialEmail: String? = null,
    @SerialName("admin_email") val adminEmail: String? = null,
    @SerialName("contact_number") val contactNumber: String? = null,
    @SerialName("accreditation_type") val accreditationType: String? = null,
    @SerialName("naac_grade") val naacGrade: String? = null,
    val status: String? = null,
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("subscription_status") val subscriptionStatus: String? = null,
    @SerialName("subscription_plan") val subscriptionPlan: String? = null,
    val departments: List<DepartmentDto> = emptyList()
)

@Serializable
data class UserDto(
    val id: String = "",
    val email: String = "",
    @SerialName("first_name") val firstName: String = "",
    @SerialName("last_name") val lastName: String = "",
    @SerialName("full_name") val fullName: String? = null,
    val role: String = "FACULTY",
    @SerialName("employee_id") val employeeId: String? = null,
    val designation: String? = null,
    val phone: String? = null,
    @SerialName("department") val departmentId: String? = null,
    @SerialName("department_name") val departmentName: String? = null,
    @SerialName("college") val collegeId: String? = null,
    @SerialName("college_name") val collegeName: String? = null,
    @SerialName("is_active") val isActive: Boolean = true,
    val qualification: String? = null,
    val bio: String? = null,
    @SerialName("experience_years") val experienceYears: Int? = null,
    @SerialName("profile_picture") val profilePicture: String? = null
) {
    val resolvedName: String
        get() = fullName?.takeIf { it.isNotBlank() }
            ?: listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ").ifBlank { email }

    val roleEnum: UserRole
        get() = UserRole.fromApi(role)
}

@Serializable
data class LoginRequest(
    val email: String,
    val password: String,
    @SerialName("college_id") val collegeId: String? = null,
    @SerialName("is_super_admin") val isSuperAdmin: Boolean? = null
)

@Serializable
data class LoginResponse(
    val access: String = "",
    val refresh: String = "",
    val user: UserDto? = null
)

@Serializable
data class RefreshRequest(val refresh: String)

@Serializable
data class RefreshResponse(val access: String = "", val refresh: String? = null)

@Serializable
data class MessageResponse(
    val message: String? = null,
    val detail: String? = null,
    val status: String? = null
)

@Serializable
data class ForgotPasswordRequest(val email: String)

@Serializable
data class ResetPasswordRequest(
    val token: String,
    @SerialName("new_password") val newPassword: String,
    @SerialName("confirm_password") val confirmPassword: String
)

@Serializable
data class ChangePasswordRequest(
    @SerialName("old_password") val oldPassword: String,
    @SerialName("new_password") val newPassword: String,
    @SerialName("confirm_password") val confirmPassword: String
)

@Serializable
data class EvidenceDocumentDto(
    val id: String = "",
    @SerialName("file_name") val fileName: String = "",
    @SerialName("file_size") val fileSize: Long = 0L,
    @SerialName("mime_type") val mimeType: String? = null,
    @SerialName("document_type") val documentType: String? = null,
    @SerialName("file_url") val fileUrl: String? = null,
    val file: String? = null,
    @SerialName("uploaded_at") val uploadedAt: String? = null
)

@Serializable
data class ActivityDto(
    val id: String = "",
    val title: String = "",
    @SerialName("activity_type") val activityType: String = "FDP",
    val organizer: String? = null,
    val venue: String? = null,
    @SerialName("start_date") val startDate: String? = null,
    @SerialName("end_date") val endDate: String? = null,
    @SerialName("duration_days") val durationDays: Int? = null,
    @SerialName("participation_type") val participationType: String? = null,
    @SerialName("certificate_number") val certificateNumber: String? = null,
    val description: String? = null,
    @SerialName("is_online") val isOnline: Boolean = false,
    val status: String = "DRAFT",
    @SerialName("is_verified") val isVerified: Boolean = false,
    @SerialName("faculty_name") val facultyName: String? = null,
    @SerialName("department_name") val departmentName: String? = null,
    @SerialName("correction_comment") val correctionComment: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("submitted_at") val submittedAt: String? = null,
    val documents: List<EvidenceDocumentDto> = emptyList()
)

@Serializable
data class CreateActivityRequest(
    val title: String,
    @SerialName("activity_type") val activityType: String,
    val organizer: String? = null,
    val venue: String? = null,
    @SerialName("start_date") val startDate: String? = null,
    @SerialName("end_date") val endDate: String? = null,
    @SerialName("duration_days") val durationDays: Int? = null,
    @SerialName("participation_type") val participationType: String? = null,
    @SerialName("certificate_number") val certificateNumber: String? = null,
    val description: String? = null,
    @SerialName("is_online") val isOnline: Boolean = false
)

@Serializable
data class VerificationRecordDto(
    val id: String = "",
    @SerialName("current_status") val currentStatus: String = "PENDING_INCHARGE",
    @SerialName("activity_details") val activityDetails: ActivityDto? = null,
    @SerialName("incharge_verified_at") val inchargeVerifiedAt: String? = null,
    @SerialName("incharge_comment") val inchargeComment: String? = null,
    @SerialName("hod_approved_at") val hodApprovedAt: String? = null,
    @SerialName("hod_comment") val hodComment: String? = null,
    @SerialName("iqac_verified_at") val iqacVerifiedAt: String? = null,
    @SerialName("iqac_comment") val iqacComment: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class VerificationDecisionRequest(
    val decision: String, // "APPROVE" or "REJECT"
    val comment: String = ""
)

@Serializable
data class WorkQueueResponse(
    val counts: Map<String, Int> = emptyMap(),
    val drafts: List<ActivityDto> = emptyList(),
    val submissions: List<ActivityDto> = emptyList(),
    val returned: List<ActivityDto> = emptyList(),
    val verified: List<ActivityDto> = emptyList(),
    @SerialName("pending_verifications") val pendingVerifications: List<VerificationRecordDto> = emptyList()
)

@Serializable
data class SubscriptionPlanDto(
    val id: String = "",
    val code: String = "",
    val name: String = "",
    val description: String? = null,
    val price: Double? = null,
    @SerialName("monthly_price") val monthlyPrice: Double? = null,
    @SerialName("annual_price") val annualPrice: Double? = null,
    val currency: String = "INR",
    @SerialName("duration_days") val durationDays: Int? = null,
    @SerialName("billing_cycle") val billingCycle: String? = null,
    val features: List<String> = emptyList(),
    @SerialName("max_faculty") val maxFaculty: Int? = null,
    @SerialName("is_active") val isActive: Boolean = true
)

@Serializable
data class SubscriptionDto(
    val id: String = "",
    val status: String = "PENDING",
    @SerialName("plan_name") val planName: String? = null,
    @SerialName("plan_code") val planCode: String? = null,
    val plan: SubscriptionPlanDto? = null,
    @SerialName("start_date") val startDate: String? = null,
    @SerialName("end_date") val endDate: String? = null,
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("is_trial") val isTrial: Boolean = false,
    @SerialName("is_in_grace_period") val isInGracePeriod: Boolean = false,
    @SerialName("auto_renew") val autoRenew: Boolean = true,
    @SerialName("college_name") val collegeName: String? = null
)

@Serializable
data class CheckoutRequest(
    @SerialName("plan_id") val planId: String,
    @SerialName("billing_cycle") val billingCycle: String = "ANNUAL"
)

@Serializable
data class CheckoutResponse(
    val status: String = "PENDING",
    @SerialName("order_id") val orderId: String? = null,
    @SerialName("payment_id") val paymentId: String? = null,
    val amount: Double? = null,
    val currency: String = "INR",
    val message: String? = null
)

@Serializable
data class PaymentDto(
    val id: String = "",
    @SerialName("transaction_id") val transactionId: String? = null,
    val amount: Double = 0.0,
    val currency: String = "INR",
    val status: String = "PENDING",
    @SerialName("plan_name") val planName: String? = null,
    @SerialName("paid_at") val paidAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class InvoiceDto(
    val id: String = "",
    @SerialName("invoice_number") val invoiceNumber: String = "",
    val amount: Double = 0.0,
    val currency: String = "INR",
    val status: String = "PAID",
    @SerialName("issued_at") val issuedAt: String? = null,
    @SerialName("pdf_url") val pdfUrl: String? = null
)

@Serializable
data class NotificationDto(
    val id: String = "",
    val title: String = "",
    val message: String = "",
    val category: String? = null,
    @SerialName("is_read") val isRead: Boolean = false,
    @SerialName("related_model") val relatedModel: String? = null,
    @SerialName("related_id") val relatedId: String? = null,
    @SerialName("action_url") val actionUrl: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class UnreadCountResponse(
    @SerialName("unread_count") val unreadCount: Int = 0
)

@Serializable
data class ReportTypeDto(
    val id: String = "",
    val name: String = "",
    val code: String = "",
    val description: String? = null
)

@Serializable
data class ReportHistoryDto(
    val id: String = "",
    val title: String? = null,
    @SerialName("report_type_name") val reportTypeName: String? = null,
    @SerialName("output_format") val outputFormat: String = "PDF",
    val status: String = "READY",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("download_url") val downloadUrl: String? = null
)

@Serializable
data class GenerateReportRequest(
    @SerialName("report_type") val reportType: String,
    @SerialName("output_format") val outputFormat: String = "PDF",
    @SerialName("academic_year") val academicYear: String? = null,
    val department: String? = null,
    val faculty: String? = null,
    val category: String? = null,
    val status: String? = null,
    @SerialName("date_from") val dateFrom: String? = null,
    @SerialName("date_to") val dateTo: String? = null
)

@Serializable
data class SupportTicketDto(
    val id: String = "",
    val subject: String = "",
    val description: String = "",
    val category: String = "TECHNICAL",
    val priority: String = "MEDIUM",
    val status: String = "OPEN",
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class CreateCollegeRequest(
    val name: String,
    val code: String,
    @SerialName("institution_type") val institutionType: String,
    @SerialName("affiliated_university") val affiliatedUniversity: String? = null,
    @SerialName("official_email") val officialEmail: String,
    @SerialName("contact_number") val contactNumber: String? = null,
    val address: String? = null,
    val district: String? = null,
    val city: String? = null,
    val state: String? = null,
    @SerialName("admin_name") val adminName: String,
    @SerialName("admin_email") val adminEmail: String,
    @SerialName("admin_phone") val adminPhone: String? = null,
    val departments: List<String> = emptyList(),
    @SerialName("plan_code") val planCode: String? = null
)

@Serializable
data class CreateUserRequest(
    @SerialName("full_name") val fullName: String? = null,
    @SerialName("first_name") val firstName: String,
    @SerialName("last_name") val lastName: String = "",
    val email: String,
    @SerialName("employee_id") val employeeId: String,
    val phone: String,
    val designation: String,
    val role: String,
    val department: String? = null
)

@Serializable
data class CreateInvitationRequest(
    val email: String,
    val role: String,
    val department: String? = null,
    @SerialName("full_name") val fullName: String? = null,
    @SerialName("employee_id") val employeeId: String? = null,
    val phone: String? = null,
    val designation: String? = null
)

@Serializable
data class AcademicYearDto(
    val id: String = "",
    val name: String = "",
    val label: String? = null,
    @SerialName("is_current") val isCurrent: Boolean = false
)

@Serializable
data class CriterionDto(
    val id: String = "",
    val number: String? = null,
    val title: String = "",
    val progress: Int = 0
)

@Serializable
data class ExecutiveAnalyticsDto(
    @SerialName("total_departments") val totalDepartments: Int = 0,
    @SerialName("total_faculty") val totalFaculty: Int = 0,
    @SerialName("total_activities") val totalActivities: Int = 0,
    @SerialName("verified_activities") val verifiedActivities: Int = 0,
    @SerialName("pending_activities") val pendingActivities: Int = 0,
    @SerialName("approval_rate") val approvalRate: Double = 0.0
)

@Serializable
data class DepartmentOverviewDto(
    val id: String = "",
    val name: String = "",
    val code: String = "",
    @SerialName("faculty_count") val facultyCount: Int = 0,
    @SerialName("total_submissions") val totalSubmissions: Int = 0,
    @SerialName("approved_count") val approvedCount: Int = 0,
    @SerialName("pending_count") val pendingCount: Int = 0
)

@Serializable
data class AdminBillingSummaryDto(
    @SerialName("total_revenue") val totalRevenue: Double = 0.0,
    @SerialName("active_subscriptions") val activeSubscriptions: Int = 0,
    @SerialName("pending_subscriptions") val pendingSubscriptions: Int = 0,
    @SerialName("expired_subscriptions") val expiredSubscriptions: Int = 0
)

@Serializable
data class CreatePlanRequest(
    val name: String,
    val code: String,
    val description: String = "",
    @SerialName("monthly_price") val monthlyPrice: Double? = null,
    @SerialName("annual_price") val annualPrice: Double? = null,
    @SerialName("duration_days") val durationDays: Int = 365,
    @SerialName("max_faculty") val maxFaculty: Int? = null,
    val features: List<String> = emptyList(),
    @SerialName("is_active") val isActive: Boolean = true
)

@Serializable
data class SystemHealthDto(
    val status: String = "HEALTHY",
    val database: String? = null,
    val latencyMs: Long? = null,
    @SerialName("uptime_seconds") val uptimeSeconds: Long? = null
)

@Serializable
data class MaintenanceModeDto(
    @SerialName("is_enabled") val isEnabled: Boolean = false,
    val reason: String = "",
    @SerialName("estimated_duration_minutes") val estimatedDurationMinutes: Int = 60
)

@Serializable
data class SetMaintenanceRequest(
    val enabled: Boolean,
    val reason: String,
    @SerialName("estimated_duration_minutes") val estimatedDurationMinutes: Int = 60
)

@Serializable
data class InvitationDto(
    val id: String = "",
    val email: String = "",
    val role: String = "FACULTY",
    @SerialName("department_name") val departmentName: String? = null,
    val status: String = "PENDING",
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class AqarDashboardDto(
    @SerialName("overall_progress") val overallProgress: Double = 0.0,
    @SerialName("total_metrics") val totalMetrics: Int = 0,
    @SerialName("completed_metrics") val completedMetrics: Int = 0,
    @SerialName("verified_evidence_count") val verifiedEvidenceCount: Int = 0
)

@Serializable
data class IqacFacultyProfileDto(
    @SerialName("faculty_header") val facultyHeader: Map<String, String?> = emptyMap(),
    @SerialName("personal_details") val personalDetails: Map<String, String?> = emptyMap(),
    @SerialName("overview_metrics") val overviewMetrics: Map<String, Int> = emptyMap()
)
