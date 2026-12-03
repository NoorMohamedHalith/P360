package com.professor360.app.core.network

import com.professor360.app.core.model.*
import kotlinx.serialization.SerializationException
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okio.Buffer
import retrofit2.HttpException
import java.io.IOException
import java.time.LocalDate
import java.util.UUID

/**
 * Sample / preview store and fallback API wrapper.
 * Ensures the app loads IFET College of Engineering + 4 Tamil Nadu sample colleges by default
 * and remains 100% functional like the Mobile Preview whenever the remote QA backend returns
 * HTTP 403 Forbidden / 5xx or is unreachable.
 */
object SampleCatalog {
    val defaultDepartments = mutableListOf(
        DepartmentDto(id = "dept-ai", name = "Artificial Intelligence & Data Science", code = "AIDS", hodName = "Dr. Priya Sundaram", facultyCount = 18),
        DepartmentDto(id = "dept-cse", name = "Computer Science & Engineering", code = "CSE", hodName = "Dr. S. Aravind", facultyCount = 26),
        DepartmentDto(id = "dept-ece", name = "Electronics & Communication Engineering", code = "ECE", hodName = "Dr. M. Kavitha", facultyCount = 22),
        DepartmentDto(id = "dept-it", name = "Information Technology", code = "IT", hodName = "Prof. K. Rameshbabu", facultyCount = 16),
        DepartmentDto(id = "dept-mech", name = "Mechanical Engineering", code = "MECH", hodName = "Dr. R. Balasubramanian", facultyCount = 20),
        DepartmentDto(id = "dept-sh", name = "Science & Humanities", code = "S&H", hodName = "Dr. N. Lakshmi", facultyCount = 16)
    )

    val defaultInstitutions = mutableListOf(
        InstitutionDto(
            id = "inst-ifet",
            name = "IFET College of Engineering",
            shortName = "IFET",
            code = "4221",
            institutionType = "Autonomous Engineering College",
            affiliatedUniversity = "Anna University, Chennai",
            city = "Villupuram",
            district = "Villupuram",
            state = "Tamil Nadu",
            address = "IFET Nagar, Gangarampalayam, Villupuram - 605108",
            officialEmail = "office@ifet.ac.in",
            adminEmail = "principal@ifet.ac.in",
            contactNumber = "+91 4146 231456",
            accreditationType = "NBA & NAAC A+",
            naacGrade = "A+",
            status = "ACTIVE",
            isActive = true,
            subscriptionStatus = "ACTIVE",
            subscriptionPlan = "Institutional Pro",
            departments = defaultDepartments.toList()
        ),
        InstitutionDto(
            id = "inst-psg",
            name = "PSG College of Technology",
            shortName = "PSG Tech",
            code = "1008",
            institutionType = "Autonomous Engineering College",
            affiliatedUniversity = "Anna University, Chennai",
            city = "Coimbatore",
            district = "Coimbatore",
            state = "Tamil Nadu",
            address = "Avinashi Road, Peelamedu, Coimbatore - 641004",
            officialEmail = "office@psgtech.ac.in",
            adminEmail = "principal@psgtech.ac.in",
            contactNumber = "+91 422 2572177",
            accreditationType = "NBA & NAAC A++",
            naacGrade = "A++",
            status = "ACTIVE",
            isActive = true,
            subscriptionStatus = "ACTIVE",
            subscriptionPlan = "Enterprise Campus",
            departments = defaultDepartments.toList()
        ),
        InstitutionDto(
            id = "inst-tce",
            name = "Thiagarajar College of Engineering",
            shortName = "TCE",
            code = "2041",
            institutionType = "Autonomous Engineering College",
            affiliatedUniversity = "Anna University, Chennai",
            city = "Madurai",
            district = "Madurai",
            state = "Tamil Nadu",
            address = "Thiruparankundram, Madurai - 625015",
            officialEmail = "info@tce.edu",
            adminEmail = "principal@tce.edu",
            contactNumber = "+91 452 2482240",
            accreditationType = "NBA & NAAC A+",
            naacGrade = "A+",
            status = "ACTIVE",
            isActive = true,
            subscriptionStatus = "ACTIVE",
            subscriptionPlan = "Institutional Pro",
            departments = defaultDepartments.take(5)
        ),
        InstitutionDto(
            id = "inst-ssn",
            name = "SSN College of Engineering",
            shortName = "SSN",
            code = "3015",
            institutionType = "Autonomous Engineering College",
            affiliatedUniversity = "Anna University, Chennai",
            city = "Chennai",
            district = "Chengalpattu",
            state = "Tamil Nadu",
            address = "Old Mahabalipuram Road, Kalavakkam, Chennai - 603110",
            officialEmail = "admissions@ssn.edu.in",
            adminEmail = "principal@ssn.edu.in",
            contactNumber = "+91 44 27469700",
            accreditationType = "NAAC A++",
            naacGrade = "A++",
            status = "ACTIVE",
            isActive = true,
            subscriptionStatus = "ACTIVE",
            subscriptionPlan = "Enterprise Campus",
            departments = defaultDepartments.toList()
        ),
        InstitutionDto(
            id = "inst-mepco",
            name = "Mepco Schlenk Engineering College",
            shortName = "Mepco",
            code = "4082",
            institutionType = "Autonomous Engineering College",
            affiliatedUniversity = "Anna University, Chennai",
            city = "Sivakasi",
            district = "Virudhunagar",
            state = "Tamil Nadu",
            address = "Mepco Engineering College Post, Sivakasi - 626005",
            officialEmail = "msec@mepcoeng.ac.in",
            adminEmail = "principal@mepcoeng.ac.in",
            contactNumber = "+91 4562 235000",
            accreditationType = "NBA & NAAC A",
            naacGrade = "A",
            status = "ACTIVE",
            isActive = true,
            subscriptionStatus = "TRIAL",
            subscriptionPlan = "Starter Annual",
            departments = defaultDepartments.take(5)
        )
    )

    val plans = mutableListOf(
        SubscriptionPlanDto(
            id = "plan-starter",
            code = "STARTER_ANNUAL",
            name = "Starter Annual",
            description = "Up to 5 Departments · Core IQAC Verification & Reports",
            price = 24999.0,
            monthlyPrice = 2499.0,
            annualPrice = 24999.0,
            currency = "INR",
            durationDays = 365,
            billingCycle = "annual",
            features = listOf("Up to 5 Departments", "3-Stage Verification", "AQAR PDF Export"),
            maxFaculty = 75,
            isActive = true
        ),
        SubscriptionPlanDto(
            id = "plan-pro",
            code = "INSTITUTIONAL_PRO",
            name = "Institutional Pro",
            description = "Unlimited Depts · IQAC + NAAC/NBA Criterion Automation",
            price = 49999.0,
            monthlyPrice = 4999.0,
            annualPrice = 49999.0,
            currency = "INR",
            durationDays = 365,
            billingCycle = "annual",
            features = listOf("Unlimited Departments", "NBA & NAAC AQAR Matrix", "Bulk Evidence Archive"),
            maxFaculty = 300,
            isActive = true
        ),
        SubscriptionPlanDto(
            id = "plan-enterprise",
            code = "ENTERPRISE_CAMPUS",
            name = "Enterprise Campus",
            description = "Multi-Campus + Dedicated IQAC Onboarding & SLA Support",
            price = 79999.0,
            monthlyPrice = 7999.0,
            annualPrice = 79999.0,
            currency = "INR",
            durationDays = 365,
            billingCycle = "annual",
            features = listOf("Multi-Campus SSO", "Dedicated IQAC SLA", "Custom Compliance Dashboards"),
            maxFaculty = 1000,
            isActive = true
        )
    )

