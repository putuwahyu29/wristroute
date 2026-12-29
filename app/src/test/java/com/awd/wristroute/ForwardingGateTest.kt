package com.awd.wristroute

import com.awd.wristroute.model.AppSettings
import com.awd.wristroute.model.NavigationInstruction
import com.awd.wristroute.model.TurnDirection
import com.awd.wristroute.service.ForwardingGate
import com.awd.wristroute.service.GateDecision
import org.junit.Assert.assertTrue
import org.junit.Test

class ForwardingGateTest {

    @Test
    fun forwardsFirstThenDebouncesMinorTick() {
        val gate = ForwardingGate()
        val settings = AppSettings(minUpdateIntervalSeconds = 5)

        val first = NavigationInstruction(TurnDirection.LEFT, "250 m", 250, "Jl. Sudirman")
        assertTrue(gate.evaluate(first, "250 m · KIRI", "arrow", settings, nowMillis = 1000L) is GateDecision.Forward)

        // Exact duplicate skipped
        assertTrue(gate.evaluate(first, "250 m · KIRI", "arrow", settings, nowMillis = 2000L) is GateDecision.SkipDuplicate)

        // Small distance change within 5s & no threshold crossed -> debounced
        val minor = NavigationInstruction(TurnDirection.LEFT, "240 m", 240, "Jl. Sudirman")
        assertTrue(gate.evaluate(minor, "240 m · KIRI", "arrow", settings, nowMillis = 3000L) is GateDecision.SkipDebounce)

        // Crossing 200 m threshold -> immediately forwarded!
        val threshold = NavigationInstruction(TurnDirection.LEFT, "200 m", 200, "Jl. Sudirman")
        assertTrue(gate.evaluate(threshold, "200 m · KIRI", "arrow", settings, nowMillis = 3500L) is GateDecision.Forward)
    }

    @Test
    fun directionChangeBypassesCooldownImmediately() {
        val gate = ForwardingGate()
        val settings = AppSettings(minUpdateIntervalSeconds = 15)

        val straight = NavigationInstruction(TurnDirection.STRAIGHT, "200 m", 200, "Jl. A")
        assertTrue(gate.evaluate(straight, "200 m · LURUS", "arrow1", settings, nowMillis = 1000L) is GateDecision.Forward)

        val turnRight = NavigationInstruction(TurnDirection.RIGHT, "190 m", 190, "Jl. A")
        assertTrue(gate.evaluate(turnRight, "190 m · KANAN", "arrow2", settings, nowMillis = 2000L) is GateDecision.Forward)
    }

    @Test
    fun respectsDisabledSetting() {
        val gate = ForwardingGate()
        val settings = AppSettings(forwardingEnabled = false)
        val instruction = NavigationInstruction(TurnDirection.LEFT, "200 m", 200, "Jl. Sudirman")
        assertTrue(gate.evaluate(instruction, "200 m · KIRI", "arrow", settings, nowMillis = 1000L) is GateDecision.SkipDisabled)
    }

    @Test
    fun triggersDoubleBuzzNearTurnAndArrival() {
        val gate = ForwardingGate()
        val settings = AppSettings(doubleVibrateNearTurn = true)

        val far = NavigationInstruction(TurnDirection.LEFT, "250 m", 250, "Jl. Sudirman")
        val d1 = gate.evaluate(far, "250 m · KIRI", "arrow", settings, nowMillis = 1000L) as GateDecision.Forward
        assertTrue(!d1.doubleBuzz)

        val near = NavigationInstruction(TurnDirection.LEFT, "90 m", 90, "Jl. Sudirman")
        val d2 = gate.evaluate(near, "90 m · KIRI", "arrow", settings, nowMillis = 2000L) as GateDecision.Forward
        assertTrue(d2.doubleBuzz)

        val stillNear = NavigationInstruction(TurnDirection.LEFT, "80 m", 80, "Jl. Sudirman")
        val d3 = gate.evaluate(stillNear, "80 m · KIRI", "arrow", settings, nowMillis = 9000L) as GateDecision.Forward
        assertTrue(!d3.doubleBuzz)

        val veryClose = NavigationInstruction(TurnDirection.LEFT, "45 m", 45, "Jl. Sudirman")
        val d4 = gate.evaluate(veryClose, "45 m · KIRI", "arrow", settings, nowMillis = 10000L) as GateDecision.Forward
        assertTrue(d4.doubleBuzz)

        val arrive = NavigationInstruction(TurnDirection.ARRIVE, "10 m", 10, "Monas")
        val d5 = gate.evaluate(arrive, "10 m · TIBA", "arrow2", settings, nowMillis = 11000L) as GateDecision.Forward
        assertTrue(d5.doubleBuzz)
    }

    @Test
    fun ecoModeSkipsPeriodicTicksButForwardsCriticalThresholds() {
        val gate = ForwardingGate()
        val settings = AppSettings(ecoMode = true, minUpdateIntervalSeconds = 2)

        val first = NavigationInstruction(TurnDirection.LEFT, "450 m", 450, "Jl. Sudirman")
        assertTrue(gate.evaluate(first, "450 m · KIRI", "arrow", settings, nowMillis = 1000L) is GateDecision.Forward)

        // Even after 30 seconds, minor tick is skipped in eco mode
        val minor = NavigationInstruction(TurnDirection.LEFT, "410 m", 410, "Jl. Sudirman")
        assertTrue(gate.evaluate(minor, "410 m · KIRI", "arrow", settings, nowMillis = 31000L) is GateDecision.SkipDebounce)

        // Crossing 300 m critical threshold -> forwarded immediately
        val crit = NavigationInstruction(TurnDirection.LEFT, "290 m", 290, "Jl. Sudirman")
        assertTrue(gate.evaluate(crit, "290 m · KIRI", "arrow", settings, nowMillis = 32000L) is GateDecision.Forward)
    }
}
