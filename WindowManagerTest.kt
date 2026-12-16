package com.novaxr.os

import org.junit.Assert.assertEquals
import org.junit.Test

class WindowManagerTest {
    @Test
    fun angleWrapping_staysWithin180() {
        fun wrapAngle(deg: Float): Float {
            var a = deg % 360f
            if (a > 180f) a -= 360f
            if (a < -180f) a += 360f
            return a
        }
        assertEquals(0f, wrapAngle(360f), 0.01f)
        assertEquals(-90f, wrapAngle(270f), 0.01f)
        assertEquals(90f, wrapAngle(-270f), 0.01f)
    }
}
