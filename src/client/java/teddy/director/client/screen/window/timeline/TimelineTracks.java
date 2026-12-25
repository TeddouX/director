package teddy.director.client.screen.window.timeline;

import imgui.ImColor;
import imgui.ImDrawList;
import imgui.ImGui;
import imgui.ImVec2;
import imgui.flag.ImGuiTableBgTarget;
import imgui.flag.ImGuiTableFlags;
import imgui.flag.ImGuiTreeNodeFlags;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.track.AbstractTarget;
import teddy.director.client.data.track.property.AbstractPropertyTrack;
import teddy.director.client.utils.imgui.ConfirmModal;
import teddy.director.client.utils.imgui.ImGuiColors;
import teddy.director.client.utils.imgui.NameInputModal;

import java.util.List;

public class TimelineTracks {
    private static final float TRACK_HEIGHT = 26;
    private static final float KEYFRAME_HALF_WIDTH = 6;
    private static final float KEYFRAME_HALF_HEIGHT = 6;

    private static final float MS_LINE_HEIGHT = 6;
    private static final float SECOND_LINE_HEIGHT = 10;

    private final NameInputModal targetRenameModal = new NameInputModal("Rename target");
    private final ConfirmModal targetDeleteModal = new ConfirmModal("Delete target");
    private String targetDeleteModalTitle = "BLA";
    private int modalTargetIdx = -1;

    public float startPosX = ImGui.getStyle().getWindowPaddingX();
    public float endPosY = 0f;

    public void draw(ImDrawList dl, ImVec2 windowOrigin, ImVec2 windowSize) {
        drawTracks();
        drawRuler(dl, windowOrigin, windowSize);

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
        startPosX = ImGui.getStyle().getWindowPaddingX();
        endPosY = 0f;
    }

    private void drawTracks() {
        ImGui.setCursorPosY(ImGui.getCursorPosY() + TimelinePlayhead.DRAGGABLE_AREA_HEIGHT);

        List<AbstractTarget> trackContainers = DirectorClient.currentTimeline.trackContainers;
        if (trackContainers.isEmpty()) {
            ImGui.setCursorPosY(ImGui.getCursorPosY() + 10);
            ImGui.text("Start by creating a new a track");
            return;
        }

        int flags = ImGuiTableFlags.Borders
                | ImGuiTableFlags.Resizable
                | ImGuiTableFlags.NoPadOuterX
                | ImGuiTableFlags.NoPadInnerX;

        boolean openRenameModal = false;
        boolean openDeleteModal = false;
        if (ImGui.beginTable("timeline_table", 2, flags)) {
            ImGui.tableSetupColumn("Name");
            ImGui.tableSetupColumn("Track");

            for (int i = 0; i < trackContainers.size(); i++) {
                AbstractTarget target = trackContainers.get(i);
                target.drawEditWindow();

                ImGui.tableNextRow(0, TRACK_HEIGHT);
                ImGui.tableSetColumnIndex(0);
                ImGui.tableSetBgColor(ImGuiTableBgTarget.RowBg0, ImColor.rgb(25, 25, 25));

                ImGui.tableSetColumnIndex(1);
                startPosX = ImGui.getCursorScreenPosX();
                ImGui.tableSetColumnIndex(0);

                centerCursorInCell();
                boolean open = ImGui.treeNodeEx(target.name + "###" + target.getUUID(), ImGuiTreeNodeFlags.SpanAvailWidth);

                if (ImGui.beginPopupContextItem()) {
                    if (ImGui.menuItem("Edit"))
                        target.openEditWindow();

                    if (ImGui.beginMenu("Add Property...")) {
                        boolean drawAny = false;
                        for (AbstractPropertyTrack<?> track : target.getTracks()) {
                            if (track.used) continue;
                            drawAny = true;

                            if (ImGui.menuItem(track.getType().getName())) {
                                track.used = true;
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
                        if (!track.used) continue;

                        ImGui.tableNextRow(0, TRACK_HEIGHT);

                        drawTrack(track);
                    }

                    ImGui.treePop();
                }
            }

            ImGui.endTable();
        }

        endPosY = ImGui.getCursorScreenPosY() - ImGui.getStyle().getItemSpacingY();

        if (openRenameModal) targetRenameModal.open();
        if (openDeleteModal) targetDeleteModal.open();
    }

    private void drawRuler(ImDrawList dl, ImVec2 windowOrigin, ImVec2 windowSize) {
        long numLines = TimelineWindow.scrollMs;
        float separation = TimelineWindow.tickSeparation();

        for (int i = 0; ; i++) {
            float drawX = startPosX + i * separation;
            if (drawX >= windowOrigin.x + windowSize.x)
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

    private void drawTrack(AbstractPropertyTrack<?> track) {
        ImGui.tableSetColumnIndex(0);

        centerCursorInCell();
        ImGui.text(track.getType().getName());

        ImGui.tableSetColumnIndex(1);

        float startY = ImGui.getCursorScreenPosY();
        ImGui.getWindowDrawList().addRect(
                startPosX, startY - ImGui.getStyle().getCellPaddingY() / 2,
                startPosX + 100, startY + TRACK_HEIGHT - ImGui.getStyle().getCellPaddingY(),
                ImColor.rgb(255, 0, 0)
        );
    }

    private void centerCursorInCell() {
        float offsetY = (TRACK_HEIGHT - ImGui.getTextLineHeight()) / 2f - ImGui.getStyle().getCellPaddingY();
        ImGui.setCursorPosY(ImGui.getCursorPosY() + Math.max(0, offsetY));
    }
}
