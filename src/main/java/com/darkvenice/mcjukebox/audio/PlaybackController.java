package com.darkvenice.mcjukebox.audio;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.darkvenice.mcjukebox.mixin.SoundEngineAccessor;
import com.darkvenice.mcjukebox.mixin.SoundManagerAccessor;
import com.darkvenice.mcjukebox.track.MusicTrack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;

/** Owns Minecraft X Spotify playback and its pause-aware player timeline. */
public final class PlaybackController {
    private static final Logger LOGGER = LoggerFactory.getLogger("Minecraft X Spotify");
    private static MusicTrack currentTrack;
    private static SelectedTrackSoundInstance currentInstance;
    private static List<MusicTrack> trackPool = List.of();

    private static boolean paused;
    private static boolean shuffleEnabled;
    private static boolean playbackFailed;
    private static int startupGraceTicks;
    private static long startedAtNanos;
    private static long elapsedBeforePauseMillis;

    private static volatile long durationMillis;
    private static volatile int playbackGeneration;
    private static volatile String statusMessage = "Ready";

    private PlaybackController() {
    }

    public static void setTrackPool(List<MusicTrack> tracks) {
        trackPool = tracks == null ? List.of() : List.copyOf(tracks);
    }

    public static void play(MusicTrack track) {
        if (track == null) {
            return;
        }

        stop();
        currentTrack = track;
        currentInstance = new SelectedTrackSoundInstance(track);
        paused = false;
        playbackFailed = false;
        elapsedBeforePauseMillis = 0L;
        startedAtNanos = System.nanoTime();
        durationMillis = 0L;
        startupGraceTicks = 100;
        statusMessage = "Starting " + track.displayName() + "...";

        final int generation = playbackGeneration;
        CompletableFuture.supplyAsync(() -> OggDurationReader.readDurationMillis(track.sound()))
                .thenAccept(duration -> {
                    if (playbackGeneration == generation) {
                        durationMillis = Math.max(0L, duration);
                    }
                });

        try {
            SoundEngine.PlayResult result = Minecraft.getInstance()
                    .getSoundManager()
                    .play(currentInstance);

            if (result == SoundEngine.PlayResult.NOT_STARTED) {
                currentInstance = null;
                playbackFailed = true;
                startupGraceTicks = 0;
                statusMessage = "Minecraft could not start this track";
            } else if (result == SoundEngine.PlayResult.STARTED_SILENTLY) {
                statusMessage = "Started silently — check the Music volume setting";
            } else {
                statusMessage = "Playing";
            }
        } catch (RuntimeException exception) {
            currentInstance = null;
            playbackFailed = true;
            startupGraceTicks = 0;
            statusMessage = "Playback error — check latest.log";
            LOGGER.error("Could not start track {}", track.displayName(), exception);
        }
    }

    public static void pause() {
        if (currentInstance == null || paused) {
            return;
        }
        elapsedBeforePauseMillis = getElapsedMillis();
        paused = true;
        statusMessage = "Paused";
        pauseChannelWhenAvailable();
    }

    public static void resume() {
        if (currentInstance == null || !paused) {
            return;
        }

        ChannelAccess.ChannelHandle handle = getCurrentChannel();
        if (handle != null && !handle.isStopped()) {
            handle.execute(channel -> channel.unpause());
        }

        paused = false;
        startedAtNanos = System.nanoTime();
        statusMessage = "Playing";
    }

    public static void togglePause() {
        if (paused) {
            resume();
        } else {
            pause();
        }
    }

    public static void toggleShuffle() {
        shuffleEnabled = !shuffleEnabled;
    }

    public static boolean isShuffleEnabled() {
        return shuffleEnabled;
    }

