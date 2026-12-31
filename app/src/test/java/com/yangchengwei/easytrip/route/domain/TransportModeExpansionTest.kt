package com.yangchengwei.easytrip.route.domain

import com.yangchengwei.easytrip.core.database.Converters
import com.yangchengwei.easytrip.core.model.GeoPoint
import com.yangchengwei.easytrip.core.model.RouteStatus
import com.yangchengwei.easytrip.core.model.TransportMode
import com.yangchengwei.easytrip.itinerary.domain.estimatedTravelSeconds
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransportModeExpansionTest {
    private val converters = Converters()

    @Test fun builtInModesKeepLegacyDatabaseNames() {
        assertEquals("WALK", converters.transportModeToString(TransportMode.WALK))
        assertEquals("TAXI", converters.transportModeToString(TransportMode.TAXI))
        assertEquals("DRIVE", converters.transportModeToString(TransportMode.DRIVE))
        assertEquals("TRANSIT", converters.transportModeToString(TransportMode.TRANSIT))
        assertEquals(TransportMode.WALK, converters.stringToTransportMode("WALK"))
        assertEquals(7, TransportMode.BUILT_IN.size)
        TransportMode.BUILT_IN.forEach { mode ->
            assertEquals(mode, converters.stringToTransportMode(converters.transportModeToString(mode)))
        }
    }

    @Test fun customModeRoundTripsThroughDatabaseConverter() {
        val mode = TransportMode.custom("轮渡|慢", 20.0, 25)
        val encoded = converters.transportModeToString(mode)
        assertTrue(encoded!!.startsWith(TransportMode.CUSTOM_PREFIX))
        val decoded = converters.stringToTransportMode(encoded)
        assertEquals("轮渡 慢", decoded!!.label)
        assertEquals(20.0 * 1_000.0 / 60.0, decoded.speedMetersPerMinute, 0.001)
        assertEquals(25, decoded.overheadMinutes)
        assertEquals(encoded, converters.transportModeToString(decoded))
        assertTrue(decoded.isCustom)
    }

    @Test fun sdkModeMapsBikeAndLeavesIntercityAndCustomToEstimation() {
        assertEquals(RouteMode.WALK, sdkMode(TransportMode.WALK))
        assertEquals(RouteMode.RIDE, sdkMode(TransportMode.RIDE))
        assertEquals(RouteMode.DRIVE, sdkMode(TransportMode.DRIVE))
        assertEquals(RouteMode.DRIVE, sdkMode(TransportMode.TAXI))
        assertEquals(RouteMode.TRANSIT, sdkMode(TransportMode.TRANSIT))
        assertNull(sdkMode(TransportMode.HIGH_SPEED_RAIL))
        assertNull(sdkMode(TransportMode.FLIGHT))
        assertNull(sdkMode(TransportMode.custom("轮渡", 20.0, 25)))
    }

    @Test fun estimatesGrowWithSpeedForLongDistanceModes() {
        val distance = 1_000_000.0
        val walk = estimatedTravelSeconds(distance, TransportMode.WALK)
        val rail = estimatedTravelSeconds(distance, TransportMode.HIGH_SPEED_RAIL)
        val flight = estimatedTravelSeconds(distance, TransportMode.FLIGHT)
        assertTrue(walk > rail)
        assertTrue(rail > flight)
        assertTrue(flight > 0)
    }

    @Test fun intercityModePlansLocallyWithoutCallingSdk() = runTest {
        var called = false
        val source = object : RouteDataSource {
            override suspend fun plan(request: RouteRequest): RouteResult {
                called = true
                throw IllegalStateException("SDK must not be called")
            }
        }
        val leg = RouteLegWithEndpoints(
            id = "leg", version = 1, status = RouteStatus.PENDING,
            origin = GeoPoint(39.90923, 116.397428),
            destination = GeoPoint(31.2304, 121.4737),
            originCity = "010", destinationCity = "021",
            recommendedMode = TransportMode.HIGH_SPEED_RAIL,
            selectedMode = null,
        )
        val outcome = DataSourceRoutePlanner(source).plan(leg)
        assertTrue(outcome is RoutePlanOutcome.Success)
        val result = (outcome as RoutePlanOutcome.Success).result
        assertEquals(false, called)
        assertEquals(2, result.polyline.size)
        assertTrue(result.distanceMeters > 1_000_000)
        assertTrue(result.durationSeconds > 0)
    }
}
