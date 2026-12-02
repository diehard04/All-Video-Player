package com.diehard.allvideopalyer

import com.diehard.allvideopalyer.util.TimeFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormatterTest {
    @Test
    fun formatAlwaysIncludesHours() {
        assertEquals("00:05:19", TimeFormatter.format(319_000L))
        assertEquals("01:30:00", TimeFormatter.format(5_400_000L))
    }

    @Test
    fun formatClampsNegativeTimes() {
        assertEquals("00:00:00", TimeFormatter.format(-1L))
    }
}
