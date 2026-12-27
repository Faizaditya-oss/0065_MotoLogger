package com.faizaditya.motolog.domain

import java.time.LocalDate
import java.time.format.DateTimeParseException

data class ServiceRecommendation(
    val targetKm: Long?,
    val targetDate: LocalDate?,
    val dateStatus: ServiceDateStatus
)

enum class ServiceDateStatus { NO_HISTORY, UPCOMING, DUE_TODAY, OVERDUE }

fun recommendService(lastKm: Int?, lastServiceDate: String?, today: LocalDate = LocalDate.now()): ServiceRecommendation {
    val date = try {
        lastServiceDate?.let { LocalDate.parse(it.take(10)) }
    } catch (_: DateTimeParseException) {
        null
    }
    if (date == null) return ServiceRecommendation(null, null, ServiceDateStatus.NO_HISTORY)
    val targetDate = date.plusDays(60)
    val status = when {
        today.isAfter(targetDate) -> ServiceDateStatus.OVERDUE
        today == targetDate -> ServiceDateStatus.DUE_TODAY
        else -> ServiceDateStatus.UPCOMING
    }
    return ServiceRecommendation(lastKm?.takeIf { it >= 0 }?.toLong()?.plus(2_000), targetDate, status)
}
