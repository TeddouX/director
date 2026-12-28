package teddy.director.client.screen.window.timeline;

import imgui.ImColor;
import imgui.ImDrawList;
import imgui.ImGui;
import imgui.ImVec2;
import imgui.flag.ImGuiMouseButton;
import imgui.flag.ImGuiMouseCursor;
import teddy.director.client.DirectorClient;
import teddy.director.client.rendering.controller.ScenePlaybackController;
import teddy.director.client.screen.DirectorScreen;
import teddy.director.client.utils.imgui.ImGuiColors;

public class TimelinePlayhead {
    private static final int PLAYHEAD_COLOR = ImColor.rgba(255, 80, 80, 255);
    private static final float PLAYHEAD_WIDTH = 2;
    public static final float DRAGGABLE_AREA_HEIGHT = 15;

    private long playheadMs = 0;
    public boolean isMovingPlayhead = false;

    public TimelinePlayhead() {}

    public long getMs() {
        return playheadMs;
    }

    public void setMs(long ms) {
        playheadMs = ms;
    }

    public void reset() {
        playheadMs = 0;
        isMovingPlayhead = false;
    }

    public void draw(ImDrawList dl, ImVec2 windowOrigin, ImVec2 windowSize) {
        handleMove(windowOrigin, windowSize);
        drawPlayhead(dl, windowOrigin, windowSize);
    }

    private void handleMove(ImVec2 windowOrigin, ImVec2 windowSize) {
        long oPlayheadMs = playheadMs;
        playheadMs = TimelineWindow.clampMsToVisible(playheadMs, windowOrigin, windowSize);

        if (isMovingPlayhead && ImGui.isMouseReleased(ImGuiMouseButton.Left)) {
            isMovingPlayhead = false;
            ImGui.setMouseCursor(ImGuiMouseCursor.Arrow);
        }

        boolean mouseIsInDraggableArea = TimelineWindow.mouseIsInRect(
                TimelineWindow.tracks.startPosX, windowOrigin.y,
                windowSize.x + windowOrigin.x, DRAGGABLE_AREA_HEIGHT + windowOrigin.y
        );

        boolean canDrag = !TimelineWindow.tracks.isMovingKf && !DirectorScreen.uiBusyLastFrame;

        ScenePlaybackController playbackController = DirectorClient.getScenePlaybackController();
        if (playbackController.playbackRunning()) {
            playheadMs = playbackController.playbackCurrMilli();
        }
        else if (isMovingPlayhead || (mouseIsInDraggableArea && canDrag)) {
            ImGui.setMouseCursor(ImGuiMouseCursor.ResizeEW);

            if (ImGui.isMouseDown(ImGuiMouseButton.Left)) {
                isMovingPlayhead = true;

                float mouseX = TimelineWindow.mousePos.x;
                playheadMs = TimelineWindow.xToMsClampedToVisible(mouseX, windowOrigin, windowSize);
                if (oPlayheadMs != playheadMs)
                    playbackController.updateAtMs(playheadMs);
            }
        }
    }

    private void drawPlayhead(ImDrawList dl, ImVec2 windowOrigin, ImVec2 windowSize) {
        float playheadX = TimelineWindow.msToX(playheadMs);
        if (playheadX < TimelineWindow.tracks.startPosX || playheadX > windowOrigin.x + windowSize.x)
            return;

        if (!DirectorClient.currentTimeline.targets.isEmpty()) {
            dl.addLine(
                    playheadX, windowOrigin.y,
                    playheadX, TimelineWindow.tracks.endPosY,
                    ImGuiColors.withAlpha(PLAYHEAD_COLOR),
                    PLAYHEAD_WIDTH
            );
        }

        dl.addTriangleFilled(
                playheadX - 6, windowOrigin.y,
                playheadX + 6, windowOrigin.y,
                playheadX, windowOrigin.y + 10,
                ImGuiColors.withAlpha(PLAYHEAD_COLOR)
        );
    }
}
