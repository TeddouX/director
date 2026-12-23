package teddy.director.client.screen.window.timeline;

import imgui.ImDrawList;
import imgui.ImGui;
import imgui.ImVec2;
import imgui.flag.ImGuiKey;
import imgui.flag.ImGuiMouseButton;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.track.AbstractKeyframe;
import teddy.director.client.data.track.AbstractTrack;
import teddy.director.client.screen.DirectorScreen;
import teddy.director.client.utils.imgui.ConfirmModal;
import teddy.director.client.utils.imgui.ImGuiColors;
import teddy.director.client.utils.imgui.NameInputModal;

import java.util.List;

public class TimelineTracks {
    private static final float TRACK_HEIGHT = 26;
    private static final float TRACK_NAME_PADDING = 5;
    private static final float KEYFRAME_HALF_WIDTH = 6;
    private static final float KEYFRAME_HALF_HEIGHT = 6;
    private static final float SCROLL_SENS = 1;

    private static final float MS_LINE_HEIGHT = 6;
    private static final float SECOND_LINE_HEIGHT = 10;

    private String deleteTrackTitle = "";
    private final ConfirmModal deleteTrackModal = new ConfirmModal("Delete Track");
    private final NameInputModal renameTrackModal = new NameInputModal("Rename Track");

    public float startPosX = 0f;
    public float endPosY = 0f;
    public int trackRightClickMenuIdx = -1;
    public int trackNameRightClickMenuIdx = -1;
    private AbstractKeyframe selectedKeyframe = null;
    public boolean isMovingKf = false;
    // Vertical scrolling
    private float timelineVerticalScroll = 0f;

    public TimelineTracks() {}

    public void reset() {
        trackRightClickMenuIdx = -1;
        trackNameRightClickMenuIdx = -1;
        selectedKeyframe = null;
    }

    public void draw(ImDrawList dl, ImVec2 windowOrigin, ImVec2 windowSize) {
        drawTracks(dl, windowOrigin, windowSize);
        drawMillis(dl, windowOrigin, windowSize);
        drawTrackPopups();
        drawKeyframePopup();
        handleVerticalScrolling();

        if (selectedKeyframe != null)
            selectedKeyframe.drawImGuiWindow();

        if (trackNameRightClickMenuIdx >= 0)  {
            AbstractTrack<?> rightClickMenuTrack = DirectorClient.getTrack(trackNameRightClickMenuIdx);
            rightClickMenuTrack.drawEditWindow();
        }
    }

    private void drawTracks(ImDrawList dl, ImVec2 windowOrigin, ImVec2 windowSize) {
        // Drawing the tracks
        startPosX = windowOrigin.x;

        List<AbstractTrack<?>> timelineTracks = DirectorClient.currentTimeline.tracks;
        for (AbstractTrack<?> track : timelineTracks) {
            ImVec2 nameSize = ImGui.calcTextSize(track.name);
            startPosX = Math.max(windowOrigin.x + nameSize.x, startPosX);
        }
        startPosX += TRACK_NAME_PADDING * 2;

        float trackY = windowOrigin.y + TimelinePlayhead.DRAGGABLE_AREA_HEIGHT;

        // Horizontal line at the top
        dl.addLine(
                windowOrigin.x, trackY,
                windowOrigin.x + windowSize.x, trackY,
                ImGuiColors.withAlpha(ImGuiColors.TRACKS_GRAY)
        );

        int startIdx = Math.round(timelineVerticalScroll);
        for (int trackIdx = startIdx; trackIdx < timelineTracks.size(); trackIdx++) {
            AbstractTrack<?> track = timelineTracks.get(trackIdx);
            long oldMs = -1;
            long newMs = -1;

            boolean caughtRightClick = false;
            for (AbstractKeyframe kf : track.getKeyframes().values()) {
                boolean visible = drawKeyframe(kf, trackY, track.getKeyframeColor(), dl, windowOrigin, windowSize);

                if (visible) {
                    long kfMs = handleKeyframeSelectAndDrag(kf, trackY, trackIdx, dl, windowOrigin, windowSize);
                    if (kfMs >= 0) {
                        newMs = kfMs;
                        oldMs = kf.ms;

                    }
                    else if (kfMs == -2) {
                        caughtRightClick = true;
                    }
                }
            }

            if (newMs >= 0) {
                track.moveKeyframe(oldMs, newMs);
                TimelineWindow.playhead.setMs(newMs);
            }

            drawTrack(track, trackY, dl, windowOrigin, windowSize);

            trackY += TRACK_HEIGHT;

            if (!caughtRightClick)
                handleTrackRightClickMenu(trackIdx, trackY, windowOrigin, windowSize);

            if (trackY > windowOrigin.y + windowSize.y)
                break;
        }

        endPosY = trackY;

        // Track vertical closing lines
        dl.addLine(
                startPosX, windowOrigin.y + TimelinePlayhead.DRAGGABLE_AREA_HEIGHT,
                startPosX, endPosY,
                ImGuiColors.withAlpha(ImGuiColors.TRACKS_GRAY)
        );
    }

