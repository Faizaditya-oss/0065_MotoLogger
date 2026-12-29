package com.faizaditya.motolog.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.faizaditya.motolog.domain.recommendService
import com.faizaditya.motolog.ui.screens.dashboard.customer.ServiceRecommendationContent
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test

class ServiceRecommendationUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun displaysOverdueRecommendation() {
        val recommendation = recommendService(12_500, "2026-01-01", 14_500, LocalDate.of(2026, 3, 3))
        compose.setContent { MaterialTheme { ServiceRecommendationContent(recommendation) } }
        compose.onNodeWithText("Rekomendasi servis berkala").assertIsDisplayed()
        compose.onNodeWithText("Target kilometer: 14.500 km").assertIsDisplayed()
        compose.onNodeWithText("Status tanggal: Terlewat").assertIsDisplayed()
        compose.onNodeWithText("Status kilometer: Target tercapai").assertIsDisplayed()
    }

    @Test fun displaysMissingHistory() {
        compose.setContent { MaterialTheme { ServiceRecommendationContent(recommendService(null, null)) } }
        compose.onNodeWithText("Belum ada servis selesai sebagai dasar rekomendasi.").assertIsDisplayed()
    }
}
