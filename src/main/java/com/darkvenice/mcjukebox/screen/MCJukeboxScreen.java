package com.darkvenice.mcjukebox.screen;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.darkvenice.mcjukebox.audio.PlaybackController;
import com.darkvenice.mcjukebox.track.MusicTrack;
import com.darkvenice.mcjukebox.track.TrackLibrary;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Searchable music player configured through Mod Menu. */
public final class MCJukeboxScreen extends Screen {
    private static final Logger LOGGER = LoggerFactory.getLogger("Minecraft X Spotify");
    private static final int ROW_HEIGHT = 24;

    private final Screen parent;
    private final List<MusicTrack> tracks;

    private String query = "";
    private int selectedIndex;
    private int scrollOffset;
    private int listLeft;
    private int listTop;
    private int listRight;
    private int listBottom;

    private EditBox searchBox;
    private Button pauseButton;
    private Button shuffleButton;

    public MCJukeboxScreen(Screen parent) {
        super(Component.literal("Minecraft X Spotify"));
        this.parent = parent;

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
        listLeft = 28;
        listTop = 88;
        listRight = width - 28;
        listBottom = height - 146;

        searchBox = new EditBox(font, width / 2 - 170, 56, 340, 20,
                Component.literal("Search tracks"));
        searchBox.setHint(Component.literal("Search songs and discs..."));
        searchBox.setValue(query);
        searchBox.setResponder(value -> {
            query = value;
            scrollOffset = 0;
            selectedIndex = 0;
        });
        addRenderableWidget(searchBox);

        int totalWidth = Math.min(540, width - 28);
        int gap = 5;
        int buttonWidth = Math.max(48, (totalWidth - gap * 5) / 6);
        int controlsWidth = buttonWidth * 6 + gap * 5;
        int x = (width - controlsWidth) / 2;
        int y = height - 36;

        addRenderableWidget(Button.builder(Component.literal("Prev"), button -> skip(-1))
                .bounds(x, y, buttonWidth, 22).build());
        x += buttonWidth + gap;

        addRenderableWidget(Button.builder(Component.literal("Play"), button -> playSelected())
                .bounds(x, y, buttonWidth, 22).build());
        x += buttonWidth + gap;

        pauseButton = addRenderableWidget(Button.builder(Component.literal("Pause"), button -> {
            PlaybackController.togglePause();
            updateButtons();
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
            updateButtons();
        }).bounds(x, y, buttonWidth, 22).build());

        scrollOffset = clampScroll(scrollOffset);
        updateButtons();
    }