    private void drawTrack(AbstractTrack<?> track, float trackY, ImDrawList dl, ImVec2 windowOrigin, ImVec2 windowSize) {
        ImVec2 nameSize = ImGui.calcTextSize(track.name);

        // Place the text in the middle
        float textPlaceY = trackY + (TRACK_HEIGHT / 2f) - (nameSize.y / 2f);

        int textColor = ImGuiColors.WHITE;
        if (track.isInvalid()) {
            textColor = ImGuiColors.ERROR_TEXT;

            boolean hovering = ImGui.isMouseHoveringRect(
                    windowOrigin.x, trackY,
                    startPosX, trackY + TRACK_HEIGHT
            );

            if (hovering) {
                ImGui.beginTooltip();
                ImGui.text(track.getInvalidReason());
                ImGui.endTooltip();
            }
        }

        // Name text
        dl.addText(
                windowOrigin.x + TRACK_NAME_PADDING, textPlaceY,
                ImGuiColors.withAlpha(textColor),
                track.name
        );

        trackY += TRACK_HEIGHT;
        // Bottom line
        dl.addLine(
                windowOrigin.x, trackY,
                windowOrigin.x + windowSize.x, trackY,
                ImGuiColors.withAlpha(ImGuiColors.TRACKS_GRAY)
        );
    }

    private void handleTrackRightClickMenu(int idx, float trackY, ImVec2 windowOrigin, ImVec2 windowSize) {
        boolean mouseIsInTrack = TimelineWindow.mouseIsInRect(
                startPosX, trackY - TRACK_HEIGHT,
                windowSize.x, trackY
        );

        boolean mouseIsInTrackName = TimelineWindow.mouseIsInRect(
                windowOrigin.x, trackY - TRACK_HEIGHT,
                startPosX, trackY
        );

        if (ImGui.isMouseClicked(ImGuiMouseButton.Right)) {
            if (mouseIsInTrack) {
                ImGui.openPopup("track_right_click_menu");
                trackRightClickMenuIdx = idx;
            }
            else if (mouseIsInTrackName) {
                ImGui.openPopup("track_name_right_click_menu");
                trackNameRightClickMenuIdx = idx;
            }
        }
    }

