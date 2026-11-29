package com.darkvenice.mcjukebox.track;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.darkvenice.mcjukebox.mixin.WeighedSoundEventsAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.client.sounds.Weighted;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * Builds a playlist from the client SoundManager's loaded sound-event definitions.
 * Music such as Haggstrom, Sweden and Wet Hands are individual Sound entries inside
 * the aggregate minecraft:music.game event, so this class expands each event into
 * its concrete audio-file entries instead of treating the whole event as one song.
 */
public final class TrackLibrary {
    private TrackLibrary() {
    }

    public static List<MusicTrack> getTracks() {
        return discoverTracks(Minecraft.getInstance().getSoundManager());
    }

    private static List<MusicTrack> discoverTracks(SoundManager soundManager) {
        List<MusicTrack> tracks = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        for (Identifier eventId : soundManager.getAvailableSounds()) {
            if (!"minecraft".equals(eventId.getNamespace())) {
                continue;
            }

            String eventPath = eventId.getPath();
            MusicTrack.TrackType type;
            if (eventPath.startsWith("music_disc.")) {
                type = MusicTrack.TrackType.MUSIC_DISC;
            } else if (eventPath.startsWith("music.")) {
                type = MusicTrack.TrackType.AMBIENT;
            } else {
                continue;
            }

            // The sound manager contains the definitions loaded from sounds.json.
            // A vanilla SoundEvent is also required so the selected SoundInstance can
            // resolve against the same parent event during playback.
            SoundEvent soundEvent = BuiltInRegistries.SOUND_EVENT.getValue(eventId);
            WeighedSoundEvents eventDefinition = soundManager.getSoundEvent(eventId);
            if (soundEvent == null || eventDefinition == null) {
                continue;
            }

            List<Weighted<Sound>> entries =
                    ((WeighedSoundEventsAccessor) (Object) eventDefinition).mcjukebox$getEntries();

            for (Weighted<Sound> entry : entries) {
                Sound sound = entry.getSound(SoundInstance.createUnseededRandom());
                if (sound == null || sound == SoundManager.EMPTY_SOUND
                        || sound.getType() != Sound.Type.FILE) {
                    // Skip empty sentinels and redirects to another SoundEvent. We want
                    // one selectable row per concrete audio file.
                    continue;
                }

                // Keep the actual built-in vanilla audio files. The parent event is
                // deliberately preserved separately from this resource identifier.
                Identifier audioId = sound.getLocation();
                if (!"minecraft".equals(audioId.getNamespace())) {
                    continue;
                }

                String uniqueKey = eventId + "|" + audioId;
                if (!seen.add(uniqueKey)) {
                    continue;
                }

                tracks.add(new MusicTrack(eventId, soundEvent, sound, type, toDisplayName(audioId)));
            }
        }

        tracks.sort(Comparator
                .comparing(MusicTrack::type)
                .thenComparing(MusicTrack::displayName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(track -> track.audioId().toString()));
        return List.copyOf(tracks);
    }

    private static String toDisplayName(Identifier audioId) {
        String path = audioId.getPath();
        int slash = path.lastIndexOf('/');
        String fileName = slash >= 0 ? path.substring(slash + 1) : path;
        String[] parts = fileName.replaceFirst("\\.ogg$", "").split("[._-]+");
        StringBuilder result = new StringBuilder();
        for (String part : parts) {
            if (part.isBlank()) {
                continue;
            }
            if (!result.isEmpty()) {
                result.append(' ');
            }
            result.append(part.substring(0, 1).toUpperCase(Locale.ROOT));
            if (part.length() > 1) {
                result.append(part.substring(1));
            }
        }
        return result.isEmpty() ? audioId.toString() : result.toString();
    }
}