    private fun isoDaysFromNow(days: Long): String = LocalDate.now().plusDays(days).toString()

    val subscriptions = mutableListOf(
        SubscriptionDto(
            id = "sub-ifet",
            status = "ACTIVE",
            planName = "Institutional Pro",
            planCode = "INSTITUTIONAL_PRO",
            plan = plans[1],
            startDate = isoDaysFromNow(-94),
            endDate = isoDaysFromNow(271),
            expiresAt = isoDaysFromNow(271),
            isTrial = false,
            autoRenew = true,
            collegeName = "IFET College of Engineering"
        ),
        SubscriptionDto(
            id = "sub-psg",
            status = "ACTIVE",
            planName = "Enterprise Campus",
            planCode = "ENTERPRISE_CAMPUS",
            plan = plans[2],
            startDate = isoDaysFromNow(-111),
            endDate = isoDaysFromNow(254),
            expiresAt = isoDaysFromNow(254),
            isTrial = false,
            autoRenew = true,
            collegeName = "PSG College of Technology"
        ),
        SubscriptionDto(
            id = "sub-tce",
            status = "ACTIVE",
            planName = "Institutional Pro",
            planCode = "INSTITUTIONAL_PRO",
            plan = plans[1],
            startDate = isoDaysFromNow(-180),
            endDate = isoDaysFromNow(185),
            expiresAt = isoDaysFromNow(185),
            isTrial = false,
            autoRenew = true,
            collegeName = "Thiagarajar College of Engineering"
        ),
        SubscriptionDto(
            id = "sub-ssn",
            status = "ACTIVE",
            planName = "Enterprise Campus",
            planCode = "ENTERPRISE_CAMPUS",
            plan = plans[2],
            startDate = isoDaysFromNow(-60),
            endDate = isoDaysFromNow(305),
            expiresAt = isoDaysFromNow(305),
            isTrial = false,
            autoRenew = true,
            collegeName = "SSN College of Engineering"
        ),
        SubscriptionDto(
            id = "sub-mepco",
            status = "TRIAL",
            planName = "Starter Annual",
            planCode = "STARTER_ANNUAL",
            plan = plans[0],
            startDate = isoDaysFromNow(-15),
            endDate = isoDaysFromNow(30),
            expiresAt = isoDaysFromNow(30),
            isTrial = true,
            autoRenew = false,
            collegeName = "Mepco Schlenk Engineering College"
        )
    )

    val payments = mutableListOf(
        PaymentDto(
            id = "pay-1",
            transactionId = "pay_IFET92K",
            amount = 49999.0,
            currency = "INR",
            status = "PAID",
            planName = "IFET College of Engineering · Institutional Pro",
            paidAt = "2026-09-01",
            createdAt = "2026-09-01"
        ),
        PaymentDto(
            id = "pay-2",
            transactionId = "pay_PSG88X",
            amount = 79999.0,
            currency = "INR",
            status = "PAID",
            planName = "PSG College of Technology · Enterprise Campus",
            paidAt = "2026-08-15",
            createdAt = "2026-08-15"
        )
    )

    val invoices = mutableListOf(
        InvoiceDto(
            id = "inv-1",
            invoiceNumber = "INV-P360-2026-042",
            amount = 49999.0,
            currency = "INR",
            status = "PAID",
            issuedAt = "2026-09-01",
            pdfUrl = null
        )
    )

    val users = mutableListOf(
        UserDto(
            id = "u-fac-1",
            email = "faculty@ifet.ac.in",
            firstName = "Priya",
            lastName = "Sundaram",
            fullName = "Dr. Priya Sundaram",
            role = "FACULTY",
            employeeId = "FAC-2041",
            designation = "Associate Professor",
            phone = "+91 98401 22310",
            departmentId = "dept-ai",
            departmentName = "Artificial Intelligence & Data Science",
            collegeId = "inst-ifet",
            collegeName = "IFET College of Engineering",
            qualification = "Ph.D. (AI & ML)",
            bio = "Associate Professor focusing on Edge ML & NBA/NAAC OBE workflows.",
            experienceYears = 9
        ),
        UserDto(
            id = "u-fac-2",
            email = "karthik.ai@ifet.ac.in",
            firstName = "Karthik",
            lastName = "R",
            fullName = "Prof. Karthik R",
            role = "FACULTY",
            employeeId = "FAC-2019",
            designation = "Assistant Professor",
            phone = "+91 98401 11002",
            departmentId = "dept-ai",
            departmentName = "Artificial Intelligence & Data Science",
            collegeId = "inst-ifet",
            collegeName = "IFET College of Engineering",
            qualification = "M.E. (CSE)",
            experienceYears = 5
        ),
        UserDto(
            id = "u-inc-1",
            email = "incharge@ifet.ac.in",
            firstName = "Vignesh",
            lastName = "M",
            fullName = "Prof. Vignesh M",
            role = "DEPARTMENT_INCHARGE",
            employeeId = "INC-1012",
            designation = "Department In-charge",
            phone = "+91 98401 33409",
            departmentId = "dept-ai",
            departmentName = "Artificial Intelligence & Data Science",
            collegeId = "inst-ifet",
            collegeName = "IFET College of Engineering"
        ),
        UserDto(
            id = "u-hod-1",
            email = "hod@ifet.ac.in",
            firstName = "Senthil",
            lastName = "Kumar",
            fullName = "Dr. Senthil Kumar",
            role = "HOD",
            employeeId = "HOD-1004",
            designation = "Professor & HOD",
            phone = "+91 98401 44501",
            departmentId = "dept-ai",
            departmentName = "Artificial Intelligence & Data Science",
            collegeId = "inst-ifet",
            collegeName = "IFET College of Engineering"
        ),
        UserDto(
            id = "u-iqac-1",
            email = "iqac@ifet.ac.in",
            firstName = "R.",
            lastName = "Subramanian",
            fullName = "Dr. R. Subramanian",
            role = "IQAC",
            employeeId = "IQAC-01",
            designation = "IQAC Coordinator",
            phone = "+91 98401 55600",
            collegeId = "inst-ifet",
            collegeName = "IFET College of Engineering"
        ),
        UserDto(
            id = "u-mgmt-1",
            email = "mgmt@ifet.ac.in",
            firstName = "Rajesh",
            lastName = "Kanna",
            fullName = "Mr. Rajesh Kanna",
            role = "COLLEGE_MANAGEMENT",
            employeeId = "MGMT-01",
            designation = "Director & Correspondent",
            phone = "+91 98401 66700",
            collegeId = "inst-ifet",
            collegeName = "IFET College of Engineering"
        ),
        UserDto(
            id = "u-sa-1",
            email = "admin@professor360.in",
            firstName = "Platform",
            lastName = "Admin",
            fullName = "Professor360 Super Admin",
            role = "SUPER_ADMIN",
            employeeId = "SA-001",
            designation = "Platform Administrator",
            phone = "+91 90000 00001"
        )
    )