    public static void stop() {
        playbackGeneration++;
        if (currentInstance != null) {
            Minecraft.getInstance().getSoundManager().stop(currentInstance);
        }
        currentInstance = null;
        currentTrack = null;
        paused = false;
        playbackFailed = false;
        startupGraceTicks = 0;
        startedAtNanos = 0L;
        elapsedBeforePauseMillis = 0L;
        durationMillis = 0L;
        statusMessage = "Stopped";
    }

    /** Called every client tick, including while the player screen is closed. */
    public static void tick() {
        if (currentInstance == null) {
            return;
        }

        if (paused) {
            pauseChannelWhenAvailable();
            return;
        }

        if (startupGraceTicks > 0) {
            startupGraceTicks--;
            return;
        }

        SoundManager manager = Minecraft.getInstance().getSoundManager();
        if (!manager.isActive(currentInstance)) {
            playbackGeneration++;
            MusicTrack finishedTrack = currentTrack;
            long elapsed = getElapsedMillis();
            long expectedDuration = durationMillis;

            currentInstance = null;
            currentTrack = null;
            paused = false;
            startedAtNanos = 0L;
            elapsedBeforePauseMillis = 0L;
            durationMillis = 0L;

            // A missing/failed stream should not look like a successful short song.
            if (expectedDuration > 0L && elapsed + 1500L < expectedDuration) {
                playbackFailed = true;
                statusMessage = "Playback stopped early — check latest.log";
                return;
            }

            statusMessage = "Finished";
            if (shuffleEnabled && !trackPool.isEmpty()) {
                play(pickRandomTrack(finishedTrack));
            }
        }
    }

    private static MusicTrack pickRandomTrack(MusicTrack justFinished) {
        if (trackPool.size() <= 1) {
            return trackPool.isEmpty() ? null : trackPool.get(0);
        }

        List<MusicTrack> candidates = new ArrayList<>(trackPool.size() - 1);
        for (MusicTrack candidate : trackPool) {
            if (!candidate.equals(justFinished)) {
                candidates.add(candidate);
            }
        }

        if (candidates.isEmpty()) {
            return justFinished;
        }
        return candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
    }

    private static void pauseChannelWhenAvailable() {
        ChannelAccess.ChannelHandle handle = getCurrentChannel();
        if (handle != null && !handle.isStopped()) {
            handle.execute(channel -> channel.pause());
        }
    }

    private static ChannelAccess.ChannelHandle getCurrentChannel() {
        if (currentInstance == null) {
            return null;
        }

        SoundManager manager = Minecraft.getInstance().getSoundManager();
        SoundEngine engine = ((SoundManagerAccessor) (Object) manager).mcjukebox$getSoundEngine();
        Map<SoundInstance, ChannelAccess.ChannelHandle> channels =
                ((SoundEngineAccessor) (Object) engine).mcjukebox$getInstanceToChannel();
        return channels.get(currentInstance);
    }

    public static MusicTrack getCurrentTrack() {
        return currentTrack;
    }

    public static boolean isPaused() {
        return paused;
    }

    public static boolean isPlaybackFailed() {
        return playbackFailed;
    }

    public static String getStatusMessage() {
        return statusMessage;
    }

    public static boolean isPlaying() {
        return currentInstance != null && (paused
                || Minecraft.getInstance().getSoundManager().isActive(currentInstance));
    }

    public static long getDurationMillis() {
        return durationMillis;
    }

    public static long getElapsedMillis() {
        if (currentTrack == null) {
            return 0L;
        }

        long elapsed = elapsedBeforePauseMillis;
        if (!paused && currentInstance != null && startedAtNanos != 0L) {
            elapsed += Math.max(0L, (System.nanoTime() - startedAtNanos) / 1_000_000L);
        }

        long duration = durationMillis;
        return duration > 0L ? Math.min(elapsed, duration) : elapsed;
    }

    public static long getRemainingMillis() {
        long duration = durationMillis;
        if (duration <= 0L) {
            return 0L;
        }
        return Math.max(0L, duration - getElapsedMillis());
    }
}
