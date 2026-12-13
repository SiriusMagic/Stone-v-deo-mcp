package com.zirakusa.stone.nativeapp

import com.zirakusa.stone.nativeapp.data.library.tags.TagFieldRules
import com.zirakusa.stone.nativeapp.ui.components.StoneLoad
import com.zirakusa.stone.nativeapp.ui.system.Connectivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The pure rules of «Estados y errores»: which state a load is in, when the phone is online, which field is wrong. */
class StatesTest {
    @Test fun anEmptyListIsEmptyAndAFullOneIsReady() {
        assertEquals(StoneLoad.Empty, StoneLoad.of(emptyList<String>()))
        assertEquals(StoneLoad.Ready(listOf("a")), StoneLoad.of(listOf("a")))
    }

    @Test fun aFailedLoadKeepsItsReasonForThePerson() {
        assertEquals(StoneLoad.Failed("Sin conexión"), StoneLoad.of(Result.failure<List<Int>>(java.io.IOException("x"))) { "Sin conexión" })
        assertEquals(StoneLoad.Failed(null), StoneLoad.of(Result.failure<List<Int>>(IllegalStateException())))
        assertEquals(StoneLoad.Empty, StoneLoad.of(Result.success(emptyList<Int>())))
        assertEquals(StoneLoad.Ready(listOf(1)), StoneLoad.of(Result.success(listOf(1))))
    }

    @Test fun onlineNeedsInternetAndNoBlock() {
        assertTrue(Connectivity.online(hasInternet = true))
        assertFalse(Connectivity.online(hasInternet = false))
        assertFalse(Connectivity.online(hasInternet = true, blocked = true))
    }

    @Test fun theNameCanNotBeErasedButAMissingOneDoesNotBlockSaving() {
        assertEquals(TagFieldRules.Problem.NAME_REQUIRED, TagFieldRules.name("  ", "Courtesy Call"))
        assertNull(TagFieldRules.name("", ""))
        assertNull(TagFieldRules.name("Otro nombre", "Courtesy Call"))
    }

    @Test fun theDateIsAYearOrAFullDate() {
        listOf("", "2024", "2024-03", "2024-03-31", " 1999-12-01 ").forEach { assertNull(it, TagFieldRules.date(it, "")) }
        listOf("24", "2024/03/01", "2024-13-01", "2024-00", "2024-02-32", "marzo").forEach {
            assertEquals(it, TagFieldRules.Problem.DATE_FORMAT, TagFieldRules.date(it, ""))
        }
    }

    @Test fun aDateThatCameInTheFileAlwaysPasses() {
        // Android reports MP4 dates like this; leaving it untouched must not block saving the rest.
        assertNull(TagFieldRules.date("20240101T000000.000Z", "20240101T000000.000Z"))
        assertEquals(TagFieldRules.Problem.DATE_FORMAT, TagFieldRules.date("20240101T000000.000Z", ""))
    }
}
