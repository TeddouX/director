package teddy.director.client.screen.window.timeline;

import imgui.ImColor;
import imgui.ImDrawList;
import imgui.ImGui;
import imgui.ImVec2;
import imgui.flag.*;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.track.AbstractTarget;
import teddy.director.client.data.track.property.AbstractPropertyTrack;
import teddy.director.client.screen.DirectorScreen;
import teddy.director.client.utils.imgui.ConfirmModal;
import teddy.director.client.utils.imgui.ImGuiColors;
import teddy.director.client.utils.imgui.NameInputModal;

import java.util.List;

public class TimelineTracks {
    private static final long KF_MOVE_CAUGHT_RIGHT_CLICK = -2;
    private static final float KF_MOVE_DELAY = .2f;
    private static final float TRACK_HEIGHT = 26;
    private static final float KEYFRAME_HALF_WIDTH = 6;
    private static final float KEYFRAME_HALF_HEIGHT = 6;

    private static final float MS_LINE_HEIGHT = 6;
    private static final float SECOND_LINE_HEIGHT = 10;

    private final NameInputModal targetRenameModal = new NameInputModal("Rename target");
    private final ConfirmModal targetDeleteModal = new ConfirmModal("Delete target");
    private String targetDeleteModalTitle = "BLA";
    private int modalTargetIdx = -1;

    private AbstractPropertyTrack<?> rightClickTrack = null;
    private AbstractPropertyTrack<?>.Keyframe selectedKeyframe = null;
    public boolean isMovingKf = false;
    private boolean isWaitingToMoveKf = false;
    private double holdKeyframeStartTime = 0f;

    public float startPosX = ImGui.getStyle().getWindowPaddingX();
    public float endPosY = 0f;

    public void draw(ImDrawList dl) {
        drawRuler(dl);
        drawTracks(dl);

        targetRenameModal.draw(newName -> {
            if (modalTargetIdx < 0) return;

            DirectorClient.renameTrackContainer(modalTargetIdx, newName);
            modalTargetIdx = -1;
        });

        targetDeleteModal.draw(targetDeleteModalTitle, confirmed -> {
            if (!confirmed) return;

            DirectorClient.deleteTrackContainer(modalTargetIdx);
            modalTargetIdx = -1;
        });
    }

    public void reset() {
        modalTargetIdx = -1;

        rightClickTrack = null;
        selectedKeyframe = null;
        isMovingKf = false;

        startPosX = ImGui.getStyle().getWindowPaddingX();
        endPosY = 0f;
    }