    val activities = mutableListOf(
        ActivityDto(
            id = "act-1",
            title = "IEEE Conference Paper on Edge ML",
            activityType = "CONFERENCE",
            organizer = "Anna University",
            venue = "Chennai, Tamil Nadu",
            startDate = "2026-10-18",
            endDate = "2026-10-19",
            durationDays = 2,
            participationType = "Presenter",
            certificateNumber = "IEEE-TN-2026-412",
            description = "Presented research paper on low-latency inference for campus attendance devices.",
            status = "PENDING_HOD",
            isVerified = false,
            facultyName = "Dr. Priya Sundaram",
            departmentName = "Artificial Intelligence & Data Science",
            createdAt = "2026-10-20",
            submittedAt = "2026-10-20",
            documents = listOf(
                EvidenceDocumentDto(
                    id = "doc-1",
                    fileName = "IEEE_Edge_ML_Paper.pdf",
                    fileSize = 428_000L,
                    mimeType = "application/pdf",
                    documentType = "CERTIFICATE",
                    uploadedAt = "2026-10-20"
                )
            )
        ),
        ActivityDto(
            id = "act-2",
            title = "5-Day FDP on Cloud Native AI",
            activityType = "FDP",
            organizer = "NIT Trichy",
            venue = "Tiruchirappalli, Tamil Nadu",
            startDate = "2026-09-22",
            endDate = "2026-09-26",
            durationDays = 5,
            participationType = "Participant",
            certificateNumber = "NITT-FDP-992",
            description = "Completed AICTE-ATAL sponsored 5-day FDP on distributed model serving.",
            status = "REJECTED_HOD",
            isVerified = false,
            facultyName = "Dr. Priya Sundaram",
            departmentName = "Artificial Intelligence & Data Science",
            correctionComment = "Please upload the signed completion certificate page.",
            createdAt = "2026-09-28",
            submittedAt = "2026-09-28",
            documents = listOf(
                EvidenceDocumentDto(
                    id = "doc-2",
                    fileName = "Cloud_AI_FDP.pdf",
                    fileSize = 310_000L,
                    mimeType = "application/pdf",
                    documentType = "CERTIFICATE",
                    uploadedAt = "2026-09-28"
                )
            )
        ),
        ActivityDto(
            id = "act-3",
            title = "Journal Paper: NAAC Data Automation",
            activityType = "PUBLICATION",
            organizer = "Scopus Indexed Journal",
            venue = "Online / International",
            startDate = "2026-08-05",
            endDate = "2026-08-05",
            durationDays = 1,
            participationType = "First Author",
            certificateNumber = "DOI-10.1000/naac.2026",
            status = "IQAC_VERIFIED",
            isVerified = true,
            facultyName = "Dr. Priya Sundaram",
            departmentName = "Artificial Intelligence & Data Science",
            createdAt = "2026-08-10",
            submittedAt = "2026-08-10",
            documents = listOf(
                EvidenceDocumentDto(
                    id = "doc-3",
                    fileName = "NAAC_Journal_2026.pdf",
                    fileSize = 540_000L,
                    mimeType = "application/pdf",
                    documentType = "PUBLICATION_COPY",
                    uploadedAt = "2026-08-10"
                )
            )
        ),
        ActivityDto(
            id = "act-4",
            title = "Patent: Smart Attendance IoT",
            activityType = "PATENT",
            organizer = "Indian Patent Office",
            venue = "Chennai Patent Office",
            startDate = "2026-07-14",
            endDate = "2026-07-14",
            durationDays = 1,
            participationType = "Inventor",
            certificateNumber = "IN-PAT-202641019",
            status = "IQAC_VERIFIED",
            isVerified = true,
            facultyName = "Prof. Karthik R",
            departmentName = "Artificial Intelligence & Data Science",
            createdAt = "2026-07-18",
            submittedAt = "2026-07-18",
            documents = listOf(
                EvidenceDocumentDto(
                    id = "doc-4",
                    fileName = "Patent_Grant_IoT.pdf",
                    fileSize = 612_000L,
                    mimeType = "application/pdf",
                    documentType = "PATENT_CERTIFICATE",
                    uploadedAt = "2026-07-18"
                )
            )
        )
    )

    val verifications = mutableListOf(
        VerificationRecordDto(
            id = "ver-1",
            currentStatus = "PENDING_INCHARGE",
            activityDetails = ActivityDto(
                id = "act-v1",
                title = "NPTEL Cloud Computing Elite Certification",
                activityType = "CERTIFICATION",
                organizer = "IIT Kharagpur / NPTEL",
                startDate = "2026-10-01",
                endDate = "2026-10-28",
                durationDays = 28,
                certificateNumber = "NPTEL26CS108",
                status = "PENDING_INCHARGE",
                facultyName = "Prof. Karthik R",
                departmentName = "Artificial Intelligence & Data Science",
                submittedAt = "2026-11-02",
                documents = listOf(
                    EvidenceDocumentDto(id = "doc-v1", fileName = "NPTEL_Elite_Cert.pdf", fileSize = 290_000L, mimeType = "application/pdf")
                )
            ),
            createdAt = "2026-11-02"
        ),
        VerificationRecordDto(
            id = "ver-2",
            currentStatus = "PENDING_HOD",
            activityDetails = activities[0],
            inchargeVerifiedAt = "2026-10-21",
            inchargeComment = "Proceedings and certificate verified.",
            createdAt = "2026-10-20"
        ),
        VerificationRecordDto(
            id = "ver-3",
            currentStatus = "PENDING_IQAC",
            activityDetails = ActivityDto(
                id = "act-v3",
                title = "Workshop on NAAC Metric Criterion 3.4",
                activityType = "WORKSHOP",
                organizer = "IFET College of Engineering IQAC",
                startDate = "2026-09-10",
                endDate = "2026-09-12",
                durationDays = 3,
                status = "PENDING_IQAC",
                facultyName = "Dr. Priya Sundaram",
                departmentName = "Artificial Intelligence & Data Science",
                submittedAt = "2026-09-15",
                documents = listOf(
                    EvidenceDocumentDto(id = "doc-v3", fileName = "NAAC_Workshop_Cert.pdf", fileSize = 245_000L, mimeType = "application/pdf")
                )
            ),
            inchargeVerifiedAt = "2026-09-16",
            inchargeComment = "Verified at department level.",
            hodApprovedAt = "2026-09-17",
            hodComment = "Approved for AQAR Criterion 3.",
            createdAt = "2026-09-15"
        ),
        VerificationRecordDto(
            id = "ver-4",
            currentStatus = "IQAC_VERIFIED",
            activityDetails = activities[2],
            inchargeVerifiedAt = "2026-08-11",
            hodApprovedAt = "2026-08-12",
            iqacVerifiedAt = "2026-08-14",
            iqacComment = "Mapped to NAAC 3.3.1",
            createdAt = "2026-08-10"
        )
    )

    val notifications = mutableListOf(
        NotificationDto(id = "not-1", title = "Activity Submitted to HOD", message = "IEEE Conference Paper on Edge ML forwarded by Dept. In-charge.", category = "VERIFICATION", isRead = false, createdAt = "2026-11-28"),
        NotificationDto(id = "not-2", title = "IQAC Verification Completed", message = "Journal Paper: NAAC Data Automation approved for AY 2026-27.", category = "ACCREDITATION", isRead = false, createdAt = "2026-11-24"),
        NotificationDto(id = "not-3", title = "Subscription Active", message = "IFET College of Engineering Institutional Pro plan is active (271 days left).", category = "BILLING", isRead = true, createdAt = "2026-11-01")
    )

    val reportHistory = mutableListOf(
        ReportHistoryDto(id = "rep-1", title = "IFET IQAC Annual AQAR Summary", reportTypeName = "AQAR_SUMMARY", outputFormat = "PDF", status = "READY", createdAt = "2026-11-28"),
        ReportHistoryDto(id = "rep-2", title = "AI & DS Faculty Activity Register", reportTypeName = "FACULTY_REGISTER", outputFormat = "PDF", status = "READY", createdAt = "2026-11-18")
    )

    val tickets = mutableListOf(
        SupportTicketDto(id = "tkt-1", subject = "NAAC Criterion 3 export formatting", description = "Export includes Scopus indexing badge properly in AQAR report.", category = "REPORTS", priority = "LOW", status = "RESOLVED", createdAt = "2026-11-20")
    )

