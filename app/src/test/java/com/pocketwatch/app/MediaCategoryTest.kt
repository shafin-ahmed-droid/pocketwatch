package com.pocketwatch.app

import com.pocketwatch.app.domain.model.MediaCategory
import com.pocketwatch.app.domain.model.TrackingStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaCategoryTest {

    @Test
    fun statusLabelsMatchCategorySemantics() {
        assertEquals("Watched", MediaCategory.MOVIE.statusLabel(TrackingStatus.COMPLETED))
        assertEquals("Watching", MediaCategory.TV_SHOW.statusLabel(TrackingStatus.IN_PROGRESS))
        assertEquals("Listened", MediaCategory.MUSIC_ALBUM.statusLabel(TrackingStatus.COMPLETED))
        assertEquals("Want to Listen", MediaCategory.MUSIC_ALBUM.statusLabel(TrackingStatus.PLANNED))
        assertEquals("Reading", MediaCategory.BOOK.statusLabel(TrackingStatus.IN_PROGRESS))
        assertEquals("Finished", MediaCategory.BOOK.statusLabel(TrackingStatus.COMPLETED))
        assertEquals("Playing", MediaCategory.VIDEO_GAME.statusLabel(TrackingStatus.IN_PROGRESS))
        assertEquals("Completed", MediaCategory.VIDEO_GAME.statusLabel(TrackingStatus.COMPLETED))
    }
}