    private void drawTracks(ImDrawList dl) {
        ImGui.setCursorPosY(ImGui.getCursorPosY() + TimelinePlayhead.DRAGGABLE_AREA_HEIGHT);

        List<AbstractTarget> trackContainers = DirectorClient.currentTimeline.targets;
        if (trackContainers.isEmpty()) {
            ImGui.setCursorPosY(ImGui.getCursorPosY() + 10);
            ImGui.text("Start by creating a new a target");
            return;
        }

        for (AbstractTarget target : trackContainers)
            target.drawEditWindow();

        int flags = ImGuiTableFlags.Borders
                | ImGuiTableFlags.Resizable
                | ImGuiTableFlags.NoPadOuterX
                | ImGuiTableFlags.NoPadInnerX;

        boolean openRenameModal = false;
        boolean openDeleteModal = false;
        if (ImGui.beginTable("timeline_table", 2, flags)) {
            ImGui.tableSetupColumn("Name");
            ImGui.tableSetupColumn("Track");

            int moveFrom = -1;
            int moveTo = -1;
            for (int i = 0; i < trackContainers.size(); i++) {
                AbstractTarget target = trackContainers.get(i);

                ImGui.tableNextRow(0, TRACK_HEIGHT);
                ImGui.tableSetColumnIndex(0);

                int color = target.isValid() ? ImGuiColors.DARK_GRAY : ImGuiColors.DARK_GRAY_REDDISH;
                ImGui.tableSetBgColor(ImGuiTableBgTarget.RowBg0, ImGuiColors.withAlpha(color));

                if (!target.isValid()) {
                    float placeY = TRACK_HEIGHT - ImGui.getStyle().getCellPaddingY();
                    ImGui.invisibleButton(
                            "###%s_error_hover".formatted(target.getUUID().toString()),
                            0, placeY,
                            ImGuiButtonFlags.AllowOverlap
                    );

                    if (ImGui.isItemHovered())
                        ImGui.setTooltip(target.getInvalidReason());
                }

                ImGui.tableSetColumnIndex(1);
                startPosX = ImGui.getCursorScreenPosX();
                ImGui.tableSetColumnIndex(0);

                centerCursorInCell();
                boolean open = ImGui.treeNodeEx(target.name + "###" + target.getUUID(), ImGuiTreeNodeFlags.SpanAvailWidth);

                if (ImGui.beginDragDropSource()) {
                    ImGui.setDragDropPayload("TRACK_ROW", Integer.valueOf(i));
                    ImGui.text("Move " + target.name);
                    ImGui.endDragDropSource();
                }

                if (ImGui.beginDragDropTarget()) {
                    Integer from = ImGui.acceptDragDropPayload("TRACK_ROW", Integer.class);
                    if (from != null) {
                        moveFrom = from;
                        moveTo = i;
                    }
                    ImGui.endDragDropTarget();
                }

                if (ImGui.beginPopupContextItem()) {
                    if (target.hasEditWindow() && ImGui.menuItem("Edit"))
                        target.openEditWindow();

                    if (ImGui.beginMenu("Add property...")) {
                        boolean drawAny = false;
                        for (AbstractPropertyTrack<?> track : target.getTracks()) {
                            if (track.isUsed()) continue;
                            drawAny = true;

                            if (ImGui.menuItem(track.getType().getName())) {
                                track.setUsed(true);
                            }
                        }

                        if (!drawAny)
                            ImGui.textDisabled("Already added all properties");

                        ImGui.endMenu();
                    }

                    ImGui.separator();

                    if (ImGui.menuItem("Rename")) {
                        openRenameModal = true;

                        targetRenameModal.setDefaultName(target.name);
                        targetRenameModal.open();

                        modalTargetIdx = i;
                    }

                    if (ImGui.menuItem("Delete")) {
                        openDeleteModal = true;

                        targetDeleteModalTitle = "Are you sure you want to delete target \"%s\" ?".formatted(target.name);
                        targetDeleteModal.open();

                        modalTargetIdx = i;
                    }

                    ImGui.endPopup();
                }

                if (open) {
                    for (AbstractPropertyTrack<?> track : target.getTracks()) {
                        if (!track.isUsed()) continue;

                        ImGui.tableNextRow(0, TRACK_HEIGHT);

                        drawTrack(track, dl);
                    }

                    ImGui.treePop();
                }
            }

            if (moveFrom > -1)
                trackContainers.add(moveTo, trackContainers.remove(moveFrom));

            ImGui.endTable();
        }

        endPosY = ImGui.getCursorScreenPosY() - ImGui.getStyle().getItemSpacingY();

        if (openRenameModal) targetRenameModal.open();
        if (openDeleteModal) targetDeleteModal.open();
    }

    private void drawRuler(ImDrawList dl) {
        long numLines = TimelineWindow.scrollMs;
        float separation = TimelineWindow.tickSeparation();
        float windowPosY = ImGui.getCursorScreenPosY();

        for (int i = 0; ; i++) {
            float drawX = startPosX + i * separation;
            if (drawX >= ImGui.getContentRegionMaxX())
                break;

            if (numLines % 100 != 0) {
                numLines++;
                continue;
            }

            float lineHeight;
            if (numLines % 1000 == 0) {
                lineHeight = SECOND_LINE_HEIGHT;

                String secondsString = String.valueOf(numLines / 1000);
                ImVec2 textDims = ImGui.calcTextSize(secondsString);

                dl.addText(
                        drawX - (textDims.x / 2), windowPosY + lineHeight - textDims.y - 5,
                        ImGuiColors.withAlpha(ImGuiColors.TRACKS_GRAY),
                        secondsString
                );
            }
            else {
                lineHeight = MS_LINE_HEIGHT;
            }

            float drawYBase = windowPosY + TimelinePlayhead.DRAGGABLE_AREA_HEIGHT;
            dl.addLine(
                    drawX, drawYBase,
                    drawX, drawYBase - lineHeight,
                    ImGuiColors.withAlpha(ImGuiColors.TRACKS_GRAY)
            );

            numLines++;
        }
    }

