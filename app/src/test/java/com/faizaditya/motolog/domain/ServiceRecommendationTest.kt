package com.faizaditya.motolog.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ServiceRecommendationTest {
    private val date = LocalDate.of(2026, 1, 1)

    @Test fun calculatesTargetsFromLastService() {
        val result = recommendService(12_500, "2026-01-01", date)
        assertEquals(14_500L, result.targetKm)
        assertEquals(LocalDate.of(2026, 3, 2), result.targetDate)
        assertEquals(ServiceDateStatus.UPCOMING, result.dateStatus)
    }

    @Test fun identifiesDueAndOverdueDates() {
        assertEquals(ServiceDateStatus.DUE_TODAY, recommendService(0, "2026-01-01", date.plusDays(60)).dateStatus)
        assertEquals(ServiceDateStatus.OVERDUE, recommendService(0, "2026-01-01", date.plusDays(61)).dateStatus)
    }

    @Test fun handlesMissingOrInvalidHistory() {
        assertEquals(ServiceDateStatus.NO_HISTORY, recommendService(500, null, date).dateStatus)
        assertNull(recommendService(500, "invalid", date).targetDate)
        assertNull(recommendService(null, "2026-01-01", date).targetKm)
        assertNull(recommendService(-1, "2026-01-01", date).targetKm)
    }

    @Test fun acceptsIsoTimestampAndLargeMileage() {
        val result = recommendService(Int.MAX_VALUE, "2026-01-01T10:00:00Z", date)
        assertEquals(2_147_485_647L, result.targetKm)
        assertEquals(date.plusDays(60), result.targetDate)
    }
}
