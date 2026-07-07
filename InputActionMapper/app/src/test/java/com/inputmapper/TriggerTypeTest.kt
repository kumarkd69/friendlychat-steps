package com.inputmapper

import com.inputmapper.data.TriggerType
import org.junit.Assert.assertEquals
import org.junit.Test

class TriggerTypeTest {

    @Test
    fun fromStorage_roundTrips() {
        TriggerType.entries.forEach { type ->
            assertEquals(type, TriggerType.fromStorage(type.storageValue))
        }
    }

    @Test
    fun fromStorage_fallsBackToLeftClick() {
        assertEquals(TriggerType.LEFT_CLICK, TriggerType.fromStorage("unknown"))
    }
}