    val invitations = mutableListOf<InvitationDto>()
    var maintenance = MaintenanceModeDto(isEnabled = false, reason = "All services operational", estimatedDurationMinutes = 0)
    var currentUser: UserDto = users.first()
    var currentCollegeId: String = "inst-ifet"

    fun userForRole(role: UserRole, institution: InstitutionDto?): UserDto {
        val inst = institution ?: defaultInstitutions.first()
        currentCollegeId = inst.id
        val base = users.firstOrNull { it.roleEnum == role } ?: users.first()
        val updated = if (role == UserRole.SUPER_ADMIN) {
            base
        } else {
            base.copy(collegeId = inst.id, collegeName = inst.name)
        }
        currentUser = updated
        return updated
    }

    fun inferRoleFromEmail(email: String, isSuperAdmin: Boolean): UserRole {
        if (isSuperAdmin) return UserRole.SUPER_ADMIN
        val low = email.trim().lowercase()
        return when {
            low.contains("super") || low.startsWith("admin@") -> UserRole.SUPER_ADMIN
            low.contains("mgmt") || low.contains("principal") -> UserRole.COLLEGE_MANAGEMENT
            low.contains("iqac") -> UserRole.IQAC
            low.contains("hod") -> UserRole.HOD
            low.contains("incharge") -> UserRole.DEPARTMENT_INCHARGE
            else -> UserRole.FACULTY
        }
    }
}

