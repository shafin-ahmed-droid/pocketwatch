package com.pocketwatch.app

import com.pocketwatch.app.core.database.converter.PocketwatchConverters
import com.pocketwatch.app.domain.model.ExternalSource
import com.pocketwatch.app.domain.model.MediaCategory
import com.pocketwatch.app.domain.model.TrackingStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class PocketwatchConvertersTest {

    private val converters = PocketwatchConverters()

    @Test
    fun stringListRoundTrip() {
        val original = listOf("Neo-Noir", "Drama", "Psychological")
        val encoded = converters.fromStringList(original)
        val decoded = converters.toStringList(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun emptyStringListReturnsEmpty() {
        assertEquals(emptyList<String>(), converters.toStringList(""))
    }

    @Test
    fun enumRoundTrips() {
        MediaCategory.entries.forEach { cat ->
            assertEquals(cat, converters.toMediaCategory(converters.fromMediaCategory(cat)))
        }
        TrackingStatus.entries.forEach { status ->
            assertEquals(status, converters.toTrackingStatus(converters.fromTrackingStatus(status)))
        }
        ExternalSource.entries.forEach { src ->
            assertEquals(src, converters.toExternalSource(converters.fromExternalSource(src)))
        }
    }
}