    private void drawTrack(AbstractPropertyTrack<?> track, ImDrawList dl) {
        float top = ImGui.getCursorScreenPosY();
        float mouseX = ImGui.getMousePosX();
        float mouseY = ImGui.getMousePosY();

        ImGui.tableSetColumnIndex(0);

        centerCursorInCell();
        ImGui.text(track.getType().getName());

        boolean isOverTrackName = TimelineWindow.mouseIsInRect(
                TimelineWindow.getWindowOrigin().x, top,
                startPosX, top + TRACK_HEIGHT
        );

        if (isOverTrackName && ImGui.isMouseReleased(ImGuiMouseButton.Right)) {
            rightClickTrack = track;
            ImGui.openPopup("track_name_rclick_menu");
        }

        if (rightClickTrack == track && ImGui.beginPopup("track_name_rclick_menu")) {
            if (ImGui.menuItem("Remove property")) {
                rightClickTrack.setUsed(false);
                rightClickTrack = null;
            }

            ImGui.endPopup();
        }

        ImGui.tableSetColumnIndex(1);

        boolean caughtRClick = false;
        for (AbstractPropertyTrack<?>.Keyframe kf : track.getAllKeyframes()) {
            boolean visible = drawTrackKeyframe(kf, track, dl);

            if (selectedKeyframe == kf)
                track.drawKeyframeWindow(selectedKeyframe.ms);

            if (visible) {
                long movedMs = handleKeyframeSelectAndDrag(kf, track);
                if (movedMs >= 0)
                    track.moveKeyframe(kf.ms, movedMs);
                else if (movedMs == KF_MOVE_CAUGHT_RIGHT_CLICK)
                    caughtRClick = true;
            }
        }

        // Clip track start
        int windowBgColor = ImColor.rgb(ImGui.getStyle().getColor(ImGuiCol.WindowBg));
        dl.addRectFilled(
                startPosX - KEYFRAME_HALF_WIDTH - 3, top + 1,
                startPosX - 1, top + TRACK_HEIGHT - 1,
                ImGuiColors.withAlpha(windowBgColor)
        );

        // Clip track end
        float endX = ImGui.getWindowContentRegionMaxX();
        dl.addRectFilled(
                endX, top,
                endX + ImGui.getStyle().getWindowPaddingX(), top + TRACK_HEIGHT,
                ImGuiColors.withAlpha(windowBgColor)
        );

        boolean trackHovered = ImGui.isWindowHovered() && mouseX >= startPosX && mouseY >= top && mouseY < top + TRACK_HEIGHT;
        if (track.canCreateKeyframes() && !caughtRClick && trackHovered && ImGui.isMouseReleased(ImGuiMouseButton.Right)) {
            rightClickTrack = track;
            ImGui.openPopup("track_rclick_menu");
        }

        if (rightClickTrack == track) {
            if (ImGui.beginPopup("track_rclick_menu")) {
                if (ImGui.menuItem("Add keyframe")) {
                    rightClickTrack.createAndAddKeyframe(TimelineWindow.xToMs(ImGui.getMousePosX()));
                    rightClickTrack = null;
                }

                if (ImGui.menuItem("Add keyframe at playhead")) {
                    rightClickTrack.createAndAddKeyframe(TimelineWindow.playhead.getMs());
                    rightClickTrack = null;
                }

                ImGui.endPopup();
            }
        }
    }

