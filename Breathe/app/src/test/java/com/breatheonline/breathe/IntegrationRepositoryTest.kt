package com.breatheonline.breathe

import com.breatheonline.breathe.data.api.ApiService
import com.breatheonline.breathe.data.models.IntegrationStatusDto
import com.breatheonline.breathe.data.repository.IntegrationRepository
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Response

class IntegrationRepositoryTest {

    private lateinit var fakeApi: FakeApiService
    private lateinit var repo: IntegrationRepository

    @Before
    fun setUp() {
        fakeApi = FakeApiService()
        repo = IntegrationRepository(fakeApi)
    }

    @Test
    fun `integrations flow starts empty`() {
        assertEquals(emptyList<IntegrationStatusDto>(), repo.integrations.value)
    }

    @Test
    fun `first refresh calls api and emits data`() = runTest {
        val data = listOf(IntegrationStatusDto("garmin", true, null, null))
        fakeApi.nextIntegrationResponse = Response.success(data)

        repo.refresh()

        assertEquals(1, fakeApi.integrationCallCount)
        assertEquals(data, repo.integrations.value)
    }

    @Test
    fun `second refresh within ttl skips network`() = runTest {
        val data = listOf(IntegrationStatusDto("garmin", true, null, null))
        fakeApi.nextIntegrationResponse = Response.success(data)

        repo.refresh()
        repo.refresh()

        assertEquals(1, fakeApi.integrationCallCount)
    }

    @Test
    fun `force refresh always calls network even within ttl`() = runTest {
        val data = listOf(IntegrationStatusDto("garmin", true, null, null))
        fakeApi.nextIntegrationResponse = Response.success(data)
        repo.refresh()
        fakeApi.nextIntegrationResponse = Response.success(data)

        repo.refresh(force = true)

        assertEquals(2, fakeApi.integrationCallCount)
    }

    @Test
    fun `error response does not update integrations flow`() = runTest {
        @Suppress("DEPRECATION")
        fakeApi.nextIntegrationResponse = Response.error(500, ResponseBody.create(null, ""))

        repo.refresh()

        assertEquals(emptyList<IntegrationStatusDto>(), repo.integrations.value)
    }

    @Test
    fun `error response does not update lastFetchMs so next call retries`() = runTest {
        @Suppress("DEPRECATION")
        fakeApi.nextIntegrationResponse = Response.error(500, ResponseBody.create(null, ""))
        repo.refresh()
        val afterError = fakeApi.integrationCallCount

        val data = listOf(IntegrationStatusDto("strava", false, null, null))
        fakeApi.nextIntegrationResponse = Response.success(data)
        repo.refresh()

        assertEquals(afterError + 1, fakeApi.integrationCallCount)
        assertEquals(data, repo.integrations.value)
    }
}

// ── Fake ──────────────────────────────────────────────────────────────────────

// Only getIntegrationStatus() is expected; any other call fails the test.
private class FakeApiService(
    private val unexpected: ApiService = fake { method, _ -> error("Unexpected API call: $method") },
) : ApiService by unexpected {
    var integrationCallCount = 0
    var nextIntegrationResponse: Response<List<IntegrationStatusDto>> = Response.success(emptyList())

    override suspend fun getIntegrationStatus(): Response<List<IntegrationStatusDto>> {
        integrationCallCount++
        return nextIntegrationResponse
    }
}
