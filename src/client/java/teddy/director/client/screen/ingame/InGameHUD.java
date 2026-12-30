package teddy.director.client.screen.ingame;

import com.mojang.blaze3d.pipeline.RenderTarget;
import foundry.imgui.api.ImGuiTextureProvider;
import imgui.ImGui;
import imgui.ImGuiViewport;
import imgui.flag.ImGuiStyleVar;
import imgui.type.ImBoolean;
import imgui.type.ImLong;
import net.minecraft.client.Minecraft;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.MovieData;
import teddy.director.client.rendering.RenderCamera;
import teddy.director.client.playback.ScenePlaybackController;
import teddy.director.client.screen.window.timeline.TimelineWindow;
import teddy.director.client.utils.imgui.ImGuiColors;
import teddy.director.client.utils.imgui.ImGuiRendering;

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
    private final ImBoolean recordSound = new ImBoolean(false);
    private final float[] soundRecordRadius = new float[]{ 10 };
    private final int[] playerPathCountdownLengthSec = new int[]{ DirectorClient.getPlayerPathCountdownSec() };

    private long totalMovieLength = 0;
    private long renderedScenesMs = 0;
    public boolean mergingAudio = false;

    public void tick() {
        if (playerPathRecordingCountingDown)
            playerPathCountdownTicks--;
    }

    public void draw() {
        if (!open) return;

        if (mode == Mode.REC_PLAYER_PATH)
            drawPlayerPathRecordingHUD();
        else if (mode == Mode.RENDERING_MOVIE)
            drawRenderingMovieHUD();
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
        if (!ImGui.begin("Recording Player Path")) {
            ImGui.end();
            return;
        }

        if (DirectorClient.isRecordingPlayerPath()) {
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

        ImGui.separator();

        ImGui.checkbox("Run playback ?", runPlayback);
        if (runPlayback.get()) {
            ImGui.indent();
            ImGui.inputScalar("Start playback at", startPlaybackAt);
            if (ImGui.button("Copy playhead position"))
                startPlaybackAt.set(TimelineWindow.playhead.getMs());
            ImGui.unindent();
        }

        ImGui.separator();

        ImGui.checkbox("Record sound ?", recordSound);
        if (recordSound.get()) {
            ImGui.indent();
            ImGui.dragFloat("Record radius (blocks)", soundRecordRadius, 0.01f, 1, 100);
            ImGui.unindent();
        }

        ImGui.separator();

        ImGui.dragInt("Countdown duration (seconds)", playerPathCountdownLengthSec, 0.01f, 0, 10);

        if (recordingPlayerPath)
            ImGui.endDisabled();

        ImGui.separatorText("Shortcuts");
        ImGui.text("Press Ctrl+F12 to Start/Stop recording");
        ImGui.text("Press Ctrl+Esc to exit recording mode (only works if not currently recording)");

        ImGui.end();
    }

    private void drawRenderingMovieHUD() {
        ScenePlaybackController controller = DirectorClient.getScenePlaybackController();
        renderedScenesMs += controller.getRenderDelta();

        ImGuiViewport viewport = ImGui.getMainViewport();
        ImGui.getBackgroundDrawList().addRectFilled(
                0, 0,
                viewport.getSizeX(), viewport.getSizeY(),
                ImGuiColors.GRAY_BG_COLOR
        );

        if (ImGui.begin("Render Movie")) {
            if (mergingAudio) {
                int dots = (int) (ImGui.getTime() * 3) % 3 + 1;
                ImGui.text("Merging audio into video" + ".".repeat(dots));
            }
            else {
                int fps = Minecraft.getInstance().getFps();
                ImGui.text("FPS: %d (ft: %.03fms)".formatted(fps, (float)1/fps));

                ImGui.separatorText("Movie");
                ImGui.text("Movie : %.03fs/%.03fs".formatted((float)renderedScenesMs/1000, (float)totalMovieLength/1000));
                ImGui.progressBar((float)renderedScenesMs/totalMovieLength, -1f, 0f, "###progressbar");

                ImGui.separatorText("Scenes");

                ImGui.text("Rendered scenes: %d/%d".formatted(DirectorClient.getNumRenderedScenes(), DirectorClient.currentMovie.scenes.size()));

                if (DirectorClient.currentScene != null) {
                    ImGui.text("Scene \"%s\": %.03fs/%.03fs".formatted(
                            DirectorClient.currentScene.name,
                            (float)controller.getCurrMs()/1000,
                            (float)controller.getLastMs()/1000)
                    );
                    ImGui.progressBar((float)controller.getCurrMs()/controller.getLastMs(), -1f, 0f, "###progressbar");
                }

                ImGui.separator();

                if (ImGui.button("Cancel rendering"))
                    DirectorClient.stopRendering();
            }
        }
        ImGui.end();

        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 0, 0);
        if (ImGui.begin("Render camera preview")) {
            RenderCamera renderCam = DirectorClient.renderState.renderCamera;
            ImGuiTextureProvider tex = renderCam.getColorTex();
            RenderTarget renderTarget = renderCam.getRenderTarget();

            ImGuiRendering.drawTexture(tex, renderTarget.width, renderTarget.height, ImGui.getContentRegionAvail());
        }
        ImGui.end();
        ImGui.popStyleVar();
    }

    public void playerPathRecordingCountdown() {
        playerPathRecordingCountingDown = true;
        playerPathCountdownTicks = DirectorClient.getPlayerPathCountdownSec() * 20;
    }

    public void playerPathRecordingStarted() {
        playerPathRecordingCountingDown = false;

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

    public void enterRenderingMovieMode(MovieData movie) {
        open = true;
        mode = Mode.RENDERING_MOVIE;

        if (movie != null)
            totalMovieLength = movie.getTotalLengthMs();
    }

    public void exitRenderingMovieMode() {
        open = false;
        mode = Mode.NONE;

        renderedScenesMs = 0;
        totalMovieLength = 0;
    }

    public boolean shouldSaveBSChanges() {
        return shouldSaveBSChanges.get();
    }

    public boolean shouldRunPlayback() {
        return runPlayback.get();
    }

    public long getStartPlaybackAt() {
        return startPlaybackAt.get();
    }

    public int getPlayerPathCountdownLengthSec() {
        return playerPathCountdownLengthSec[0];
    }

    public boolean shouldRecordSound() {
        return recordSound.get();
    }

    public float getSoundRecordRadius() {
        return soundRecordRadius[0];
    }

    public enum Mode {
        NONE,
        REC_PLAYER_PATH,
        RENDERING_MOVIE,
    }
}
