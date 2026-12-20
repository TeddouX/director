package teddy.director.client.screen.ingame;

import imgui.ImGui;
import imgui.type.ImBoolean;
import teddy.director.client.DirectorClient;

public class InGameHUD {
    private boolean open = false;
    private Mode mode = Mode.NONE;

    private final ImBoolean shouldSaveBSChanges = new ImBoolean(false);

    public void draw() {
        if (!open) return;

        if (mode == Mode.REC_PLAYER_PATH)
            drawPlayerPathRecordingHUD();
    }

    public void togglePlayerPathRecordingMode() {
        open = !open;
        mode = mode == Mode.REC_PLAYER_PATH ? Mode.NONE : Mode.REC_PLAYER_PATH;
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

        if (DirectorClient.isRecordingPlayerPath)
            ImGui.textColored(255, 0, 0, 255, "RECORDING");
        else
            ImGui.text("Not recording");

        ImGui.separatorText("Settings");
        ImGui.checkbox("Should save BlockState changes", shouldSaveBSChanges);

        ImGui.separatorText("Shortcuts");
        ImGui.text("Press Ctrl+F12 to Start/Stop recording");
        ImGui.text("Press Ctrl+Esc to exit recording mode (only works if not currently recording)");

        ImGui.end();
    }

    public boolean getShouldSaveBSChanges() {
        return shouldSaveBSChanges.get();
    }

    public enum Mode {
        NONE,
        REC_PLAYER_PATH,
    }
}
