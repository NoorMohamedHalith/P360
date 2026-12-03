package com.professor360.app

import com.professor360.app.core.model.CreatePlanRequest
import com.professor360.app.core.model.LoginRequest
import com.professor360.app.core.model.UserRole
import com.professor360.app.core.network.Professor360Api
import com.professor360.app.core.network.SampleResilientProfessor360Api
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.lang.reflect.Proxy

class SampleResilientApiTest {

    private fun forbiddenRemoteApi(): Professor360Api = Proxy.newProxyInstance(
        Professor360Api::class.java.classLoader,
        arrayOf(Professor360Api::class.java)
    ) { _, _, _ ->
        throw HttpException(
            Response.error<String>(
                403,
                "Forbidden".toResponseBody("text/plain".toMediaType())
            )
        )
    } as Professor360Api

    @Test
    fun publicInstitutionsFallbackIncludesIfetAndFourTamilNaduCollegesOn403() = runBlocking {
        val api = SampleResilientProfessor360Api(forbiddenRemoteApi())
        val response = api.getPublicInstitutions(null)
        assertTrue(api.isSampleMode)
        assertEquals(5, response.results.size)
        assertEquals("IFET College of Engineering", response.results.first().name)
        assertTrue(response.results.all { it.state == "Tamil Nadu" })

        val filtered = api.getPublicInstitutions("Coimbatore")
        assertEquals(1, filtered.results.size)
        assertEquals("PSG College of Technology", filtered.results.first().name)
    }

    @Test
    fun loginAndSuperAdminCrudWorkInSampleModeWhenBackendReturns403() = runBlocking {
        val api = SampleResilientProfessor360Api(forbiddenRemoteApi())

        val saResp = api.login(LoginRequest("admin@professor360.in", "Test@1234", isSuperAdmin = true))
        assertEquals("SUPER_ADMIN", saResp.user?.role)

        val facResp = api.login(LoginRequest("faculty@ifet.ac.in", "Test@1234", collegeId = "inst-ifet"))
        assertEquals(UserRole.FACULTY, facResp.user?.roleEnum)
        assertEquals("IFET College of Engineering", facResp.user?.collegeName)

        val subs = api.getAllSubscriptions()
        assertTrue(subs.results.any { it.collegeName == "IFET College of Engineering" && !it.expiresAt.isNullOrBlank() })

        val createdPlan = api.createPlan(CreatePlanRequest(name = "Test Tier", code = "TEST_TIER", annualPrice = 15000.0))
        assertEquals("Test Tier", createdPlan.name)
        assertTrue(api.getPlatformPlans().any { it.name == "Test Tier" })
    }
}
