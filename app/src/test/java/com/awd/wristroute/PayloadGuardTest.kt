package com.awd.wristroute

import com.awd.wristroute.model.TurnDirection
import com.awd.wristroute.watch.PayloadGuard
import com.awd.wristroute.watch.WatchAppMode
import com.awd.wristroute.watch.WatchNavPayload
import com.awd.wristroute.watch.WatchNavSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PayloadGuardTest {

    private fun payload(street: String, eta: String = "12 mnt") = WatchNavPayload(
        source = WatchNavSource.WRISTROUTE_MAP,
        mode = WatchAppMode.HUD,
        direction = TurnDirection.LEFT,
        distanceText = "200 m",
        streetName = street,
        etaText = eta,
        speedKmh = 42,
        shouldVibrate = true,
        timestampMillis = 1_700_000_000_000L
    )

    @Test
    fun shortPayloadPassesThroughUnchanged() {
        val original = payload("Jl. Jend. Sudirman")
        assertEquals(original, PayloadGuard.fitNavState(original))
    }

    @Test
    fun hugeStreetNameIsTruncatedToFitOneKilobyte() {
        val fitted = PayloadGuard.fitNavState(payload("Jalan ".repeat(400)))
        val json = fitted.toJson()
        assertTrue(json.toByteArray(Charsets.UTF_8).size <= PayloadGuard.MAX_MESSAGE_BYTES)
        assertTrue(json.contains("\"type\":\"nav_state\""))
        assertTrue(json.contains("\"dir\":\"LEFT\""))
        assertTrue(fitted.streetName.isNotEmpty())
        assertTrue(fitted.streetName.length < 400 * 6)
    }

    @Test
    fun multibyteStreetNameFitsByBytesNotChars() {
        // Each 'é' is 2 UTF-8 bytes; a char-count guard would overflow.
        val fitted = PayloadGuard.fitNavState(payload("é".repeat(900)))
        assertTrue(
            fitted.toJson().toByteArray(Charsets.UTF_8).size <=
                PayloadGuard.MAX_MESSAGE_BYTES
        )
    }

    @Test
    fun etaIsTruncatedWhenStreetAloneIsNotEnough() {
        val fitted = PayloadGuard.fitNavState(
            payload(street = "x".repeat(2000), eta = "y".repeat(2000))
        )
        assertTrue(PayloadGuard.fitsMessage(fitted.toJson()))
    }

    @Test
    fun envelopeStreetFieldIsShortenedKeepingJsonShape() {
        val envelope = "{\"v\":1,\"type\":\"telemetry\",\"seq\":7,\"ts\":1," +
            "\"session\":\"nav-1\",\"payload\":{\"maneuver\":\"LEFT\"," +
            "\"street\":\"" + "Jalan Panjang ".repeat(200) + "\"," +
            "\"distToTurnM\":200}}"
        val fitted = PayloadGuard.fitJsonMessage(envelope)
        assertTrue(PayloadGuard.fitsMessage(fitted))
        assertTrue(fitted.contains("\"type\":\"telemetry\""))
        assertTrue(fitted.contains("\"distToTurnM\":200"))
        assertTrue(fitted.endsWith("}}"))
    }

    @Test
    fun envelopeWithoutStreetIsReturnedUnchanged() {
        val json = "{\"v\":1,\"type\":\"hello_ack\",\"payload\":{}}"
        assertEquals(json, PayloadGuard.fitJsonMessage(json))
        val huge = "{\"data\":\"" + "x".repeat(3000) + "\"}"
        assertEquals(huge, PayloadGuard.fitJsonMessage(huge))
        assertFalse(PayloadGuard.fitsMessage(huge))
    }

    @Test
    fun escapedQuotesInStreetDoNotBreakFitting() {
        val envelope = "{\"type\":\"telemetry\",\"payload\":{\"street\":\"" +
            "\\\"".repeat(800) + "\",\"distToTurnM\":50}}"
        val fitted = PayloadGuard.fitJsonMessage(envelope)
        assertTrue(PayloadGuard.fitsMessage(fitted))
        assertTrue(fitted.contains("\"distToTurnM\":50"))
    }

    @Test
    fun fileLimitsMatchWearEngineP2p() {
        assertTrue(PayloadGuard.fitsFile(48 * 1024))
        assertTrue(PayloadGuard.fitsFile(PayloadGuard.MAX_FILE_BYTES))
        assertFalse(PayloadGuard.fitsFile(PayloadGuard.MAX_FILE_BYTES + 1))
        assertFalse(PayloadGuard.fitsFile(0))
    }
}
