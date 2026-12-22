package teddy.director.client.screen.ingame;

import imgui.ImGui;
import imgui.type.ImBoolean;
import imgui.type.ImLong;
import teddy.director.client.DirectorClient;
import teddy.director.client.screen.window.timeline.TimelineWindow;
import teddy.director.client.utils.imgui.ImGuiColors;

import java.time.Duration;

public class InGameHUD {
    private boolean open = false;
    private Mode mode = Mode.NONE;

    private boolean playerPathRecordingCountingDown = false;
    private int playerPathCountdownTicks = 0;
    private boolean recordingPlayerPath = false;
    private long startedRecordingPlayerPathAt = 0;

    private final ImBoolean shouldSaveBSChanges = new ImBoolean(true);
    private final ImBoolean runPlayback = new ImBoolean(false);
    private final ImLong startPlaybackAt = new ImLong(0);
    private final int[] playerPathCountdownLengthSec = new int[]{ DirectorClient.playerPathCountdownSec };

    public void tick() {
        if (playerPathRecordingCountingDown)
            playerPathCountdownTicks--;
    }

    public void draw() {
        if (!open) return;

        if (mode == Mode.REC_PLAYER_PATH)
            drawPlayerPathRecordingHUD();
    }

    public void closeAll() {
        open = false;
        mode = Mode.NONE;
    }

    public boolean isOpen() {
        return open;
    }

    public Mode getMode() {
        return mode;
    }

    private void drawPlayerPathRecordingHUD() {
        ImGui.begin("Recording Player Path");

        if (DirectorClient.isRecordingPlayerPath) {
            playerPathRecordingCountingDown = false;

            Duration elapsed = Duration.ofNanos(System.nanoTime() - startedRecordingPlayerPathAt);
            ImGui.textColored(255, 0, 0, 255, "RECORDING (%02d:%02d:%03d)".formatted(
                    elapsed.toMinutes(),
                    elapsed.toSecondsPart(),
                    elapsed.toMillisPart()
            ));
        }
        else if (playerPathRecordingCountingDown) {
            ImGui.textColored(ImGuiColors.WARN_TEXT, "Starting in: %02d seconds".formatted(playerPathCountdownTicks / 20));
        }
        else {
            ImGui.text("Not recording");
        }

        ImGui.separatorText("Settings");

        if (recordingPlayerPath)
            ImGui.beginDisabled();

        ImGui.checkbox("Save block changes ?", shouldSaveBSChanges);

        ImGui.checkbox("Run playback ?", runPlayback);
        if (runPlayback.get()) {
            ImGui.indent();
            ImGui.inputScalar("Start playback at", startPlaybackAt);
            if (ImGui.button("Copy playhead position"))
                startPlaybackAt.set(TimelineWindow.playhead.getMs());
            ImGui.unindent();
        }

        ImGui.dragInt("Countdown duration (seconds)", playerPathCountdownLengthSec, 0.01f, 0, 10);

        if (recordingPlayerPath)
            ImGui.endDisabled();

        ImGui.separatorText("Shortcuts");
        ImGui.text("Press Ctrl+F12 to Start/Stop recording");
        ImGui.text("Press Ctrl+Esc to exit recording mode (only works if not currently recording)");

        ImGui.end();
    }

    public void playerPathRecordingCountdown() {
        playerPathRecordingCountingDown = true;
        playerPathCountdownTicks = DirectorClient.playerPathCountdownSec * 20;
    }

    public void playerPathRecordingStarted() {
        recordingPlayerPath = true;
        startedRecordingPlayerPathAt = System.nanoTime();
    }

    public void playerPathRecordingEnded() {
        open = false;
        mode = Mode.NONE;
        startedRecordingPlayerPathAt = 0;
        recordingPlayerPath = false;

        playerPathRecordingCountingDown = false;
        playerPathCountdownTicks = 0;
    }

    public void enterPlayerPathRecordingMode() {
        open = true;
        mode = Mode.REC_PLAYER_PATH;
    }

    public boolean getShouldSaveBSChanges() {
        return shouldSaveBSChanges.get();
    }

    public boolean getRunPlayback() {
        return runPlayback.get();
    }

    public long getStartPlaybackAt() {
        return startPlaybackAt.get();
    }

    public int getPlayerPathCountdownLengthSec() {
        return playerPathCountdownLengthSec[0];
    }

    public enum Mode {
        NONE,
        REC_PLAYER_PATH,
    }
}
