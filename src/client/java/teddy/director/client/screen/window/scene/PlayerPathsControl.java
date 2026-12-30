package teddy.director.client.screen.window.scene;

import imgui.ImGui;
import imgui.ImVec2;
import imgui.flag.ImGuiCond;
import imgui.flag.ImGuiWindowFlags;
import org.jspecify.annotations.Nullable;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.PlayerPathData;
import teddy.director.client.data.TimelineData;
import teddy.director.client.data.track.AbstractTarget;
import teddy.director.client.data.track.SoundTarget;
import teddy.director.client.data.track.property.AbstractPropertyTrack;
import teddy.director.client.data.track.property.RecordedSoundsTrack;
import teddy.director.client.utils.imgui.ConfirmModal;
import teddy.director.client.utils.imgui.ImGuiColors;
import teddy.director.client.utils.imgui.NameInputModal;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class PlayerPathsControl {
    private static final NameInputModal createRecordingModal = new NameInputModal("Create Player Path Recording");

    private final ConfirmModal pathDeleteModal = new ConfirmModal("Delete Path");
    private final NameInputModal pathRenameModal = new NameInputModal("Rename Path");

    private final List<AbstractTarget> possibleTargets = new ArrayList<>();
    private @Nullable AbstractTarget selectedTarget = null;
    private boolean hasNoSelectedTargetError = false;
    private PlayerPathData rightClickPlayerPath = null;

    private int popupPathIdx = -1;

    public PlayerPathsControl() {}

    public void draw() {
        if (!ImGui.collapsingHeader("Baked Player Paths##header"))
            return;

        if (ImGui.button("Start recording"))
            createRecordingModal.open();

        boolean shouldOpenRenameModal = false;
        boolean shouldOpenDeleteModal = false;
        boolean shouldOpenExtractModal = false;
        List<PlayerPathData> paths = DirectorClient.currentScene.getOrderedPaths();
        if (ImGui.treeNode("All Recordings")) {

            for (int i = 0; i < paths.size(); i++) {
                PlayerPathData pathData = paths.get(i);

                ImGui.selectable(pathData.name + "###" + pathData.uuid);

                if (ImGui.beginPopupContextItem()) {
                    if (pathData.soundRecordingData != null) {
                        if (ImGui.menuItem("Convert sound to track")) {
                            rightClickPlayerPath = pathData;
                            possibleTargets.clear();

                            for (TimelineData timeline : DirectorClient.currentScene.timelines) {
                                for (AbstractTarget target : timeline.targets)
                                    if (Objects.equals(target.getID(), SoundTarget.ID))
                                        possibleTargets.add(target);
                            }

                            shouldOpenExtractModal = true;
                        }

                        ImGui.separator();
                    }

                    if (ImGui.menuItem("Rename")) {
                        popupPathIdx = i;
                        shouldOpenRenameModal = true;

                        pathRenameModal.setDefaultName(pathData.name);
                    }

                    if (ImGui.menuItem("Delete")) {
                        popupPathIdx = i;
                        shouldOpenDeleteModal = true;
                    }

                    ImGui.endPopup();
                }
            }

            ImGui.treePop();
        }

        if (shouldOpenDeleteModal) pathDeleteModal.open();
        if (shouldOpenRenameModal) pathRenameModal.open();
        if (shouldOpenExtractModal) ImGui.openPopup("Select a target");

        createRecordingModal.draw(DirectorClient::enterPlayerRecordingMode);

        if (popupPathIdx >= 0) {
            PlayerPathData pathData = paths.get(popupPathIdx);

            pathDeleteModal.draw("Are you sure you want to delete path \"%s\"".formatted(pathData.name), confirmed -> {
                if (!confirmed) return;

                DirectorClient.deleteBakedPlayerPath(popupPathIdx);
                popupPathIdx = -1;
            });

            pathRenameModal.draw(newName -> {
                pathData.name = newName;
                popupPathIdx = -1;
            });
        }

        drawExtractSoundsPopupData();
    }

    private void drawExtractSoundsPopupData() {
        ImVec2 center = ImGui.getMainViewport().getCenter();
        ImGui.setNextWindowPos(center, ImGuiCond.Appearing, new ImVec2(0.5f, 0.5f));
        if (ImGui.beginPopupModal("Select a target", null, ImGuiWindowFlags.AlwaysAutoResize)) {
            String preview = selectedTarget == null ? "Select a target..." : selectedTarget.name;
            if (ImGui.beginCombo("Target", preview)) {
                for (AbstractTarget target : possibleTargets) {
                    if (ImGui.selectable("Target \"%s\" in Timeline \"%s\"".formatted(target.name, target.parentTimeline().name), target == selectedTarget))
                        selectedTarget = target;
                }

                ImGui.endCombo();
            }

            if (hasNoSelectedTargetError)
                ImGui.textColored(ImGuiColors.withAlpha(ImGuiColors.ERROR_TEXT), "Please select a target.");

            if (ImGui.button("Done")) {
                if (selectedTarget == null) {
                    hasNoSelectedTargetError = true;
                }
                else {
                    for (AbstractPropertyTrack<?> track : selectedTarget.getTracks()) {
                        if (track instanceof RecordedSoundsTrack recordedSoundsTrack)
                            recordedSoundsTrack.loadFromPlayerPath(rightClickPlayerPath);
                    }

                    resetExtractSoundsPopupData();
                    ImGui.closeCurrentPopup();
                }
            }

            ImGui.sameLine();

            if (ImGui.button("Cancel")) {
                resetExtractSoundsPopupData();
                ImGui.closeCurrentPopup();
            }

            ImGui.endPopup();
        }
    }

    private void resetExtractSoundsPopupData() {
        possibleTargets.clear();
        rightClickPlayerPath = null;
        selectedTarget = null;
    }
}