    @Override
    public void tick() {
        super.tick();
        updateButtons();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        graphics.centeredText(font, title, width / 2, 18, 0xFFFFFFFF);
        graphics.centeredText(font,
                Component.literal("VANILLA SOUNDTRACK  •  MUSIC DISCS & BACKGROUND MUSIC"),
                width / 2, 38, 0xFF9AA9C0);

        List<MusicTrack> visibleTracks = filteredTracks();
        scrollOffset = clampScroll(scrollOffset, visibleTracks.size());

        graphics.fill(listLeft, listTop, listRight, listBottom, 0xD010151F);
        graphics.fill(listLeft, listTop, listRight, listTop + 1, 0xFF42536B);
        graphics.fill(listLeft, listBottom - 1, listRight, listBottom, 0xFF42536B);
        graphics.fill(listLeft, listTop, listLeft + 1, listBottom, 0xFF42536B);
        graphics.fill(listRight - 1, listTop, listRight, listBottom, 0xFF42536B);

        int rows = visibleRows();
        graphics.enableScissor(listLeft + 1, listTop + 1, listRight - 1, listBottom - 1);
        for (int row = 0; row < rows; row++) {
            int index = scrollOffset + row;
            if (index >= visibleTracks.size()) {
                break;
            }

            MusicTrack track = visibleTracks.get(index);
            int rowTop = listTop + 1 + row * ROW_HEIGHT;
            int rowBottom = rowTop + ROW_HEIGHT;
            boolean hovered = mouseX >= listLeft && mouseX < listRight
                    && mouseY >= rowTop && mouseY < rowBottom;

            if (index == selectedIndex) {
                graphics.fill(listLeft + 2, rowTop, listRight - 2, rowBottom, 0xFF263F60);
            } else if (hovered) {
                graphics.fill(listLeft + 2, rowTop, listRight - 2, rowBottom, 0x663F5268);
            }

            graphics.text(font, Component.literal(track.displayName()),
                    listLeft + 10, rowTop + 7, 0xFFEAF0F8, false);
            graphics.text(font, Component.literal(track.type().label()),
                    listRight - 122, rowTop + 7, 0xFF9DAEC4, false);
        }
        graphics.disableScissor();

        graphics.text(font, Component.literal(visibleTracks.size() + " TRACKS"),
                listLeft + 4, listBottom + 7, 0xFF9DAEC4, false);
        if (visibleTracks.isEmpty()) {
            graphics.centeredText(font, Component.literal("No tracks match your search."),
                    width / 2, listTop + 20, 0xFFB7C4D5);
        }

        MusicTrack current = PlaybackController.getCurrentTrack();
        String nowPlaying = current == null ? "Nothing playing" : current.displayName();
        graphics.text(font, Component.literal("NOW PLAYING"), 28, height - 130, 0xFF8EA6C8, false);
        graphics.text(font, Component.literal(nowPlaying), 28, height - 114, 0xFFFFFFFF, false);

        String status = PlaybackController.getStatusMessage();
        int statusX = Math.max(28, width - 28 - font.width(status));
        graphics.text(font, Component.literal(status), statusX, height - 130, 0xFF9DAEC4, false);

        long duration = PlaybackController.getDurationMillis();
        long elapsed = PlaybackController.getElapsedMillis();
        long remaining = PlaybackController.getRemainingMillis();
        int barX = 28;
        int barY = height - 91;
        int barWidth = width - 56;

        graphics.fill(barX, barY, barX + barWidth, barY + 5, 0xFF283546);
        if (duration > 0L) {
            int filled = (int) Math.min(barWidth, elapsed * barWidth / duration);
            graphics.fill(barX, barY, barX + filled, barY + 5, 0xFF55B9A8);
        }

        graphics.text(font, Component.literal(formatTime(elapsed)),
                barX, barY + 10, 0xFFDCE5EF, false);
        String rightTime = duration > 0L ? "-" + formatTime(remaining) : "--:--";
        graphics.text(font, Component.literal(rightTime),
                barX + barWidth - font.width(rightTime), barY + 10, 0xFFDCE5EF, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();

        if (event.button() == 0 && mouseX >= listLeft && mouseX < listRight
                && mouseY >= listTop && mouseY < listBottom) {
            int row = (int) ((mouseY - listTop - 1) / ROW_HEIGHT);
            int clickedIndex = scrollOffset + row;
            List<MusicTrack> visibleTracks = filteredTracks();
            if (clickedIndex >= 0 && clickedIndex < visibleTracks.size()) {
                selectedIndex = clickedIndex;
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
        // Playback continues after closing the Mod Menu Configure screen.
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private List<MusicTrack> filteredTracks() {
        String normalizedQuery = query.toLowerCase(Locale.ROOT).trim();
        if (normalizedQuery.isEmpty()) {
            return tracks;
        }

        return tracks.stream()
                .filter(track -> track.displayName().toLowerCase(Locale.ROOT).contains(normalizedQuery)
                        || track.audioId().toString().toLowerCase(Locale.ROOT).contains(normalizedQuery)
                        || track.type().label().toLowerCase(Locale.ROOT).contains(normalizedQuery))
                .collect(Collectors.toList());
    }

    private void playSelected() {
        List<MusicTrack> visibleTracks = filteredTracks();
        if (visibleTracks.isEmpty()) {
            return;
        }

        selectedIndex = Math.max(0, Math.min(selectedIndex, visibleTracks.size() - 1));
        PlaybackController.play(visibleTracks.get(selectedIndex));
    }

    private void skip(int direction) {
        List<MusicTrack> visibleTracks = filteredTracks();
        if (visibleTracks.isEmpty()) {
            return;
        }

        MusicTrack current = PlaybackController.getCurrentTrack();
        int baseIndex = current == null ? selectedIndex : visibleTracks.indexOf(current);
        if (baseIndex < 0) {
            baseIndex = selectedIndex;
        }

        selectedIndex = Math.floorMod(baseIndex + direction, visibleTracks.size());
        PlaybackController.play(visibleTracks.get(selectedIndex));
        keepSelectedVisible(visibleTracks.size());
    }

    private void keepSelectedVisible(int count) {
        int rows = visibleRows();
        if (selectedIndex < scrollOffset) {
            scrollOffset = selectedIndex;
        } else if (selectedIndex >= scrollOffset + rows) {
            scrollOffset = selectedIndex - rows + 1;
        }
        scrollOffset = clampScroll(scrollOffset, count);
    }

    private int visibleRows() {
        return Math.max(1, (listBottom - listTop - 2) / ROW_HEIGHT);
    }

    private int clampScroll(int value) {
        return clampScroll(value, filteredTracks().size());
    }

    private int clampScroll(int value, int count) {
        return Math.max(0, Math.min(value, Math.max(0, count - visibleRows())));
    }

    private void updateButtons() {
        if (pauseButton != null) {
            pauseButton.setMessage(Component.literal(PlaybackController.isPaused() ? "Resume" : "Pause"));
            pauseButton.active = PlaybackController.getCurrentTrack() != null;
        }
        if (shuffleButton != null) {
            shuffleButton.setMessage(Component.literal(PlaybackController.isShuffleEnabled()
                    ? "Shuffle: ON" : "Shuffle: OFF"));
            shuffleButton.active = !tracks.isEmpty();
        }
    }

    private String formatTime(long millis) {
        long seconds = Math.max(0L, millis / 1000L);
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60L, seconds % 60L);
    }
}
