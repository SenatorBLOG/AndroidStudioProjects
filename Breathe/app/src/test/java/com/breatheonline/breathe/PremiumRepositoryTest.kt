package com.breatheonline.breathe

import com.breatheonline.breathe.data.models.VerifyPurchaseResponse
import com.breatheonline.breathe.data.repository.PurchaseOutcome
import com.breatheonline.breathe.data.repository.needsSubmit
import com.breatheonline.breathe.data.repository.outcomeOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the server's answer to a Google Play purchase means for the user. */
class PremiumRepositoryTest {

    @Test
    fun `a confirmed purchase is Premium`() {
        assertEquals(PurchaseOutcome.Active, outcomeOf(200, VerifyPurchaseResponse(premium = true)))
    }

    @Test
    fun `a pending payment waits`() {
        assertEquals(PurchaseOutcome.Pending, outcomeOf(200, VerifyPurchaseResponse(premium = false, pending = true)))
    }

    @Test
    fun `a purchase on another account says so`() {
        assertEquals(PurchaseOutcome.OtherAccount, outcomeOf(409, null))
    }

    @Test
    fun `a refunded purchase is not Premium`() {
        assertEquals(PurchaseOutcome.NotPurchased, outcomeOf(200, VerifyPurchaseResponse(premium = false)))
    }

    @Test
    fun `server or Google unavailable is retried later, with a plain message`() {
        val outcome = outcomeOf(503, null)
        assertTrue(outcome is PurchaseOutcome.Failed)
        assertEquals("Could not confirm the purchase. We'll try again automatically.", (outcome as PurchaseOutcome.Failed).message)
    }

    @Test
    fun `owned purchases are sent to the server until it says Premium`() {
        assertTrue(needsSubmit(premium = false, ownedTokens = listOf("t")))
        assertFalse(needsSubmit(premium = true, ownedTokens = listOf("t")))
        assertFalse(needsSubmit(premium = false, ownedTokens = emptyList()))
    }
}
