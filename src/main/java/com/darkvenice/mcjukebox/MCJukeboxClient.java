package com.darkvenice.mcjukebox;

import com.darkvenice.mcjukebox.audio.PlaybackController;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** Client entry point. MC Jukebox intentionally registers no keybinds or HUD elements. */
public final class MCJukeboxClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Keep track-completion state accurate even when the Mod Menu screen is closed.
        // This callback creates no on-screen UI and does not register a keybind.
        ClientTickEvents.END_CLIENT_TICK.register(client -> PlaybackController.tick());
    }
}
