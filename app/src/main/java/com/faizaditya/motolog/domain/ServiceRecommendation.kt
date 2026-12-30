package com.faizaditya.motolog.domain

import java.time.LocalDate
import java.time.format.DateTimeParseException

data class ServiceRecommendation(
    val targetKm: Long?,
    val targetDate: LocalDate?,
    val dateStatus: ServiceDateStatus,
    val kmDue: Boolean? = null,
    val remainingKm: Long? = null,
    val isInitial: Boolean = false
)

enum class ServiceDateStatus { NO_HISTORY, UPCOMING, DUE_TODAY, OVERDUE }

fun recommendService(
    serviceKm: Int?, lastServiceDate: String?, currentKm: Int? = null, today: LocalDate = LocalDate.now(),
    initialKm: Int? = null, initialDate: String? = null
): ServiceRecommendation {
    val isInitial = lastServiceDate == null
    val date = try {
        (if (isInitial) initialDate else lastServiceDate)?.let { LocalDate.parse(it.take(10)) }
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
    val targetKm = (if (isInitial) initialKm else serviceKm)?.takeIf { it >= 0 }?.toLong()?.plus(2_000)
    val kmDue = currentKm?.takeIf { it >= 0 }?.let { current -> targetKm?.let { current.toLong() >= it } }
    val remainingKm = currentKm?.takeIf { it >= 0 }?.let { current -> targetKm?.let { (it - current).coerceAtLeast(0) } }
    return ServiceRecommendation(targetKm, targetDate, status, kmDue, remainingKm, isInitial)
}
