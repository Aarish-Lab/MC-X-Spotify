package com.darkvenice.mcjukebox.audio;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import com.darkvenice.mcjukebox.mixin.SoundEngineAccessor;
import com.darkvenice.mcjukebox.mixin.SoundManagerAccessor;
import com.darkvenice.mcjukebox.track.MusicTrack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;

/** Owns MC Jukebox playback, including shuffle-on-track-completion. */
public final class PlaybackController {
    private static MusicTrack currentTrack;
    private static SelectedTrackSoundInstance currentInstance;
    private static List<MusicTrack> trackPool = List.of();
    private static boolean paused;
    private static boolean shuffleEnabled;
    private static int startupGraceTicks;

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
        currentInstance = new SelectedTrackSoundInstance(track);
        currentTrack = track;
        paused = false;
        startupGraceTicks = 40;
        Minecraft.getInstance().getSoundManager().play(currentInstance);
    }

    public static void pause() {
        if (currentInstance == null || paused) {
            return;
        }
        paused = true;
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
        if (currentInstance != null) {
            Minecraft.getInstance().getSoundManager().stop(currentInstance);
        }
        currentInstance = null;
        currentTrack = null;
        paused = false;
        startupGraceTicks = 0;
    }

    /** Called on the client tick, including when the Mod Menu screen is closed. */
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

        if (!Minecraft.getInstance().getSoundManager().isActive(currentInstance)) {
            MusicTrack finishedTrack = currentTrack;
            currentInstance = null;
            currentTrack = null;
            paused = false;

            if (shuffleEnabled && !trackPool.isEmpty()) {
                play(pickRandomTrack(finishedTrack));
            }
        }
    }

    private static MusicTrack pickRandomTrack(MusicTrack justFinished) {
        if (trackPool.size() <= 1) {
            return trackPool.get(0);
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

    public static boolean isPlaying() {
        return currentInstance != null && (paused
                || Minecraft.getInstance().getSoundManager().isActive(currentInstance));
    }
}
