package com.seraphim.shared.network

import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlinx.coroutines.CancellationException

class CancellationTest {
    @Test
    fun callerCancellationIsNeverANetworkFailure() {
        assertFailsWith<CancellationException> {
            runCatchingOrError<String> { throw CancellationException("cancelled") }
        }
    }
}
