package com.pocketwatch.app

import com.pocketwatch.app.domain.model.MediaCategory
import com.pocketwatch.app.domain.model.TrackingStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaCategoryTest {

    @Test
    fun statusLabelsMatchCinemaSemantics() {
        assertEquals(2, MediaCategory.entries.size)
        assertEquals("Planned", MediaCategory.MOVIE.statusLabel(TrackingStatus.PLANNED))
        assertEquals("Watching", MediaCategory.MOVIE.statusLabel(TrackingStatus.IN_PROGRESS))
        assertEquals("Watched", MediaCategory.MOVIE.statusLabel(TrackingStatus.COMPLETED))
        assertEquals("Watching", MediaCategory.TV_SHOW.statusLabel(TrackingStatus.IN_PROGRESS))
        assertEquals("Watched", MediaCategory.TV_SHOW.statusLabel(TrackingStatus.COMPLETED))
    }
}