    private boolean drawTrackKeyframe(AbstractPropertyTrack<?>.Keyframe kf, AbstractPropertyTrack<?> track, ImDrawList dl) {
        float trackMiddle = ImGui.getCursorScreenPosY() + TRACK_HEIGHT / 2 - ImGui.getStyle().getCellPaddingY() / 2;
        int color = track.getType().getColor();
        float kfX = TimelineWindow.msToX(kf.ms);
        float windowEndX = ImGui.getContentRegionMaxX();

        if (track.keyframesHaveDuration()) {
            long kfDuration = track.getKeyframeDurationMs(kf);
            if (kfDuration > 0) {
                float endX = TimelineWindow.msToX(kf.ms + kfDuration);
                dl.addLine(
                        Math.max(startPosX, kfX), trackMiddle,
                        Math.min(windowEndX, endX), trackMiddle,
                        ImGuiColors.withAlpha(color),
                        2
                );
            }
        }

        if (kfX < startPosX || kfX > windowEndX)
            return false;

        boolean selected = kf == selectedKeyframe;

        dl.addQuadFilled(
                kfX, trackMiddle - KEYFRAME_HALF_HEIGHT,   // top
                kfX + KEYFRAME_HALF_WIDTH, trackMiddle,    // right
                kfX, trackMiddle + KEYFRAME_HALF_HEIGHT,   // bottom
                kfX - KEYFRAME_HALF_WIDTH, trackMiddle,    // left
                ImGuiColors.withAlpha(color)
        );

        if (selected) {
            dl.addQuad(
                    kfX, trackMiddle - KEYFRAME_HALF_HEIGHT,   // top
                    kfX + KEYFRAME_HALF_WIDTH, trackMiddle,    // right
                    kfX, trackMiddle + KEYFRAME_HALF_HEIGHT,   // bottom
                    kfX - KEYFRAME_HALF_WIDTH, trackMiddle,    // left
                    ImGuiColors.withAlpha(ImGuiColors.KEYFRAME_SELECTED)
            );
        }

        return true;
    }

    private long handleKeyframeSelectAndDrag(AbstractPropertyTrack<?>.Keyframe kf, AbstractPropertyTrack<?> track) {
        float trackY = ImGui.getCursorScreenPosY() - ImGui.getStyle().getCellPaddingY() / 2;
        float kfX = TimelineWindow.msToX(kf.ms);
        boolean isMouseOverKf = TimelineWindow.mouseIsInRect(
                kfX - KEYFRAME_HALF_HEIGHT, trackY,
                kfX + KEYFRAME_HALF_HEIGHT, trackY + TRACK_HEIGHT
        );

        if ((isMovingKf || isWaitingToMoveKf) && !ImGui.isMouseDown(ImGuiMouseButton.Left)) {
            isMovingKf = false;
            isWaitingToMoveKf = false;
        }

        if (isWaitingToMoveKf && ImGui.isMouseDown(ImGuiMouseButton.Left)) {
            double holdDuration = ImGui.getTime() - holdKeyframeStartTime;
            if (holdDuration >= KF_MOVE_DELAY) {
                isMovingKf = true;
                holdKeyframeStartTime = 0;
            }
        }

        if (isMouseOverKf && ImGui.isMouseReleased(ImGuiMouseButton.Right)) {
            selectedKeyframe = kf;

            isMovingKf = false;

            ImGui.openPopup("kf_rclick_menu");
            track.openKeyframeWindow(kf);

            return KF_MOVE_CAUGHT_RIGHT_CLICK;
        }

        boolean canDrag = !TimelineWindow.playhead.isMovingPlayhead && !DirectorScreen.uiBusyLastFrame;
        if (isMouseOverKf && ImGui.isMouseDown(ImGuiMouseButton.Left) && !isMovingKf && canDrag) {
            selectedKeyframe = kf;
            isWaitingToMoveKf = true;
            holdKeyframeStartTime = ImGui.getTime();

            TimelineWindow.playhead.setMs(kf.ms);
            DirectorClient.getScenePlaybackController().updateAtMs(kf.ms);

            track.openKeyframeWindow(kf);
        }

        if (selectedKeyframe == kf) {
            if (ImGui.beginPopup("kf_rclick_menu")) {
                if (ImGui.menuItem("Delete")) {
                    track.deleteKeyframe(selectedKeyframe);
                    selectedKeyframe = null;
                }

                ImGui.endPopup();
            }

            if (isMovingKf && track.canMoveKeyframes()) {
                float mouseX = TimelineWindow.mousePos.x;
                return TimelineWindow.xToMsClampedToVisible(mouseX, TimelineWindow.getWindowOrigin(), TimelineWindow.getWindowSize());
            }
        }

        return -1;
    }

    private void centerCursorInCell() {
        float offsetY = (TRACK_HEIGHT - ImGui.getTextLineHeight()) / 2f - ImGui.getStyle().getCellPaddingY();
        ImGui.setCursorPosY(ImGui.getCursorPosY() + Math.max(0, offsetY));
    }
}
