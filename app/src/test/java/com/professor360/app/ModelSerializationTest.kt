package com.professor360.app

import com.professor360.app.core.model.*
import com.professor360.app.core.network.NetworkModule
import org.junit.Assert.*
import org.junit.Test

class ModelSerializationTest {
    @Test
    fun parsesPublicCollegesResponse() {
        val raw = """
            {"results":[{"id":"ea5f419b","name":"Demo engineering college","short_name":"Demi","code":"1233","city":"Vettavalam","state":"Tamilnadu","accreditation_type":"NAAC","departments":[]}],"count":1}
        """.trimIndent()
        val parsed = NetworkModule.json.decodeFromString<PaginatedResponse<InstitutionDto>>(raw)
        assertEquals(1, parsed.count)
        assertEquals("Demo engineering college", parsed.results.first().name)
        assertEquals("1233", parsed.results.first().code)
    }

    @Test
    fun roleAndStatusEnumsResolveCorrectly() {
        assertEquals(UserRole.DEPARTMENT_INCHARGE, UserRole.fromApi("DEPARTMENT_INCHARGE"))
        assertEquals(UserRole.IQAC, UserRole.fromApi("IQAC"))
        assertTrue(AcademicStatus.fromApi("REJECTED_HOD").isCorrectionRequired)
        assertTrue(AcademicStatus.fromApi("IQAC_VERIFIED").isApproved)
        assertFalse(AcademicStatus.fromApi("PENDING_INCHARGE").isApproved)
        assertEquals(16, ActivityCategoryOption.entries.size)
    }

    @Test
    fun parsesAdminHealthMaintenanceAndAqarModels() {
        val health = NetworkModule.json.decodeFromString<SystemHealthDto>("""{"status":"HEALTHY","database":"connected"}""")
        assertEquals("HEALTHY", health.status)
        val maint = NetworkModule.json.decodeFromString<MaintenanceModeDto>("""{"is_enabled":true,"reason":"Upgrade","estimated_duration_minutes":30}""")
        assertTrue(maint.isEnabled)
        assertEquals(30, maint.estimatedDurationMinutes)
        val aqar = NetworkModule.json.decodeFromString<AqarDashboardDto>("""{"overall_progress":75.5,"total_metrics":40,"completed_metrics":30,"verified_evidence_count":112}""")
        assertEquals(30, aqar.completedMetrics)
        assertEquals(112, aqar.verifiedEvidenceCount)
    }
}
