package com.darkvenice.mcjukebox.screen;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.darkvenice.mcjukebox.audio.PlaybackController;
import com.darkvenice.mcjukebox.track.MusicTrack;
import com.darkvenice.mcjukebox.track.TrackLibrary;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Music-player screen. It is only constructed by the Mod Menu Configure factory. */
public final class MCJukeboxScreen extends Screen {
    private static final Logger LOGGER = LoggerFactory.getLogger("MC Jukebox");
    private static final int ROW_HEIGHT = 24;
    private static final int LIST_MARGIN_X = 36;
    private static final int LIST_TOP = 62;

    private final Screen parent;
    private final List<MusicTrack> tracks;

    private int selectedIndex;
    private int scrollOffset;
    private int listLeft;
    private int listTop;
    private int listRight;
    private int listBottom;
    private Button pauseButton;
    private Button shuffleButton;

    public MCJukeboxScreen(Screen parent) {
        super(Component.literal("MC Jukebox"));
        this.parent = parent;

        // Mod Menu catches exceptions thrown by a config-screen factory and displays
        // its warning icon. Keep the factory safe: a sound-registry discovery problem
        // should be logged and shown as an empty playlist, not prevent the screen opening.
        List<MusicTrack> discovered;
        try {
            discovered = TrackLibrary.getTracks();
        } catch (Throwable error) {
            LOGGER.error("Could not discover vanilla music tracks; opening an empty player screen", error);
            discovered = List.of();
        }
        this.tracks = discovered;
        PlaybackController.setTrackPool(this.tracks);
    }

    @Override
    protected void init() {
        listLeft = LIST_MARGIN_X;
        listTop = LIST_TOP;
        listRight = width - LIST_MARGIN_X;
        listBottom = height - 118;

        int totalButtonWidth = Math.min(540, width - 24);
        int gap = 4;
        int buttonWidth = Math.max(48, (totalButtonWidth - gap * 5) / 6);
        int controlsWidth = buttonWidth * 6 + gap * 5;
        int x = (width - controlsWidth) / 2;
        int y = height - 38;

        addRenderableWidget(Button.builder(Component.literal("Prev"), button -> skip(-1))
                .bounds(x, y, buttonWidth, 22).build());
        x += buttonWidth + gap;

        addRenderableWidget(Button.builder(Component.literal("Play"), button -> playSelected())
                .bounds(x, y, buttonWidth, 22).build());
        x += buttonWidth + gap;

        pauseButton = addRenderableWidget(Button.builder(Component.literal("Pause"), button -> {
            PlaybackController.togglePause();
            updatePauseButton();
        }).bounds(x, y, buttonWidth, 22).build());
        x += buttonWidth + gap;

        addRenderableWidget(Button.builder(Component.literal("Stop"), button -> PlaybackController.stop())
                .bounds(x, y, buttonWidth, 22).build());
        x += buttonWidth + gap;

        addRenderableWidget(Button.builder(Component.literal("Next"), button -> skip(1))
                .bounds(x, y, buttonWidth, 22).build());
        x += buttonWidth + gap;

        shuffleButton = addRenderableWidget(Button.builder(Component.literal("Shuffle: OFF"), button -> {
            PlaybackController.toggleShuffle();
            updateShuffleButton();
        }).bounds(x, y, buttonWidth, 22).build());

        scrollOffset = clampScroll(scrollOffset);
        updatePauseButton();
        updateShuffleButton();
    }

