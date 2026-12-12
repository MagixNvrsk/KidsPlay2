package com.magix.kidsplay;

import org.junit.Test;
import static org.junit.Assert.*;

public class MediaFileFilterTest {
    @Test public void acceptsCommonVideoExtensionsCaseInsensitively() {
        assertTrue(MediaFileFilter.accepts("cartoon.MP4", "video", 13));
        assertTrue(MediaFileFilter.accepts("clip.3gp", "video", 35));
        assertTrue(MediaFileFilter.accepts("movie.mkv", "video", 35));
        assertTrue(MediaFileFilter.accepts("movie.webm", "video", 35));
        assertTrue(MediaFileFilter.accepts("movie.avi", "video", 35));
    }

    @Test public void acceptsAudioExtensionsAndGatesFlacAtApi21() {
        assertTrue(MediaFileFilter.accepts("song.MP3", "music", 13));
        assertTrue(MediaFileFilter.accepts("song.aac", "music", 13));
        assertTrue(MediaFileFilter.accepts("song.ogg", "music", 13));
        assertTrue(MediaFileFilter.accepts("song.wav", "music", 13));
        assertTrue(MediaFileFilter.accepts("song.m4a", "music", 13));
        assertFalse(MediaFileFilter.accepts("song.flac", "music", 20));
        assertTrue(MediaFileFilter.accepts("song.FLAC", "music", 21));
    }

    @Test public void acceptsPhotoExtensionsForPhotosCategory() {
        assertTrue(MediaFileFilter.accepts("photo.jpg", "photos", 13));
        assertTrue(MediaFileFilter.accepts("photo.jpeg", "photos", 13));
        assertTrue(MediaFileFilter.accepts("photo.png", "photos", 13));
        assertTrue(MediaFileFilter.accepts("photo.webp", "photos", 35));
        assertTrue(MediaFileFilter.accepts("photo.bmp", "photos", 13));
        assertTrue(MediaFileFilter.accepts("animation.gif", "photos", 13));
    }

    @Test public void rejectsUnknownExtensionsCategoriesAndNulls() {
        assertFalse(MediaFileFilter.accepts("document.pdf", "video", 35));
        assertFalse(MediaFileFilter.accepts("song.flac", "music", 20));
        assertFalse(MediaFileFilter.accepts("photo.jpg", "unknown", 35));
        assertFalse(MediaFileFilter.accepts(null, "music", 35));
        assertFalse(MediaFileFilter.accepts("song.mp3", null, 35));
    }
}
