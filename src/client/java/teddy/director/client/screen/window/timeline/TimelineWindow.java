package teddy.director.client.screen.window.timeline;

import imgui.ImDrawList;
import imgui.ImGui;
import imgui.ImGuiIO;
import imgui.ImVec2;
import imgui.flag.ImGuiCond;
import imgui.flag.ImGuiKey;
import imgui.flag.ImGuiWindowFlags;
import imgui.type.ImString;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.track.TargetRegistry;
import teddy.director.client.rendering.controller.ScenePlaybackController;
import teddy.director.client.screen.window.ShortcutsHelper;
import teddy.director.client.utils.imgui.ImGuiColors;

import java.util.List;

public class TimelineWindow {
    public static TimelinePlayhead playhead = new TimelinePlayhead();
    public static TimelineTracks tracks = new TimelineTracks();

    private static final String CREATE_TARGET_MODAL_NAME = "Create target";
    private static final ImString createTargetNameInput = new ImString();
    private static int currentSelectedTargetTypeIdx = -1;
    private static boolean hasEmptyCreateTargetNameInput = false;
    private static boolean hasNotSelectedTargetType = false;

    private static final float MS_BASE_PIXEL_SEPARATION_SIZE = 4;
    private static final float SCROLL_MS_SENS = 100f;
    private static final float ZOOM_SENS = 0.2f;

    public static long scrollMs = 0;
    public static float zoomValue = 34;

    public static ImVec2 mousePos = new ImVec2();

    private static ImVec2 windowOrigin = new ImVec2();
    private static ImVec2 windowSize = new ImVec2();

    public static void draw() {
        int windowFlags = 0;

        if (DirectorClient.currentTimeline != null)
            windowFlags |= ImGuiWindowFlags.MenuBar;

        if (ImGui.begin("Timeline", null, windowFlags)) {
            if (DirectorClient.currentMovie == null) {
                ImGui.text("Please load a movie to edit a timeline");
                ImGui.end();
                return;
            }

            if (DirectorClient.currentScene == null) {
                ImGui.text("Please select a scene to edit a timeline");
                ImGui.end();
                return;
            }

            if (DirectorClient.currentTimeline == null) {
                ImGui.text("Please select a timeline to edit");
                ImGui.end();
                return;
            }

            drawMenuBar();

            ImGuiIO io = ImGui.getIO();
            ImDrawList dl = ImGui.getWindowDrawList();
            ImVec2 origin = ImGui.getCursorScreenPos();
            ImVec2 size = ImGui.getContentRegionAvail();

            windowOrigin = origin;
            windowSize = size;

            mousePos = io.getMousePos();

            handleTimelineScrollAndZoom();

            tracks.draw(dl);
            playhead.draw(dl, origin, size);

            drawCreateTargetModal();
        }

        ImGui.end();
    }

    public static void reset() {
        playhead.reset();
        tracks.reset();

        scrollMs = 0;
        zoomValue = 34;
    }

    private static void drawMenuBar() {
        boolean openCreateTargetPopup = false;
        if (ImGui.beginMenuBar()) {
            if (ImGui.beginMenu("Playback")) {
                ScenePlaybackController controller = DirectorClient.getScenePlaybackController();
                if (ImGui.menuItem("Start", "Ctrl+Space"))
                    controller.startPlayback(playhead.getMs());

                if (ImGui.menuItem("Pause", "Ctrl+Space"))
                    controller.pausePlayback();

                if (ImGui.menuItem("Beginning", "Ctrl+Left Arrow"))
                    playhead.setMs(0);

                ImGui.endMenu();
            }

            if (ImGui.menuItem("Add Target"))
                openCreateTargetPopup = true;

            ImGui.endMenuBar();
        }

        if (openCreateTargetPopup)
            ImGui.openPopup(CREATE_TARGET_MODAL_NAME);
    }

    private static void handleTimelineScrollAndZoom() {
        if (!ImGui.isWindowHovered())
            return;

        float mouseWheel = ImGui.getIO().getMouseWheel();
        if (ImGui.isKeyDown(ImGuiKey.LeftCtrl)) {
            float rawScroll = mouseWheel * ZOOM_SENS;
            zoomValue -= rawScroll;
            zoomValue = Math.max(0.1f, zoomValue);
        }
        else if (ImGui.isKeyDown(ImGuiKey.LeftShift)) {
            int rawScroll = (int) (mouseWheel * SCROLL_MS_SENS);
            scrollMs -= rawScroll;
            scrollMs = Math.max(0, scrollMs);
        }
    }