    @Override
    public void tick() {
        super.tick();
        updatePauseButton();
        updateShuffleButton();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // Screen's implementation extracts the normal menu background and widgets.
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        graphics.centeredText(font, title, width / 2, 18, 0xFFFFFF);
        graphics.centeredText(font,
                Component.literal("Vanilla music discs and background tracks"),
                width / 2, 38, 0xA0A0A0);

        // Scrollable track list area.
        graphics.fill(listLeft, listTop, listRight, listBottom, 0xC0101018);
        graphics.fill(listLeft, listTop, listRight, listTop + 1, 0xFF606878);
        graphics.fill(listLeft, listBottom - 1, listRight, listBottom, 0xFF606878);
        graphics.fill(listLeft, listTop, listLeft + 1, listBottom, 0xFF606878);
        graphics.fill(listRight - 1, listTop, listRight, listBottom, 0xFF606878);

        int visibleRows = visibleRows();
        graphics.enableScissor(listLeft + 1, listTop + 1, listRight - 1, listBottom - 1);
        for (int row = 0; row < visibleRows; row++) {
            int index = scrollOffset + row;
            if (index >= tracks.size()) {
                break;
            }

            MusicTrack track = tracks.get(index);
            int rowTop = listTop + 1 + row * ROW_HEIGHT;
            int rowBottom = rowTop + ROW_HEIGHT;
            boolean hovered = mouseX >= listLeft && mouseX < listRight
                    && mouseY >= rowTop && mouseY < rowBottom;

            if (index == selectedIndex) {
                graphics.fill(listLeft + 2, rowTop, listRight - 2, rowBottom, 0xFF344C70);
            } else if (hovered) {
                graphics.fill(listLeft + 2, rowTop, listRight - 2, rowBottom, 0x663F5268);
            }

            int textY = rowTop + 7;
            graphics.text(font, Component.literal(track.displayName()),
                    listLeft + 10, textY, 0xFFE8EDF5, false);
            graphics.text(font, Component.literal(track.type().label()),
                    listRight - 112, textY, 0xFF9DAEC4, false);
        }
        graphics.disableScissor();

        graphics.centeredText(font, Component.literal(statusText()),
                width / 2, height - 88, 0xFFE0E0E0);

        if (tracks.isEmpty()) {
            graphics.centeredText(font,
                    Component.literal("No vanilla music tracks were found in the sound registry."),
                    width / 2, listTop + 16, 0xFFFF8080);
        } else {
            graphics.text(font, Component.literal((selectedIndex + 1) + " / " + tracks.size()),
                    listRight - 44, listBottom + 8, 0xFF9DAEC4, false);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (event.button() == 0 && mouseX >= listLeft && mouseX < listRight
                && mouseY >= listTop && mouseY < listBottom) {
            int row = (int) ((mouseY - listTop - 1) / ROW_HEIGHT);
            int clickedIndex = scrollOffset + row;
            if (clickedIndex >= 0 && clickedIndex < tracks.size()) {
                selectedIndex = clickedIndex;
                keepSelectedVisible();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (mouseX >= listLeft && mouseX < listRight
                && mouseY >= listTop && mouseY < listBottom) {
            int movement = verticalAmount > 0 ? -3 : verticalAmount < 0 ? 3 : 0;
            scrollOffset = clampScroll(scrollOffset + movement);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void onClose() {
        // Playback intentionally continues when the Configure screen is closed.
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void playSelected() {
        if (tracks.isEmpty()) {
            return;
        }
        selectedIndex = Math.max(0, Math.min(selectedIndex, tracks.size() - 1));
        PlaybackController.play(tracks.get(selectedIndex));
    }

    private void skip(int direction) {
        if (tracks.isEmpty()) {
            return;
        }
        MusicTrack current = PlaybackController.getCurrentTrack();
        int baseIndex = current == null ? selectedIndex : tracks.indexOf(current);
        if (baseIndex < 0) {
            baseIndex = selectedIndex;
        }
        selectedIndex = Math.floorMod(baseIndex + direction, tracks.size());
        PlaybackController.play(tracks.get(selectedIndex));
        keepSelectedVisible();
    }

    private void keepSelectedVisible() {
        int rows = visibleRows();
        if (selectedIndex < scrollOffset) {
            scrollOffset = selectedIndex;
        } else if (selectedIndex >= scrollOffset + rows) {
            scrollOffset = selectedIndex - rows + 1;
        }
        scrollOffset = clampScroll(scrollOffset);
    }

    private int visibleRows() {
        return Math.max(1, (listBottom - listTop - 2) / ROW_HEIGHT);
    }

    private int clampScroll(int value) {
        return Math.max(0, Math.min(value, Math.max(0, tracks.size() - visibleRows())));
    }

    private String statusText() {
        MusicTrack current = PlaybackController.getCurrentTrack();
        if (current == null) {
            return "Now playing: Nothing";
        }
        if (PlaybackController.isPaused()) {
            return "Paused: " + current.displayName();
        }
        if (PlaybackController.isPlaying()) {
            return "Now playing: " + current.displayName();
        }
        return "Loading: " + current.displayName();
    }

    private void updatePauseButton() {
        if (pauseButton != null) {
            pauseButton.setMessage(Component.literal(PlaybackController.isPaused() ? "Resume" : "Pause"));
            pauseButton.active = PlaybackController.getCurrentTrack() != null;
        }
    }

    private void updateShuffleButton() {
        if (shuffleButton != null) {
            shuffleButton.setMessage(Component.literal(PlaybackController.isShuffleEnabled()
                    ? "Shuffle: ON" : "Shuffle: OFF"));
            shuffleButton.active = !tracks.isEmpty();
        }
    }
}
