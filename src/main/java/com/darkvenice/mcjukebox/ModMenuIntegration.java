package com.darkvenice.mcjukebox;

import com.darkvenice.mcjukebox.screen.MCJukeboxScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.minecraft.client.gui.screens.Screen;

/** Adds the music player as this mod's Configure screen in Mod Menu. */
public final class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return MCJukeboxScreen::new;
    }
}