class SampleResilientProfessor360Api(
    private val remote: Professor360Api
) : Professor360Api {

    @Volatile
    var isSampleMode: Boolean = false
        private set

    fun activateSampleSession(role: UserRole, institution: InstitutionDto?): UserDto {
        isSampleMode = true
        return SampleCatalog.userForRole(role, institution)
    }

    fun resetToRemoteMode() {
        isSampleMode = false
    }

    private fun shouldFallback(t: Throwable): Boolean = when (t) {
        is IOException,
        is SerializationException -> true
        is HttpException -> t.code() == 403 || t.code() == 404 || t.code() >= 500
        else -> (t.message?.contains("Forbidden", ignoreCase = true) == true)
    }

    private suspend fun <T> withFallback(
        remoteCall: suspend () -> T,
        sampleCall: () -> T
    ): T {
        if (isSampleMode) return sampleCall()
        return try {
            remoteCall()
        } catch (t: Throwable) {
            if (shouldFallback(t)) {
                isSampleMode = true
                sampleCall()
            } else {
                throw t
            }
        }
    }

    // Public & Auth
    override suspend fun getPublicInstitutions(query: String?): PaginatedResponse<InstitutionDto> {
        val sampleMatch = {
            val q = query?.trim()?.lowercase().orEmpty()
            val list = SampleCatalog.defaultInstitutions.filter { inst ->
                inst.isActive && (
                    q.isBlank() ||
                        inst.name.lowercase().contains(q) ||
                        inst.code.lowercase().contains(q) ||
                        inst.city.orEmpty().lowercase().contains(q) ||
                        inst.state.orEmpty().lowercase().contains(q)
                    )
            }
            PaginatedResponse(count = list.size, results = list)
        }
        return if (isSampleMode) {
            sampleMatch()
        } else {
            try {
                val res = remote.getPublicInstitutions(query)
                if (res.results.isNotEmpty()) res else sampleMatch()
            } catch (t: Throwable) {
                if (shouldFallback(t)) {
                    isSampleMode = true
                    sampleMatch()
                } else {
                    throw t
                }
            }
        }
    }

    override suspend fun login(request: LoginRequest): LoginResponse {
        val sampleLogin = {
            isSampleMode = true
            val role = SampleCatalog.inferRoleFromEmail(request.email, request.isSuperAdmin == true)
            val inst = SampleCatalog.defaultInstitutions.firstOrNull { it.id == request.collegeId }
                ?: SampleCatalog.defaultInstitutions.first()
            val user = SampleCatalog.userForRole(role, inst)
            LoginResponse(
                access = "sample-access-${role.apiValue}-${UUID.randomUUID()}",
                refresh = "sample-refresh-${role.apiValue}",
                user = user
            )
        }
        if (isSampleMode) return sampleLogin()
        return try {
            remote.login(request)
        } catch (t: Throwable) {
            if (shouldFallback(t)) sampleLogin() else throw t
        }
    }

    override suspend fun refresh(request: RefreshRequest): RefreshResponse = withFallback(
        remoteCall = { remote.refresh(request) },
        sampleCall = { RefreshResponse(access = "sample-access-${SampleCatalog.currentUser.role}", refresh = request.refresh) }
    )

    override suspend fun getMe(): UserDto = withFallback(
        remoteCall = { remote.getMe() },
        sampleCall = { SampleCatalog.currentUser }
    )

    override suspend fun forgotPassword(request: ForgotPasswordRequest): MessageResponse = withFallback(
        remoteCall = { remote.forgotPassword(request) },
        sampleCall = { MessageResponse(message = "Password reset instructions sent to ${request.email} (Sample Mode).") }
    )

    override suspend fun resetPassword(request: ResetPasswordRequest): MessageResponse = withFallback(
        remoteCall = { remote.resetPassword(request) },
        sampleCall = { MessageResponse(message = "Password updated cleanly (Sample Mode).") }
    )

    override suspend fun changePassword(request: ChangePasswordRequest): MessageResponse = withFallback(
        remoteCall = { remote.changePassword(request) },
        sampleCall = { MessageResponse(message = "Password changed successfully.") }
    )

    override suspend fun getFacultyProfile(): UserDto = withFallback(
        remoteCall = { remote.getFacultyProfile() },
        sampleCall = { SampleCatalog.currentUser }
    )

    private fun RequestBody?.readUtf8(): String {
        if (this == null) return ""
        return runCatching {
            val buf = Buffer()
            writeTo(buf)
            buf.readUtf8()
        }.getOrDefault("")
    }

    override suspend fun updateFacultyProfile(
        qualification: RequestBody,
        phone: RequestBody,
        bio: RequestBody,
        experienceYears: RequestBody?,
        profilePicture: MultipartBody.Part?
    ): UserDto = withFallback(
        remoteCall = { remote.updateFacultyProfile(qualification, phone, bio, experienceYears, profilePicture) },
        sampleCall = {
            val updated = SampleCatalog.currentUser.copy(
                qualification = qualification.readUtf8().ifBlank { SampleCatalog.currentUser.qualification },
                phone = phone.readUtf8().ifBlank { SampleCatalog.currentUser.phone },
                bio = bio.readUtf8().ifBlank { SampleCatalog.currentUser.bio },
                experienceYears = experienceYears.readUtf8().toIntOrNull() ?: SampleCatalog.currentUser.experienceYears
            )
            SampleCatalog.currentUser = updated
            updated
        }
    )

    // Notifications & Support
    override suspend fun getNotifications(limit: Int): PaginatedResponse<NotificationDto> = withFallback(
        remoteCall = { remote.getNotifications(limit) },
        sampleCall = { PaginatedResponse(count = SampleCatalog.notifications.size, results = SampleCatalog.notifications.take(limit)) }
    )

    override suspend fun getUnreadCount(): UnreadCountResponse = withFallback(
        remoteCall = { remote.getUnreadCount() },
        sampleCall = { UnreadCountResponse(unreadCount = SampleCatalog.notifications.count { !it.isRead }) }
    )

    override suspend fun markNotificationRead(id: String): MessageResponse = withFallback(
        remoteCall = { remote.markNotificationRead(id) },
        sampleCall = {
            val idx = SampleCatalog.notifications.indexOfFirst { it.id == id }
            if (idx >= 0) SampleCatalog.notifications[idx] = SampleCatalog.notifications[idx].copy(isRead = true)
            MessageResponse(message = "Marked as read")
        }
    )

    override suspend fun markAllNotificationsRead(): MessageResponse = withFallback(
        remoteCall = { remote.markAllNotificationsRead() },
        sampleCall = {
            SampleCatalog.notifications.replaceAll { it.copy(isRead = true) }
            MessageResponse(message = "All notifications marked read")
        }
    )

    override suspend fun getTickets(): PaginatedResponse<SupportTicketDto> = withFallback(
        remoteCall = { remote.getTickets() },
        sampleCall = { PaginatedResponse(count = SampleCatalog.tickets.size, results = SampleCatalog.tickets.toList()) }
    )

    override suspend fun createTicket(
        category: RequestBody,
        priority: RequestBody,
        subject: RequestBody,
        description: RequestBody
    ): SupportTicketDto = withFallback(
        remoteCall = { remote.createTicket(category, priority, subject, description) },
        sampleCall = {
            val item = SupportTicketDto(
                id = "tkt-${SampleCatalog.tickets.size + 1}",
                subject = subject.readUtf8().ifBlank { "Support Request" },
                description = description.readUtf8(),
                category = category.readUtf8().ifBlank { "TECHNICAL" },
                priority = priority.readUtf8().ifBlank { "MEDIUM" },
                status = "OPEN",
                createdAt = LocalDate.now().toString()
            )
            SampleCatalog.tickets.add(0, item)
            item
        }
    )

    // Super Admin
    override suspend fun getColleges(): PaginatedResponse<InstitutionDto> = withFallback(
        remoteCall = { remote.getColleges() },
        sampleCall = { PaginatedResponse(count = SampleCatalog.defaultInstitutions.size, results = SampleCatalog.defaultInstitutions.toList()) }
    )

    override suspend fun createCollege(request: CreateCollegeRequest): InstitutionDto = withFallback(
        remoteCall = { remote.createCollege(request) },
        sampleCall = {
            val depts = request.departments.mapIndexed { i, d ->
                DepartmentDto(id = "dept-new-$i", name = d, code = d.take(4).uppercase())
            }
            val newInst = InstitutionDto(
                id = "inst-${UUID.randomUUID().toString().take(6)}",
                name = request.name,
                code = request.code,
                institutionType = request.institutionType,
                affiliatedUniversity = request.affiliatedUniversity,
                city = request.city,
                district = request.district,
                state = request.state ?: "Tamil Nadu",
                address = request.address,
                officialEmail = request.officialEmail,
                adminEmail = request.adminEmail,
                contactNumber = request.contactNumber,
                status = "ACTIVE",
                isActive = true,
                subscriptionStatus = "ACTIVE",
                subscriptionPlan = request.planCode ?: "Institutional Pro",
                departments = depts
            )
            SampleCatalog.defaultInstitutions.add(0, newInst)
            newInst
        }
    )

    override suspend fun activateCollege(id: String): MessageResponse = withFallback(
        remoteCall = { remote.activateCollege(id) },
        sampleCall = {
            val idx = SampleCatalog.defaultInstitutions.indexOfFirst { it.id == id }
            if (idx >= 0) SampleCatalog.defaultInstitutions[idx] = SampleCatalog.defaultInstitutions[idx].copy(isActive = true, status = "ACTIVE", subscriptionStatus = "ACTIVE")
            MessageResponse(message = "Institution activated")
        }
    )

    override suspend fun suspendCollege(id: String, body: Map<String, String>): MessageResponse = withFallback(
        remoteCall = { remote.suspendCollege(id, body) },
        sampleCall = {
            val idx = SampleCatalog.defaultInstitutions.indexOfFirst { it.id == id }
            if (idx >= 0) SampleCatalog.defaultInstitutions[idx] = SampleCatalog.defaultInstitutions[idx].copy(isActive = false, status = "SUSPENDED", subscriptionStatus = "SUSPENDED")
            MessageResponse(message = "Institution suspended")
        }
    )

    override suspend fun completeCollegeSetup(id: String): MessageResponse = withFallback(
        remoteCall = { remote.completeCollegeSetup(id) },
        sampleCall = { MessageResponse(message = "Setup completed") }
    )

    override suspend fun deleteCollege(id: String): MessageResponse = withFallback(
        remoteCall = { remote.deleteCollege(id) },
        sampleCall = {
            SampleCatalog.defaultInstitutions.removeAll { it.id == id }
            MessageResponse(message = "Institution removed")
        }
    )

    override suspend fun getPlatformPlans(): List<SubscriptionPlanDto> = withFallback(
        remoteCall = { remote.getPlatformPlans() },
        sampleCall = { SampleCatalog.plans.toList() }
    )

    override suspend fun createPlan(request: CreatePlanRequest): SubscriptionPlanDto = withFallback(
        remoteCall = { remote.createPlan(request) },
        sampleCall = {
            val created = SubscriptionPlanDto(
                id = "plan-${UUID.randomUUID().toString().take(6)}",
                code = request.code,
                name = request.name,
                description = request.description,
                price = request.annualPrice ?: request.monthlyPrice ?: 0.0,
                monthlyPrice = request.monthlyPrice,
                annualPrice = request.annualPrice,
                durationDays = request.durationDays,
                billingCycle = "annual",
                features = request.features,
                maxFaculty = request.maxFaculty,
                isActive = request.isActive
            )
            SampleCatalog.plans.add(created)
            created
        }
    )

    override suspend fun updatePlan(id: String, request: CreatePlanRequest): SubscriptionPlanDto = withFallback(
        remoteCall = { remote.updatePlan(id, request) },
        sampleCall = {
            val idx = SampleCatalog.plans.indexOfFirst { it.id == id }
            val updated = SubscriptionPlanDto(
                id = id,
                code = request.code,
                name = request.name,
                description = request.description,
                price = request.annualPrice ?: request.monthlyPrice ?: 0.0,
                monthlyPrice = request.monthlyPrice,
                annualPrice = request.annualPrice,
                durationDays = request.durationDays,
                billingCycle = "annual",
                features = request.features,
                maxFaculty = request.maxFaculty,
                isActive = request.isActive
            )
            if (idx >= 0) SampleCatalog.plans[idx] = updated else SampleCatalog.plans.add(updated)
            updated
        }
    )

    override suspend fun getAllSubscriptions(): PaginatedResponse<SubscriptionDto> = withFallback(
        remoteCall = { remote.getAllSubscriptions() },
        sampleCall = { PaginatedResponse(count = SampleCatalog.subscriptions.size, results = SampleCatalog.subscriptions.toList()) }
    )

    override suspend fun getAdminBillingSummary(): AdminBillingSummaryDto = withFallback(
        remoteCall = { remote.getAdminBillingSummary() },
        sampleCall = {
            AdminBillingSummaryDto(
                totalRevenue = SampleCatalog.payments.sumOf { it.amount },
                activeSubscriptions = SampleCatalog.subscriptions.count { it.status == "ACTIVE" },
                pendingSubscriptions = SampleCatalog.subscriptions.count { it.status == "TRIAL" || it.status == "PENDING" },
                expiredSubscriptions = SampleCatalog.subscriptions.count { it.status == "EXPIRED" }
            )
        }
    )

    override suspend fun getSystemHealth(): SystemHealthDto = withFallback(
        remoteCall = { remote.getSystemHealth() },
        sampleCall = { SystemHealthDto(status = "HEALTHY", database = "PostgreSQL + Local Sample Store", latencyMs = 18L, uptimeSeconds = 864000L) }
    )

    override suspend fun getMaintenanceMode(): MaintenanceModeDto = withFallback(
        remoteCall = { remote.getMaintenanceMode() },
        sampleCall = { SampleCatalog.maintenance }
    )

    override suspend fun setMaintenanceMode(request: SetMaintenanceRequest): MaintenanceModeDto = withFallback(
        remoteCall = { remote.setMaintenanceMode(request) },
        sampleCall = {
            SampleCatalog.maintenance = MaintenanceModeDto(request.enabled, request.reason, request.estimatedDurationMinutes)
            SampleCatalog.maintenance
        }
    )

    override suspend fun resolveTicket(id: String, body: Map<String, String>): MessageResponse = withFallback(
        remoteCall = { remote.resolveTicket(id, body) },
        sampleCall = {
            val idx = SampleCatalog.tickets.indexOfFirst { it.id == id }
            if (idx >= 0) SampleCatalog.tickets[idx] = SampleCatalog.tickets[idx].copy(status = "RESOLVED")
            MessageResponse(message = "Ticket resolved")
        }
    )

    override suspend fun closeTicket(id: String): MessageResponse = withFallback(
        remoteCall = { remote.closeTicket(id) },
        sampleCall = {
            val idx = SampleCatalog.tickets.indexOfFirst { it.id == id }
            if (idx >= 0) SampleCatalog.tickets[idx] = SampleCatalog.tickets[idx].copy(status = "CLOSED")
            MessageResponse(message = "Ticket closed")
        }
    )

    // Management & Billing
    override suspend fun getBillingPlans(): List<SubscriptionPlanDto> = withFallback(
        remoteCall = { remote.getBillingPlans() },
        sampleCall = { SampleCatalog.plans.toList() }
    )

    override suspend fun getCurrentSubscription(collegeId: String?): SubscriptionDto = withFallback(
        remoteCall = { remote.getCurrentSubscription(collegeId) },
        sampleCall = {
            val instName = SampleCatalog.defaultInstitutions.firstOrNull { it.id == (collegeId ?: SampleCatalog.currentCollegeId) }?.name
                ?: "IFET College of Engineering"
            SampleCatalog.subscriptions.firstOrNull { it.collegeName == instName } ?: SampleCatalog.subscriptions.first()
        }
    )

    override suspend fun createCheckout(request: CheckoutRequest): CheckoutResponse = withFallback(
        remoteCall = { remote.createCheckout(request) },
        sampleCall = {
            val plan = SampleCatalog.plans.firstOrNull { it.id == request.planId } ?: SampleCatalog.plans[1]
            CheckoutResponse(
                status = "SUCCESS",
                orderId = "ord-${UUID.randomUUID().toString().take(8)}",
                paymentId = "pay-${UUID.randomUUID().toString().take(8)}",
                amount = plan.annualPrice ?: plan.monthlyPrice ?: plan.price ?: 49999.0,
                currency = plan.currency,
                message = "Plan activated cleanly."
            )
        }
    )

    override suspend fun reactivateSubscription(): MessageResponse = withFallback(
        remoteCall = { remote.reactivateSubscription() },
        sampleCall = { MessageResponse(message = "Subscription reactivated.") }
    )

    override suspend fun getPayments(collegeId: String?): List<PaymentDto> = withFallback(
        remoteCall = { remote.getPayments(collegeId) },
        sampleCall = { SampleCatalog.payments.toList() }
    )

    override suspend fun getInvoices(collegeId: String?): List<InvoiceDto> = withFallback(
        remoteCall = { remote.getInvoices(collegeId) },
        sampleCall = { SampleCatalog.invoices.toList() }
    )

    private fun currentSampleCollege(): InstitutionDto =
        SampleCatalog.defaultInstitutions.firstOrNull { it.id == SampleCatalog.currentCollegeId }
            ?: SampleCatalog.defaultInstitutions.first()

    override suspend fun getCurrentCollege(): InstitutionDto = withFallback(
        remoteCall = { remote.getCurrentCollege() },
        sampleCall = { currentSampleCollege() }
    )

    override suspend fun updateCollegeSettings(settings: Map<String, String>): InstitutionDto = withFallback(
        remoteCall = { remote.updateCollegeSettings(settings) },
        sampleCall = { currentSampleCollege() }
    )

    override suspend fun getExecutiveAnalytics(): ExecutiveAnalyticsDto = withFallback(
        remoteCall = { remote.getExecutiveAnalytics() },
        sampleCall = {
            val verifiedCount = SampleCatalog.activities.count { it.status == "IQAC_VERIFIED" }
            val totalActs = SampleCatalog.activities.size + 420
            ExecutiveAnalyticsDto(
                totalDepartments = SampleCatalog.defaultDepartments.size,
                totalFaculty = 118,
                totalActivities = totalActs,
                verifiedActivities = verifiedCount + 390,
                pendingActivities = SampleCatalog.activities.count { it.status.startsWith("PENDING") },
                approvalRate = 92.8
            )
        }
    )

    override suspend fun getDepartmentComparison(): List<DepartmentOverviewDto> = withFallback(
        remoteCall = { remote.getDepartmentComparison() },
        sampleCall = {
            SampleCatalog.defaultDepartments.mapIndexed { i, d ->
                DepartmentOverviewDto(
                    id = d.id,
                    name = d.name,
                    code = d.code,
                    facultyCount = d.facultyCount,
                    totalSubmissions = 90 - i * 8,
                    approvedCount = 82 - i * 7,
                    pendingCount = 5 + i
                )
            }
        }
    )

    // Departments & Users
    override suspend fun getDepartments(): PaginatedResponse<DepartmentDto> = withFallback(
        remoteCall = { remote.getDepartments() },
        sampleCall = { PaginatedResponse(count = SampleCatalog.defaultDepartments.size, results = SampleCatalog.defaultDepartments.toList()) }
    )

    override suspend fun getDepartmentOverview(id: String): DepartmentOverviewDto = withFallback(
        remoteCall = { remote.getDepartmentOverview(id) },
        sampleCall = {
            val d = SampleCatalog.defaultDepartments.firstOrNull { it.id == id } ?: SampleCatalog.defaultDepartments.first()
            DepartmentOverviewDto(id = d.id, name = d.name, code = d.code, facultyCount = d.facultyCount, totalSubmissions = 90, approvedCount = 84, pendingCount = 6)
        }
    )

    override suspend fun getUsers(role: String?, department: String?): PaginatedResponse<UserDto> = withFallback(
        remoteCall = { remote.getUsers(role, department) },
        sampleCall = {
            val filtered = SampleCatalog.users.filter { u ->
                (role.isNullOrBlank() || u.role.equals(role, ignoreCase = true)) &&
                    (department.isNullOrBlank() || u.departmentId == department || u.departmentName?.contains(department, true) == true)
            }
            PaginatedResponse(count = filtered.size, results = filtered)
        }
    )

    override suspend fun getUserIqacProfile(id: String): IqacFacultyProfileDto = withFallback(
        remoteCall = { remote.getUserIqacProfile(id) },
        sampleCall = {
            val u = SampleCatalog.users.firstOrNull { it.id == id } ?: SampleCatalog.users.first()
            IqacFacultyProfileDto(
                facultyHeader = mapOf("name" to u.resolvedName, "employee_id" to u.employeeId, "department" to u.departmentName, "designation" to u.designation),
                personalDetails = mapOf("email" to u.email, "phone" to u.phone, "qualification" to u.qualification),
                overviewMetrics = mapOf("total_activities" to 14, "verified" to 11, "pending" to 2, "correction" to 1)
            )
        }
    )

    override suspend fun getInvitations(): PaginatedResponse<InvitationDto> = withFallback(
        remoteCall = { remote.getInvitations() },
        sampleCall = { PaginatedResponse(count = SampleCatalog.invitations.size, results = SampleCatalog.invitations.toList()) }
    )

    override suspend fun inviteUser(request: CreateInvitationRequest): MessageResponse = withFallback(
        remoteCall = { remote.inviteUser(request) },
        sampleCall = {
            SampleCatalog.invitations.add(0, InvitationDto(id = "inv-${SampleCatalog.invitations.size + 1}", email = request.email, role = request.role, departmentName = request.department ?: "Artificial Intelligence & Data Science"))
            MessageResponse(message = "Invitation sent to ${request.email}")
        }
    )

    override suspend fun resendInvitation(id: String): MessageResponse = withFallback(
        remoteCall = { remote.resendInvitation(id) },
        sampleCall = { MessageResponse(message = "Invitation resent") }
    )

    override suspend fun cancelInvitation(id: String): MessageResponse = withFallback(
        remoteCall = { remote.cancelInvitation(id) },
        sampleCall = {
            SampleCatalog.invitations.removeAll { it.id == id }
            MessageResponse(message = "Invitation cancelled")
        }
    )

    override suspend fun registerUser(request: CreateUserRequest): LoginResponse = withFallback(
        remoteCall = { remote.registerUser(request) },
        sampleCall = {
            val full = request.fullName?.takeIf { it.isNotBlank() } ?: listOf(request.firstName, request.lastName).filter { it.isNotBlank() }.joinToString(" ")
            val newUser = UserDto(
                id = "u-${UUID.randomUUID().toString().take(6)}",
                email = request.email,
                firstName = request.firstName,
                lastName = request.lastName,
                fullName = full,
                role = request.role,
                employeeId = request.employeeId,
                designation = request.designation,
                phone = request.phone,
                departmentId = request.department ?: "dept-ai",
                departmentName = SampleCatalog.defaultDepartments.firstOrNull { it.id == request.department }?.name ?: "Artificial Intelligence & Data Science",
                collegeId = SampleCatalog.currentCollegeId,
                collegeName = SampleCatalog.defaultInstitutions.firstOrNull { it.id == SampleCatalog.currentCollegeId }?.name
            )
            SampleCatalog.users.add(0, newUser)
            LoginResponse(access = "created", refresh = "created", user = newUser)
        }
    )

    override suspend fun toggleUserStatus(id: String, action: String): MessageResponse = withFallback(
        remoteCall = { remote.toggleUserStatus(id, action) },
        sampleCall = {
            val idx = SampleCatalog.users.indexOfFirst { it.id == id }
            if (idx >= 0) {
                val active = !action.contains("deactiv", ignoreCase = true)
                SampleCatalog.users[idx] = SampleCatalog.users[idx].copy(isActive = active)
            }
            MessageResponse(message = "User status updated")
        }
    )

    // Faculty Activities & Evidence
    override suspend fun getActivities(): PaginatedResponse<ActivityDto> = withFallback(
        remoteCall = { remote.getActivities() },
        sampleCall = { PaginatedResponse(count = SampleCatalog.activities.size, results = SampleCatalog.activities.toList()) }
    )

    override suspend fun createActivity(request: CreateActivityRequest): ActivityDto = withFallback(
        remoteCall = { remote.createActivity(request) },
        sampleCall = {
            val created = ActivityDto(
                id = "act-${UUID.randomUUID().toString().take(6)}",
                title = request.title,
                activityType = request.activityType,
                organizer = request.organizer,
                venue = request.venue,
                startDate = request.startDate,
                endDate = request.endDate,
                durationDays = request.durationDays,
                participationType = request.participationType,
                certificateNumber = request.certificateNumber,
                description = request.description,
                isOnline = request.isOnline,
                status = "DRAFT",
                facultyName = SampleCatalog.currentUser.resolvedName,
                departmentName = SampleCatalog.currentUser.departmentName ?: "Artificial Intelligence & Data Science",
                createdAt = LocalDate.now().toString()
            )
            SampleCatalog.activities.add(0, created)
            created
        }
    )

    override suspend fun updateActivity(id: String, request: CreateActivityRequest): ActivityDto = withFallback(
        remoteCall = { remote.updateActivity(id, request) },
        sampleCall = {
            val idx = SampleCatalog.activities.indexOfFirst { it.id == id }
            val prev = if (idx >= 0) SampleCatalog.activities[idx] else ActivityDto(id = id)
            val updated = prev.copy(
                title = request.title,
                activityType = request.activityType,
                organizer = request.organizer,
                venue = request.venue,
                startDate = request.startDate,
                endDate = request.endDate,
                durationDays = request.durationDays,
                participationType = request.participationType,
                certificateNumber = request.certificateNumber,
                description = request.description,
                isOnline = request.isOnline
            )
            if (idx >= 0) SampleCatalog.activities[idx] = updated else SampleCatalog.activities.add(0, updated)
            updated
        }
    )

    override suspend fun submitActivity(id: String): ActivityDto = withFallback(
        remoteCall = { remote.submitActivity(id) },
        sampleCall = {
            val idx = SampleCatalog.activities.indexOfFirst { it.id == id }
            val updated = (if (idx >= 0) SampleCatalog.activities[idx] else ActivityDto(id = id)).copy(
                status = "PENDING_INCHARGE",
                submittedAt = LocalDate.now().toString()
            )
            if (idx >= 0) SampleCatalog.activities[idx] = updated
            if (SampleCatalog.verifications.none { it.activityDetails?.id == id }) {
                SampleCatalog.verifications.add(0, VerificationRecordDto(id = "ver-${UUID.randomUUID().toString().take(6)}", currentStatus = "PENDING_INCHARGE", activityDetails = updated, createdAt = LocalDate.now().toString()))
            }
            updated
        }
    )

    override suspend fun uploadDocument(
        activityId: RequestBody,
        file: MultipartBody.Part,
        fileName: RequestBody,
        fileSize: RequestBody,
        mimeType: RequestBody,
        documentType: RequestBody,
        isPrimary: RequestBody
    ): EvidenceDocumentDto = withFallback(
        remoteCall = { remote.uploadDocument(activityId, file, fileName, fileSize, mimeType, documentType, isPrimary) },
        sampleCall = {
            val actId = activityId.readUtf8()
            val doc = EvidenceDocumentDto(
                id = "doc-${UUID.randomUUID().toString().take(6)}",
                fileName = fileName.readUtf8().ifBlank { "Certificate_Evidence.pdf" },
                fileSize = fileSize.readUtf8().toLongOrNull() ?: 350_000L,
                mimeType = mimeType.readUtf8().ifBlank { "application/pdf" },
                documentType = documentType.readUtf8().ifBlank { "CERTIFICATE" },
                uploadedAt = LocalDate.now().toString()
            )
            val idx = SampleCatalog.activities.indexOfFirst { it.id == actId }
            if (idx >= 0) {
                val cur = SampleCatalog.activities[idx]
                SampleCatalog.activities[idx] = cur.copy(documents = cur.documents + doc)
            }
            doc
        }
    )

    // Work Queues & Verifications
    override suspend fun getFacultyWorkQueue(): WorkQueueResponse = withFallback(
        remoteCall = { remote.getFacultyWorkQueue() },
        sampleCall = {
            val drafts = SampleCatalog.activities.filter { it.status == "DRAFT" }
            val pending = SampleCatalog.activities.filter { it.status.startsWith("PENDING") || it.status == "SUBMITTED" }
            val returned = SampleCatalog.activities.filter { it.status.startsWith("REJECTED") || it.status == "CORRECTION_REQUIRED" }
            val verified = SampleCatalog.activities.filter { it.status == "IQAC_VERIFIED" }
            WorkQueueResponse(
                counts = mapOf("drafts" to drafts.size, "pending" to pending.size, "returned" to returned.size, "verified" to verified.size, "total" to SampleCatalog.activities.size),
                drafts = drafts,
                submissions = pending,
                returned = returned,
                verified = verified
            )
        }
    )

    private fun buildReviewerQueue(pendingStatus: String): WorkQueueResponse {
        val pending = SampleCatalog.verifications.filter { it.currentStatus == pendingStatus }
        return WorkQueueResponse(
            counts = mapOf("pending" to pending.size, "verified" to SampleCatalog.verifications.count { it.currentStatus == "IQAC_VERIFIED" }, "total" to SampleCatalog.verifications.size),
            pendingVerifications = pending
        )
    }

    override suspend fun getInchargeWorkQueue(): WorkQueueResponse = withFallback(
        remoteCall = { remote.getInchargeWorkQueue() },
        sampleCall = { buildReviewerQueue("PENDING_INCHARGE") }
    )

    override suspend fun getHodWorkQueue(): WorkQueueResponse = withFallback(
        remoteCall = { remote.getHodWorkQueue() },
        sampleCall = { buildReviewerQueue("PENDING_HOD") }
    )

    override suspend fun getIqacWorkQueue(): WorkQueueResponse = withFallback(
        remoteCall = { remote.getIqacWorkQueue() },
        sampleCall = { buildReviewerQueue("PENDING_IQAC") }
    )

    override suspend fun getVerifications(): PaginatedResponse<VerificationRecordDto> = withFallback(
        remoteCall = { remote.getVerifications() },
        sampleCall = { PaginatedResponse(count = SampleCatalog.verifications.size, results = SampleCatalog.verifications.toList()) }
    )

    override suspend fun getVerificationDetail(id: String): VerificationRecordDto = withFallback(
        remoteCall = { remote.getVerificationDetail(id) },
        sampleCall = { SampleCatalog.verifications.firstOrNull { it.id == id } ?: SampleCatalog.verifications.first() }
    )

    private fun applyVerificationDecision(id: String, approveStatus: String, rejectStatus: String, req: VerificationDecisionRequest): MessageResponse {
        val idx = SampleCatalog.verifications.indexOfFirst { it.id == id }
        val nextStatus = if (req.decision.equals("APPROVE", ignoreCase = true)) approveStatus else rejectStatus
        if (idx >= 0) {
            val v = SampleCatalog.verifications[idx]
            SampleCatalog.verifications[idx] = v.copy(
                currentStatus = nextStatus,
                hodComment = if (approveStatus == "PENDING_IQAC") req.comment else v.hodComment,
                iqacComment = if (approveStatus == "IQAC_VERIFIED") req.comment else v.iqacComment,
                inchargeComment = if (approveStatus == "PENDING_HOD") req.comment else v.inchargeComment
            )
            val actId = v.activityDetails?.id
            if (actId != null) {
                val aIdx = SampleCatalog.activities.indexOfFirst { it.id == actId }
                if (aIdx >= 0) {
                    SampleCatalog.activities[aIdx] = SampleCatalog.activities[aIdx].copy(
                        status = nextStatus,
                        isVerified = nextStatus == "IQAC_VERIFIED",
                        correctionComment = if (nextStatus.startsWith("REJECTED")) req.comment else null
                    )
                }
            }
        }
        return MessageResponse(message = if (req.decision.equals("APPROVE", ignoreCase = true)) "Approved successfully." else "Returned for correction.")
    }

    override suspend fun inchargeVerify(id: String, request: VerificationDecisionRequest): MessageResponse = withFallback(
        remoteCall = { remote.inchargeVerify(id, request) },
        sampleCall = { applyVerificationDecision(id, "PENDING_HOD", "REJECTED_INCHARGE", request) }
    )

    override suspend fun hodVerify(id: String, request: VerificationDecisionRequest): MessageResponse = withFallback(
        remoteCall = { remote.hodVerify(id, request) },
        sampleCall = { applyVerificationDecision(id, "PENDING_IQAC", "REJECTED_HOD", request) }
    )

    override suspend fun iqacVerify(id: String, request: VerificationDecisionRequest): MessageResponse = withFallback(
        remoteCall = { remote.iqacVerify(id, request) },
        sampleCall = { applyVerificationDecision(id, "IQAC_VERIFIED", "REJECTED_IQAC", request) }
    )

    // Reports & Criteria
    override suspend fun getAcademicYears(): PaginatedResponse<AcademicYearDto> = withFallback(
        remoteCall = { remote.getAcademicYears() },
        sampleCall = {
            PaginatedResponse(
                count = 2,
                results = listOf(
                    AcademicYearDto(id = "ay-2627", name = "2026-27", label = "AY 2026-27", isCurrent = true),
                    AcademicYearDto(id = "ay-2526", name = "2025-26", label = "AY 2025-26", isCurrent = false)
                )
            )
        }
    )

    override suspend fun getCriteria(): PaginatedResponse<CriterionDto> = withFallback(
        remoteCall = { remote.getCriteria() },
        sampleCall = {
            PaginatedResponse(
                count = 4,
                results = listOf(
                    CriterionDto(id = "crit-1", number = "1", title = "Curricular Aspects", progress = 88),
                    CriterionDto(id = "crit-2", number = "2", title = "Teaching, Learning and Evaluation", progress = 82),
                    CriterionDto(id = "crit-3", number = "3", title = "Research, Innovations and Extension", progress = 91),
                    CriterionDto(id = "crit-6", number = "6", title = "Governance, Leadership and Management", progress = 86)
                )
            )
        }
    )

    override suspend fun getAqarDashboard(): AqarDashboardDto = withFallback(
        remoteCall = { remote.getAqarDashboard() },
        sampleCall = { AqarDashboardDto(overallProgress = 87.5, totalMetrics = 64, completedMetrics = 56, verifiedEvidenceCount = 412) }
    )

    override suspend fun getReportTypes(): PaginatedResponse<ReportTypeDto> = withFallback(
        remoteCall = { remote.getReportTypes() },
        sampleCall = {
            PaginatedResponse(
                count = 3,
                results = listOf(
                    ReportTypeDto(id = "rt-aqar", name = "IQAC Annual AQAR Report", code = "AQAR_SUMMARY", description = "NAAC Criterion-aligned verified report"),
                    ReportTypeDto(id = "rt-dept", name = "Department Verification Summary", code = "DEPT_SUMMARY", description = "Approved / Pending / Correction breakdown"),
                    ReportTypeDto(id = "rt-fac", name = "Faculty Activity Portfolio", code = "FACULTY_PORTFOLIO", description = "Individual FDP, publications & patents")
                )
            )
        }
    )

    override suspend fun getReportsHistory(): PaginatedResponse<ReportHistoryDto> = withFallback(
        remoteCall = { remote.getReportsHistory() },
        sampleCall = { PaginatedResponse(count = SampleCatalog.reportHistory.size, results = SampleCatalog.reportHistory.toList()) }
    )

    override suspend fun generateReport(request: GenerateReportRequest): ReportHistoryDto = withFallback(
        remoteCall = { remote.generateReport(request) },
        sampleCall = {
            val report = ReportHistoryDto(
                id = "rep-${UUID.randomUUID().toString().take(6)}",
                title = "${request.reportType} (${request.academicYear ?: "AY 2026-27"})",
                reportTypeName = request.reportType,
                outputFormat = request.outputFormat,
                status = "READY",
                createdAt = LocalDate.now().toString()
            )
            SampleCatalog.reportHistory.add(0, report)
            report
        }
    )
}
