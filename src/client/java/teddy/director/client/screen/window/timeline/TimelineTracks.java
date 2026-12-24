package teddy.director.client.screen.window.timeline;

import imgui.ImColor;
import imgui.ImDrawList;
import imgui.ImGui;
import imgui.ImVec2;
import imgui.flag.ImGuiTableBgTarget;
import imgui.flag.ImGuiTableFlags;
import imgui.flag.ImGuiTreeNodeFlags;
import teddy.director.client.utils.imgui.ImGuiColors;

public class TimelineTracks {
    private static final float TRACK_HEIGHT = 26;
    private static final float KEYFRAME_HALF_WIDTH = 6;
    private static final float KEYFRAME_HALF_HEIGHT = 6;

    private static final float MS_LINE_HEIGHT = 6;
    private static final float SECOND_LINE_HEIGHT = 10;

    public float startPosX = 0f;
    public float endPosY = 0f;

    public void draw(ImDrawList dl, ImVec2 windowOrigin, ImVec2 windowSize) {
        drawTracks();
        drawMillis(dl, windowOrigin, windowSize);
    }

    public void reset() {
        startPosX = 0f;
    }

    private void drawTracks() {
        ImGui.setCursorPosY(ImGui.getCursorPosY() + TimelinePlayhead.DRAGGABLE_AREA_HEIGHT);

        int flags = ImGuiTableFlags.Borders
                | ImGuiTableFlags.Resizable
                | ImGuiTableFlags.NoPadOuterX
                | ImGuiTableFlags.NoPadInnerX;

        if (ImGui.beginTable("tracks", 2, flags)) {
            ImGui.tableSetupColumn("Name");
            ImGui.tableSetupColumn("Track");

            for (int i = 1; i <= 10; i ++) {
                ImGui.tableNextRow(0, TRACK_HEIGHT);
                ImGui.tableSetColumnIndex(0);
                ImGui.tableSetBgColor(ImGuiTableBgTarget.RowBg0, ImColor.rgb(25, 25, 25));

                ImGui.tableSetColumnIndex(1);
                startPosX = ImGui.getCursorScreenPosX();
                ImGui.tableSetColumnIndex(0);

                float aa = (TRACK_HEIGHT - ImGui.getTextLineHeight()) / 2f - ImGui.getStyle().getCellPaddingY();
                ImGui.setCursorPosY(ImGui.getCursorPosY() + Math.max(0, aa));

                boolean open = ImGui.treeNodeEx("Track container n°%d".formatted(i), ImGuiTreeNodeFlags.SpanAvailWidth);
                if (open) {
                    for (int j = 0; j < i; j++) {
                        ImGui.tableNextRow(0, TRACK_HEIGHT);
                        ImGui.tableSetColumnIndex(0);

                        float offsetY = (TRACK_HEIGHT - ImGui.getTextLineHeight()) / 2f - ImGui.getStyle().getCellPaddingY();
                        ImGui.setCursorPosY(ImGui.getCursorPosY() + Math.max(0, offsetY));

                        ImGui.text(String.valueOf(j));

                        ImGui.tableSetColumnIndex(1);
                        float startY = ImGui.getCursorScreenPosY();

                        ImGui.getWindowDrawList().addRect(
                                startPosX, startY - ImGui.getStyle().getCellPaddingY() / 2,
                                startPosX + 100, startY + TRACK_HEIGHT - ImGui.getStyle().getCellPaddingY(),
                                ImColor.rgb(255, 0, 0)
                        );
                    }

                    ImGui.treePop();
                }
            }

            ImGui.endTable();
        }

        endPosY = ImGui.getCursorScreenPosY() - ImGui.getStyle().getItemSpacingY();
    }

    private void drawMillis(ImDrawList dl, ImVec2 windowOrigin, ImVec2 windowSize) {
        long numLines = TimelineWindow.scrollMs;
        float separation = TimelineWindow.tickSeparation();

        for (int i = 0; ; i++) {
            float drawX = startPosX + i * separation;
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
}
