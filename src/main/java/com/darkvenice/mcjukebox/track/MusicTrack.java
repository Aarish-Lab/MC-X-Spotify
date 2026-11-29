package com.darkvenice.mcjukebox.track;

import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** One concrete audio file contained in a vanilla music SoundEvent. */
public record MusicTrack(
        Identifier eventId,
        SoundEvent soundEvent,
        Sound sound,
        TrackType type,
        String displayName
) {
    public enum TrackType {
        MUSIC_DISC("Music Disc"),
        AMBIENT("Background Music");

        private final String label;

        TrackType(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    /** The identifier of the actual audio resource, not only its parent event. */
    public Identifier audioId() {
        return sound.getLocation();
    }
}
