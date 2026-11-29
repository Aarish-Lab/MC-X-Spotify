package com.darkvenice.mcjukebox.audio;

import com.darkvenice.mcjukebox.track.MusicTrack;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.sounds.SoundSource;

/** Plays the exact Sound file selected in the jukebox instead of a random sibling. */
public final class SelectedTrackSoundInstance extends AbstractSoundInstance {
    private final net.minecraft.client.resources.sounds.Sound selectedSound;

    public SelectedTrackSoundInstance(MusicTrack track) {
        super(track.eventId(), SoundSource.MUSIC, SoundInstance.createUnseededRandom());
        this.selectedSound = track.sound();
        this.volume = 1.0F;
        this.pitch = 1.0F;
        this.looping = false;
        this.relative = true;
        this.attenuation = SoundInstance.Attenuation.NONE;
    }

    @Override
    public WeighedSoundEvents resolve(SoundManager soundManager) {
        // Resolve the parent event as vanilla expects, then replace its random choice
        // with the concrete audio resource selected in the MC Jukebox playlist.
        WeighedSoundEvents parent = super.resolve(soundManager);
        if (parent != null) {
            this.sound = this.selectedSound;
        }
        return parent;
    }
}