    private boolean drawKeyframe(
            AbstractKeyframe kf,
            float trackY,
            int color,
            ImDrawList dl,
            ImVec2 windowOrigin, ImVec2 windowSize
    ) {
        float kfX = TimelineWindow.msToX(kf.ms);
        float trackMiddle = trackY + TRACK_HEIGHT / 2;

        long duration = kf.getDurationMs();
        if (duration > 0) {
            float endX = TimelineWindow.msToX(kf.getEndMs());

            dl.addLine(
                    Math.max(kfX, startPosX), trackMiddle,
                    Math.min(endX, windowOrigin.x + windowSize.x), trackMiddle,
                    ImGuiColors.withAlpha(color),
                    2
            );
        }

        if (kfX < startPosX || kfX > windowOrigin.x + windowSize.x)
            return false;

        // The keyframe is at the beginning of the track
        if (kfX == startPosX) {
            dl.addTriangleFilled(
                    kfX, trackMiddle - KEYFRAME_HALF_HEIGHT, // top
                    kfX + KEYFRAME_HALF_WIDTH, trackMiddle,  // right
                    kfX, trackMiddle + KEYFRAME_HALF_HEIGHT, // bottom
                    ImGuiColors.withAlpha(color)
            );

            return true;
        }

        dl.addQuadFilled(
                kfX, trackMiddle - KEYFRAME_HALF_HEIGHT,   // top
                kfX + KEYFRAME_HALF_WIDTH, trackMiddle,    // right
                kfX, trackMiddle + KEYFRAME_HALF_HEIGHT,   // bottom
                kfX - KEYFRAME_HALF_WIDTH, trackMiddle,    // left
                ImGuiColors.withAlpha(color)
        );

        return true;
    }

    private long handleKeyframeSelectAndDrag(
            AbstractKeyframe kf,
            float trackY,
            int trackIdx,
            ImDrawList dl,
            ImVec2 windowOrigin, ImVec2 windowSize
    ) {
        float kfX = TimelineWindow.msToX(kf.ms);
        boolean isMouseOverKf = TimelineWindow.mouseIsInRect(
                kfX - KEYFRAME_HALF_HEIGHT, trackY,
                kfX + KEYFRAME_HALF_HEIGHT, trackY + TRACK_HEIGHT
        );

        if (isMouseOverKf && ImGui.isMouseClicked(ImGuiMouseButton.Right)) {
            selectedKeyframe = kf;
            isMovingKf = false;

            trackRightClickMenuIdx = trackIdx;
            ImGui.openPopup("kf_right_click_menu");

            return -2;
        }

        if (isMovingKf && !ImGui.isMouseDown(ImGuiMouseButton.Left))
            isMovingKf = false;

        boolean canDrag = !TimelineWindow.playhead.isMovingPlayhead && !DirectorScreen.uiBusyLastFrame;
        if (isMouseOverKf && ImGui.isMouseDown(ImGuiMouseButton.Left) && !isMovingKf && canDrag) {
            selectedKeyframe = kf;
            isMovingKf = true;
        }

        if (selectedKeyframe == kf) {
            float trackMiddle = trackY + TRACK_HEIGHT / 2;

            if (kfX == startPosX) {
                dl.addTriangle(
                        kfX, trackMiddle - KEYFRAME_HALF_HEIGHT, // top
                        kfX + KEYFRAME_HALF_WIDTH, trackMiddle,  // right
                        kfX, trackMiddle + KEYFRAME_HALF_HEIGHT, // bottom
                        ImGuiColors.withAlpha(ImGuiColors.BB_SELECTED),
                        1f
                );
            }
            else {
                dl.addQuad(
                        kfX, trackMiddle - KEYFRAME_HALF_HEIGHT,   // top
                        kfX + KEYFRAME_HALF_WIDTH, trackMiddle,    // right
                        kfX, trackMiddle + KEYFRAME_HALF_HEIGHT,   // bottom
                        kfX - KEYFRAME_HALF_WIDTH, trackMiddle,    // left
                        ImGuiColors.withAlpha(ImGuiColors.BB_SELECTED),
                        1f
                );
            }

            if (isMovingKf) {
                float clampedMousePos = Math.clamp(TimelineWindow.mousePos.x, startPosX, windowOrigin.x + windowSize.x);
                return TimelineWindow.xToMs(clampedMousePos);
            }
        }

        return -1;
    }

