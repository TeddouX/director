package teddy.director.client.screen.window.scene;

import imgui.ImGui;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.PlayerPathData;
import teddy.director.client.utils.imgui.ConfirmModal;
import teddy.director.client.utils.imgui.NameInputModal;

import java.util.List;

public class PlayerPathsControl {
    private static final NameInputModal createRecordingModal = new NameInputModal("Create Player Path Recording");

    private final ConfirmModal pathDeleteModal = new ConfirmModal("Delete Path");
    private final NameInputModal pathRenameModal = new NameInputModal("Rename Path");

    private int popupPathIdx = -1;

    public PlayerPathsControl() {}

    public void draw() {
        if (!ImGui.collapsingHeader("Baked Player Paths##header"))
            return;

        if (ImGui.button("Start recording"))
            createRecordingModal.open();

        boolean shouldOpenRenameModal = false;
        boolean shouldOpenDeleteModal = false;
        List<PlayerPathData> paths = DirectorClient.currentScene.getOrderedPaths();
        if (ImGui.treeNode("All Recordings")) {

            for (int i = 0; i < paths.size(); i++) {
                PlayerPathData pathData = paths.get(i);

                ImGui.selectable(pathData.name + "###" + pathData.uuid);

                if (ImGui.beginPopupContextItem()) {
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
    }
}