    private static void drawCreateTargetModal() {
        ImVec2 center = ImGui.getMainViewport().getCenter();
        ImGui.setNextWindowPos(center, ImGuiCond.Appearing, new ImVec2(0.5f, 0.5f));

        if (ImGui.beginPopupModal(CREATE_TARGET_MODAL_NAME, null, ImGuiWindowFlags.AlwaysAutoResize)) {
            if (ImGui.isWindowAppearing())
                ImGui.setKeyboardFocusHere();
            ImGui.inputText("Name", createTargetNameInput);

            if (hasEmptyCreateTargetNameInput)
                ImGui.textColored(ImGuiColors.ERROR_TEXT, "Please input a target name");

            List<String> targetTypes = TargetRegistry.getAllTargetTypeIDs();
            String preview = currentSelectedTargetTypeIdx >= 0 ? targetTypes.get(currentSelectedTargetTypeIdx) : "Select a target type...";

            if (ImGui.beginCombo("##target_type_combo", preview)) {
                for (int i = 0; i < targetTypes.size(); i++) {
                    String targetTypeId = targetTypes.get(i);
                    boolean selected = i == currentSelectedTargetTypeIdx;
                    if (ImGui.selectable(targetTypeId + "###" + i, selected))
                        currentSelectedTargetTypeIdx = i;
                }
                ImGui.endCombo();
            }

            if (hasNotSelectedTargetType)
                ImGui.textColored(ImGuiColors.ERROR_TEXT, "Please select a target type");

            ImGui.separator();

            if (ImGui.button("Create")) {
                hasEmptyCreateTargetNameInput = createTargetNameInput.isEmpty();
                hasNotSelectedTargetType = currentSelectedTargetTypeIdx == -1;

                if (!hasEmptyCreateTargetNameInput && !hasNotSelectedTargetType) {
                    DirectorClient.createAndAddTarget(
                            createTargetNameInput.get(),
                            TargetRegistry.getAllTargetTypeIDs().get(currentSelectedTargetTypeIdx)
                    );

                    resetCreateTargetModalData();
                    ImGui.closeCurrentPopup();
                }
            }

            ImGui.sameLine();

            if (ImGui.button("Cancel")) {
                resetCreateTargetModalData();
                ImGui.closeCurrentPopup();
            }

            ImGui.endPopup();
        }
    }

    private static void resetCreateTargetModalData() {
        currentSelectedTargetTypeIdx = -1;
        createTargetNameInput.clear();
    }

    public static boolean mouseIsInRect(float rectULx, float rectULy, float rectDRx, float rectDRy) {
        return mousePos.x >= rectULx && mousePos.y >= rectULy &&
                mousePos.x <= rectDRx && mousePos.y <= rectDRy;
    }

    public static float tickSeparation() {
        return MS_BASE_PIXEL_SEPARATION_SIZE / zoomValue;
    }

    public static float msToX(long ms) {
        return tracks.startPosX + (ms - scrollMs) * tickSeparation();
    }

    public static long xToMs(float screenX) {
        return (long) Math.floor((screenX - tracks.startPosX) / tickSeparation()) + scrollMs;
    }

    public static long getLastVisibleMs(float windowX, float windowWidth) {
        return xToMs(windowX + windowWidth);
    }

    public static long clampMsToVisible(long ms, ImVec2 windowOrigin, ImVec2 windowSize) {
        return Math.clamp(
                ms,
                TimelineWindow.scrollMs,
                TimelineWindow.getLastVisibleMs(windowOrigin.x, windowSize.x)
        );
    }

    public static long xToMsClampedToVisible(float screenX, ImVec2 windowOrigin, ImVec2 windowSize) {
        return clampMsToVisible(xToMs(screenX), windowOrigin, windowSize);
    }

    public static ImVec2 getWindowOrigin() {
        return windowOrigin;
    }

    public static ImVec2 getWindowSize() {
        return windowSize;
    }

    static {
        ShortcutsHelper.registerShortcut("Start/Stop playback", ImGuiKey.Space, true, false, false, () -> {
            if (DirectorClient.currentScene == null) return;

            ScenePlaybackController controller = DirectorClient.getScenePlaybackController();
            if (controller.playbackRunning())
                controller.pausePlayback();
            else
                controller.startPlayback(playhead.getMs());
        });

        ShortcutsHelper.registerShortcut("Back to timeline beginning", ImGuiKey.LeftArrow, true, false, false, () -> {
            if (DirectorClient.currentScene == null) return;

            scrollMs = 0;
            playhead.setMs(0);
        });
    }
}
