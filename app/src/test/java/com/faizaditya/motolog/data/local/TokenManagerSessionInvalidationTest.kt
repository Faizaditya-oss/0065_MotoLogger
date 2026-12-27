package com.faizaditya.motolog.data.local

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TokenManagerSessionInvalidationTest {

    @Test
    fun alreadyClearedSessionDoesNotInvalidateAgain() {
        assertFalse(
            TokenManager.shouldInvalidateSession(
                currentRefreshToken = null,
                failedRefreshToken = "old-refresh",
                hasSessionData = false
            )
        )
    }

    @Test
    fun staleFailureDoesNotClearNewLoginSession() {
        assertFalse(
            TokenManager.shouldInvalidateSession(
                currentRefreshToken = "new-refresh",
                failedRefreshToken = "old-refresh",
                hasSessionData = true
            )
        )
    }

    @Test
    fun failureForCurrentRefreshTokenClearsSession() {
        assertTrue(
            TokenManager.shouldInvalidateSession(
                currentRefreshToken = "same-refresh",
                failedRefreshToken = "same-refresh",
                hasSessionData = true
            )
        )
    }

    @Test
    fun missingRefreshTokenClearsOnlyWhenNotAlreadyLoggedInAgain() {
        assertTrue(
            TokenManager.shouldInvalidateSession(
                currentRefreshToken = null,
                failedRefreshToken = null,
                hasSessionData = true
            )
        )
        assertFalse(
            TokenManager.shouldInvalidateSession(
                currentRefreshToken = "new-refresh",
                failedRefreshToken = null,
                hasSessionData = true
            )
        )
    }
}
