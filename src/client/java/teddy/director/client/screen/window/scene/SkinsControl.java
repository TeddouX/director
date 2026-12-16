package teddy.director.client.screen.window.scene;

import imgui.ImGui;
import imgui.ImVec2;
import imgui.flag.ImGuiCond;
import imgui.flag.ImGuiWindowFlags;
import imgui.type.ImString;
import teddy.director.Director;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.SkinData;
import teddy.director.client.rendering.ScenePlaybackController;
import teddy.director.client.utils.FileDialog;

import java.io.File;
import java.io.IOException;

public class SkinsControl {
    private static final String NEW_SKIN_MODAL_NAME = "New Skin";

    private final FileDialog fileDialog = new FileDialog("Select skin texture", new String[]{"*.png"}, "PNG Files");
    private final ImString skinNameImString = new ImString();
    private String selectedSkinFile = null;

    public SkinsControl() {}

    public void draw() {
        if (!ImGui.collapsingHeader("Skins##header"))
            return;

        if (ImGui.button("Add skin"))
            ImGui.openPopup(NEW_SKIN_MODAL_NAME);

        if (ImGui.treeNode("All Skins")) {
            for (SkinData skin : DirectorClient.currentScene.skins.values()) {
                ImGui.selectable(skin.name);
                ImGui.sameLine();
                ImGui.textDisabled(skin.path);
            }

            ImGui.treePop();
        }

        drawNewSkinModal();
    }

    public void drawNewSkinModal() {
        ImVec2 center = ImGui.getMainViewport().getCenter();
        ImGui.setNextWindowPos(center, ImGuiCond.Appearing, new ImVec2(0.5f, 0.5f));

        if (!ImGui.beginPopupModal(NEW_SKIN_MODAL_NAME, null, ImGuiWindowFlags.AlwaysAutoResize))
            return;

        if (ImGui.button("Select skin file..."))
            fileDialog.open(System.getProperty("user.home") + File.separator);
        ImGui.textDisabled("Selected skin file: %s".formatted(selectedSkinFile == null ? "none" : selectedSkinFile));

        String selectedFile = fileDialog.poll();
        if (selectedFile != null)
            selectedSkinFile = selectedFile;

        ImGui.inputText("Name", skinNameImString);

        if (ImGui.button("Done")) {
            String name = skinNameImString.get();
            if (!name.isEmpty() && selectedSkinFile != null) {
                SkinData skinData = new SkinData(name, selectedSkinFile);

                try {
                    ScenePlaybackController.skins.add(skinData);
                }
                catch (IOException e) {
                    Director.LOGGER.error(e.getMessage());
                    // TODO: error modal
                }
                finally {
                    DirectorClient.currentScene.skins.put(skinData.uuid, skinData);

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
}
