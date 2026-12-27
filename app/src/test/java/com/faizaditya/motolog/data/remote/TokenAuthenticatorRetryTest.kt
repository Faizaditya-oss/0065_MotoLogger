package com.faizaditya.motolog.data.remote

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TokenAuthenticatorRetryTest {

    @Test
    fun sameExpiredTokenTriggersRefreshInsteadOfRetry() {
        assertFalse(
            TokenAuthenticator.shouldRetryWithCurrentToken(
                failedAuthHeader = "Bearer old-access",
                currentAccessToken = "old-access"
            )
        )
    }

    @Test
    fun tokenRefreshedByAnotherRequestIsRetried() {
        assertTrue(
            TokenAuthenticator.shouldRetryWithCurrentToken(
                failedAuthHeader = "Bearer old-access",
                currentAccessToken = "new-access"
            )
        )
    }

    @Test
    fun missingHeaderOrTokenDoesNotRetry() {
        assertFalse(TokenAuthenticator.shouldRetryWithCurrentToken(null, "new-access"))
        assertFalse(TokenAuthenticator.shouldRetryWithCurrentToken("Bearer old-access", null))
    }
}
