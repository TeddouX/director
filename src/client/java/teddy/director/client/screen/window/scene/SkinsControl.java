package teddy.director.client.screen.window.scene;

import imgui.ImGui;
import imgui.ImVec2;
import imgui.flag.ImGuiCond;
import imgui.flag.ImGuiWindowFlags;
import imgui.type.ImString;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.SkinData;
import teddy.director.client.rendering.ScenePlaybackController;
import teddy.director.client.screen.window.LogsWindow;
import teddy.director.client.utils.FileDialog;
import teddy.director.client.utils.imgui.ConfirmModal;
import teddy.director.client.utils.imgui.NameInputModal;

import java.io.File;
import java.io.IOException;
import java.util.List;

public class SkinsControl {
    private static final String NEW_SKIN_MODAL_NAME = "New Skin";

    private final ConfirmModal skinDeleteConfirmModal = new ConfirmModal("Delete Skin");
    private final NameInputModal skinRenameModal = new NameInputModal("Rename Skin");
    private final FileDialog fileDialog = new FileDialog("Select skin texture", new String[]{"*.png"}, "PNG Files");
    private final ImString skinNameImString = new ImString();
    private String selectedSkinFile = null;
    private int popupSkinIdx = -1;

    public SkinsControl() {}

    public void draw() {
        if (!ImGui.collapsingHeader("Skins##header"))
            return;

        if (ImGui.button("Add skin"))
            ImGui.openPopup(NEW_SKIN_MODAL_NAME);

        drawAllSkinsTreeNode();
        drawNewSkinModal();
    }

    public void drawAllSkinsTreeNode() {
        List<SkinData> skins = DirectorClient.currentScene.getOrderedSkins();

        boolean shouldOpenRenameModal = false;
        boolean shouldOpenDeleteModal = false;

        if (ImGui.treeNode("All Skins")) {
            for (int i = 0; i < skins.size(); i++) {
                SkinData skin = skins.get(i);
                ImGui.selectable(skin.name);

                if (ImGui.beginPopupContextItem()) {
                    if (ImGui.menuItem("Reload")) {
                        try {
                            ScenePlaybackController.skins.reload(skin);
                        }
                        catch (IOException e) {
                            LogsWindow.addLog(
                                    LogsWindow.Level.ERROR,
                                    "Failed to reload skin \"%s\": %s".formatted(skin.name, e.toString())
                            );
                        }
                    }

                    ImGui.separator();

                    if (ImGui.menuItem("Rename")) {
                        popupSkinIdx = i;
                        shouldOpenRenameModal = true;
                    }

                    if (ImGui.menuItem("Change path")) {
                        fileDialog.open(homeFolder());
                        skin.path = fileDialog.get();

                        try {
                            ScenePlaybackController.skins.reload(skin);
                        } catch (IOException e) {
                            LogsWindow.addLog(
                                    LogsWindow.Level.ERROR,
                                    "Failed to reload skin \"%s\": %s".formatted(skin.name, e.toString())
                            );
                        }
                    }

                    if (ImGui.menuItem("Delete")) {
                        popupSkinIdx = i;
                        shouldOpenDeleteModal = true;
                    }

                    ImGui.endPopup();
                }

                ImGui.sameLine();
                ImGui.textDisabled(skin.path);
            }

            ImGui.treePop();
        }

        if (shouldOpenDeleteModal) skinDeleteConfirmModal.open();
        if (shouldOpenRenameModal) skinRenameModal.open();

        if (popupSkinIdx != -1) {
            SkinData popupSkin = skins.get(popupSkinIdx);

            skinDeleteConfirmModal.draw("Are you sure you want to delete %s".formatted(popupSkin.name), confirmed -> {
                if (!confirmed) return;

                DirectorClient.deleteSkin(popupSkinIdx);
                popupSkinIdx = -1;
            });

            skinRenameModal.draw(newName -> {
                popupSkin.name = newName;
                popupSkinIdx = -1;
            });
        }
    }

    public void drawNewSkinModal() {
        ImVec2 center = ImGui.getMainViewport().getCenter();
        ImGui.setNextWindowPos(center, ImGuiCond.Appearing, new ImVec2(0.5f, 0.5f));

        if (!ImGui.beginPopupModal(NEW_SKIN_MODAL_NAME, null, ImGuiWindowFlags.AlwaysAutoResize))
            return;

        if (ImGui.button("Select skin file...")) {
            fileDialog.open(homeFolder());
            selectedSkinFile = fileDialog.get();
        }

        ImGui.textDisabled("Selected skin file: %s".formatted(selectedSkinFile == null ? "none" : selectedSkinFile));

        ImGui.inputText("Name", skinNameImString);

        if (ImGui.button("Done")) {
            String name = skinNameImString.get();
            if (!name.isEmpty() && selectedSkinFile != null) {
                try {
                    DirectorClient.createSkin(name, selectedSkinFile);
                }
                catch (IOException e) {
                    LogsWindow.addLog(
                            LogsWindow.Level.ERROR,
                            "Failed to create skin \"%s\": %s".formatted(name, e.toString())
                    );
                }
                finally {
                    resetNewSkinModalData();
                    ImGui.closeCurrentPopup();
                }
            }
        }

        ImGui.sameLine();

        if (ImGui.button("Cancel")) {
            resetNewSkinModalData();
            ImGui.closeCurrentPopup();
        }

        ImGui.endPopup();
    }

    public void resetNewSkinModalData() {
        skinNameImString.clear();
        selectedSkinFile = null;
    }

    private static String homeFolder() {
        return System.getProperty("user.home") + File.separator;
    }
}