    private void drawMillis(ImDrawList dl, ImVec2 windowOrigin, ImVec2 windowSize) {
        long numLines = TimelineWindow.scrollMs;
        float separation = TimelineWindow.tickSeparation();

        for (int i = 0; ; i++) {
            float drawX = TimelineWindow.tracks.startPosX + i * separation;
            if (drawX >= windowOrigin.x + windowSize.x)
                break;

            if (numLines % 100 != 0)
            {
                numLines++;
                continue;
            }

            float lineHeight;
            if (numLines % 1000 == 0) {
                lineHeight = SECOND_LINE_HEIGHT;

                String secondsString = String.valueOf(numLines / 1000);
                ImVec2 textDims = ImGui.calcTextSize(secondsString);

                dl.addText(
                        drawX - (textDims.x / 2), windowOrigin.y + lineHeight - textDims.y - 5,
                        ImGuiColors.withAlpha(ImGuiColors.TRACKS_GRAY),
                        secondsString
                );
            }
            else {
                lineHeight = MS_LINE_HEIGHT;
            }

            float drawYBase = windowOrigin.y + TimelinePlayhead.DRAGGABLE_AREA_HEIGHT;
            dl.addLine(
                    drawX, drawYBase,
                    drawX, drawYBase - lineHeight,
                    ImGuiColors.withAlpha(ImGuiColors.TRACKS_GRAY)
            );

            numLines++;
        }
    }

    private void createKeyframe(long ms) {
        AbstractTrack<?> track = DirectorClient.getTrack(trackRightClickMenuIdx);
        AbstractKeyframe kf = track.createKeyframe(ms);
        openKeyframeWindow(kf);
    }

    private void openKeyframeWindow(AbstractKeyframe kf) {
        selectedKeyframe = kf;
        selectedKeyframe.openImGuiWindow();
    }

    private void drawTrackPopups() {
        if (ImGui.beginPopup("track_right_click_menu")) {
            if (ImGui.selectable("Add keyframe"))
                createKeyframe(TimelineWindow.xToMs(ImGui.getWindowPos().x));
            else if (ImGui.selectable("Add keyframe at playhead"))
                createKeyframe(TimelineWindow.playhead.getMs());

            ImGui.endPopup();
        }

        boolean openDeleteTrackModal = false;
        boolean openRenameTrackModal = false;
        if (ImGui.beginPopup("track_name_right_click_menu")) {
            if (ImGui.selectable("Edit")) {
                AbstractTrack<?> track = DirectorClient.getTrack(trackNameRightClickMenuIdx);
                track.openEditWindow();
            }

            ImGui.separator();

            if (ImGui.selectable("Rename"))
                openRenameTrackModal = true;
            else if (ImGui.selectable("Delete")) {
                deleteTrackTitle =
                        "Are you sure you want to delete track \"%s\" ?"
                                .formatted(DirectorClient.getTrackName(trackNameRightClickMenuIdx));

                openDeleteTrackModal = true;
            }

            ImGui.endPopup();
        }

        if (openRenameTrackModal) renameTrackModal.open();
        if (openDeleteTrackModal) deleteTrackModal.open();

        deleteTrackModal.draw(deleteTrackTitle, confirmed -> {
            if (!confirmed)
                return;

            DirectorClient.deleteTrack(trackNameRightClickMenuIdx);
            deleteTrackTitle = null;
            trackNameRightClickMenuIdx = -1;
        });

        renameTrackModal.draw(name -> DirectorClient.renameTrack(trackNameRightClickMenuIdx, name));
    }

    private void drawKeyframePopup() {
        if (ImGui.beginPopup("kf_right_click_menu")) {
            if (ImGui.selectable("Delete")) {
                DirectorClient.getTrack(trackRightClickMenuIdx).deleteKeyframe(selectedKeyframe);
                trackRightClickMenuIdx = -1;
                selectedKeyframe = null;
            }

            ImGui.endPopup();
        }
    }

    private void handleVerticalScrolling() {
        float rawScroll = ImGui.getIO().getMouseWheel();
        if (ImGui.isKeyDown(ImGuiKey.LeftShift))
            timelineVerticalScroll -= rawScroll * SCROLL_SENS;

        int numTracks = DirectorClient.currentTimeline.tracks.size();
        if (numTracks > 0)
            timelineVerticalScroll = Math.clamp(timelineVerticalScroll, 0, numTracks - 1);
    }
}
