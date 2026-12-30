package teddy.director.client.screen.window.movie;

import imgui.ImGui;
import imgui.flag.ImGuiKey;
import imgui.flag.ImGuiWindowFlags;
import imgui.type.ImBoolean;
import imgui.type.ImInt;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.MovieData;
import teddy.director.client.data.SceneData;
import teddy.director.client.recording.SceneRecorder;
import teddy.director.client.screen.window.LogsWindow;
import teddy.director.client.screen.window.ShortcutsHelper;
import teddy.director.client.screen.window.scene.SceneWindow;
import teddy.director.client.utils.FolderDialog;
import teddy.director.client.utils.imgui.ConfirmModal;
import teddy.director.client.utils.imgui.FilteredCombo;
import teddy.director.client.utils.imgui.NameInputModal;

import java.io.IOException;
import java.util.List;
import java.util.Map;

public class MovieWindow {
    private static final NameInputModal createMovieModal = new NameInputModal("Create Movie");
    private static final NameInputModal createSceneModal = new NameInputModal("Create Scene");
    private static final NameInputModal renameSceneModal = new NameInputModal("Rename Scene");
    private static final ConfirmModal deleteSceneModal = new ConfirmModal("Delete Scene");
    private static final FilteredCombo scenesCombo = new FilteredCombo("Scenes", "Select a scene...");
    private static final FolderDialog folderDialog = new FolderDialog("Select folder");
    private static final SkinsControl skinsControl = new SkinsControl();

    private static final ImInt selectedExportFPS = new ImInt(60);
    private static final ImBoolean selectedShouldLogFFMpeg = new ImBoolean(false);
    private static final ImBoolean shortcutHelpWindowOpen = new ImBoolean(false);

    private static int currentSelectedSceneIdx = -1;
    private static boolean openSceneRenameModal = false;
    private static boolean openSceneDeleteModal = false;

    private static final ImBoolean renderErrorWindowOpen = new ImBoolean(false);

    private static boolean reloadMoviesCache = false;

    public static void draw() {
        if (ImGui.begin("Movie", null, ImGuiWindowFlags.MenuBar)) {
            drawMenuBar();

            if (DirectorClient.currentMovie == null) {
                ImGui.text("No movie currently loaded");
            }
            else {
                ImGui.text("Current movie: %s".formatted(DirectorClient.currentMovie.name));
                ImGui.separator();

                drawSceneControl();
                skinsControl.draw();
                drawExportControl();
            }

            drawShortcutsHelpWindow();
            drawRenderErrorWindow();

            createMovieModal.draw(name -> {
                reset();

                DirectorClient.createAndSetCurrentMovie(name);
            });
        }

        ImGui.end();
    }

    public static void reset() {
        currentSelectedSceneIdx = -1;

        SceneWindow.reset();
    }

    public static void showRenderError() {
        renderErrorWindowOpen.set(true);
    }

    private static void drawMenuBar() {
        boolean openCreateMoviePopup = false;
        if (ImGui.beginMenuBar()) {
            if (ImGui.beginMenu("File")) {
                if (ImGui.menuItem("New"))
                    openCreateMoviePopup = true;

                if (ImGui.beginMenu("Open")) {
                    for (MovieData.SaveData saveData : MovieData.listAllSavedMovies(reloadMoviesCache)) {
                        if (ImGui.menuItem(saveData.name + "##" + saveData.uuid.toString())) {
                            try {
                                reset();
                                DirectorClient.setCurrentMovie(MovieData.load(saveData.uuid));
                            }
                            catch (IOException e) {
                                LogsWindow.addLog(LogsWindow.Level.ERROR, "Failed to load movie: %s".formatted(e.toString()));
                            }
                        }
                    }

                    ImGui.separator();

                    if (reloadMoviesCache)
                        reloadMoviesCache = false;

                    reloadMoviesCache = ImGui.menuItem("Reload");

                    ImGui.endMenu();
                }

                if (ImGui.menuItem("Save", "Ctrl+S"))
                    saveMovie();

                ImGui.endMenu();
            }

            if (ImGui.beginMenu("Help")) {
                if (ImGui.menuItem("See all shortcuts"))
                    shortcutHelpWindowOpen.set(true);

                ImGui.separator();

                ImGui.textLinkOpenURL("Report a Bug", "https://github.com/TeddouX/director/issues/new?template=bug_report.md");
                ImGui.textLinkOpenURL("Suggest a Feature", "https://github.com/TeddouX/director/issues/new?template=feature_request.md");

                ImGui.endMenu();
            }

            ImGui.endMenuBar();
        }

        if (openCreateMoviePopup)
            createMovieModal.open();
    }

    private static void drawSceneControl() {
        List<SceneData> scenes = DirectorClient.currentMovie.scenes;

        if (!ImGui.collapsingHeader("Scenes##header"))
            return;

        int selected = scenesCombo.draw(
                scenes.size(),
                i -> scenes.get(i).name,
                i -> {
                    if (ImGui.beginPopupContextItem()) {
                        scenesCombo.setSelectedItemIdx(i);
                        currentSelectedSceneIdx = i;

                        SceneWindow.reset();
                        DirectorClient.setCurrentScene(i);

                        if (ImGui.menuItem("Rename"))
                            openSceneRenameModal = true;

                        if (ImGui.menuItem("Delete"))
                            openSceneDeleteModal = true;

                        ImGui.endPopup();
                    }
                }
        );

        if (selected >= 0) {
            SceneWindow.reset();
            DirectorClient.setCurrentScene(selected);
        }

        if (ImGui.button("New scene..."))
            createSceneModal.open();

        if (openSceneDeleteModal) {
            deleteSceneModal.open();
            openSceneDeleteModal = false;
        }

        if (openSceneRenameModal) {
            renameSceneModal.open();
            openSceneRenameModal = false;
        }

        renameSceneModal.draw(name -> DirectorClient.renameScene(currentSelectedSceneIdx, name));

        if (currentSelectedSceneIdx >= 0) {
            String deleteSceneTitle = "Are you sure you want to delete scene \"%s\" ?"
                    .formatted(DirectorClient.getSceneName(currentSelectedSceneIdx));

            deleteSceneModal.draw(deleteSceneTitle, confirm -> {
                if (!confirm) return;

                DirectorClient.deleteScene(currentSelectedSceneIdx);
                DirectorClient.currentScene = null;
                DirectorClient.currentTimeline = null;

                SceneWindow.reset();
                scenesCombo.setSelectedItemIdx(-1);
                currentSelectedSceneIdx = -1;
            });
        }

        createSceneModal.draw(name -> {
            currentSelectedSceneIdx = DirectorClient.createAndAddScene(name);
            scenesCombo.setSelectedItemIdx(currentSelectedSceneIdx);
            DirectorClient.setCurrentScene(currentSelectedSceneIdx);
        });
    }

    private static void drawExportControl() {
        if (!ImGui.collapsingHeader("Export##header"))
            return;

        SceneRecorder.Settings exportSettings = DirectorClient.currentMovie.recordingSettings;

        ImGui.text("Export folder:");
        ImGui.bullet();
        ImGui.textWrapped(exportSettings.outputFolder);

        if (ImGui.button("Select output folder...") && !folderDialog.isOpen())
            folderDialog.open(exportSettings.outputFolder);
        ImGui.sameLine();
        if (ImGui.button("Reset"))
            exportSettings.outputFolder = MovieData.defaultExportFolder();

        ImGui.separator();

        String selectedOutputFolder = folderDialog.poll();
        if (selectedOutputFolder != null)
            exportSettings.outputFolder = selectedOutputFolder;

        if (ImGui.treeNode("Video")) {
            if (ImGui.inputInt("FPS", selectedExportFPS))
                selectedExportFPS.set(Math.clamp(selectedExportFPS.get(), 1, 60));

            exportSettings.fps = selectedExportFPS.get();

            ImGui.treePop();
        }

        ImGui.separator();

        if (ImGui.treeNode("Audio")) {
            float[] pGain = new float[]{ exportSettings.audioGain };
            if (ImGui.dragFloat("Gain", pGain, 0.001f, 0f, Float.MAX_VALUE))
                exportSettings.audioGain = pGain[0];

            if (ImGui.checkbox("Merge Audio", exportSettings.mergeAudio))
                exportSettings.mergeAudio = !exportSettings.mergeAudio;

            ImGui.treePop();
        }

        ImGui.separator();

        if (ImGui.treeNode("Debug")) {
            if (ImGui.checkbox("Log Video", exportSettings.debugVideo))
                exportSettings.debugVideo = !exportSettings.debugVideo;

            if (ImGui.checkbox("Log Audio", exportSettings.debugAudio))
                exportSettings.debugAudio = !exportSettings.debugAudio;

            ImGui.treePop();
        }

        ImGui.separatorText("Render");

        if (ImGui.button("Render all scenes..."))
            DirectorClient.renderAllScenes();
    }

    private static void drawShortcutsHelpWindow() {
        if (!shortcutHelpWindowOpen.get())
            return;

        ImGui.begin("Shortcuts Help", shortcutHelpWindowOpen);

        ImGui.separatorText("All Shortcuts");
        for (Map.Entry<String, ShortcutsHelper.Shortcut> entry : ShortcutsHelper.getRegisteredShortcuts().entrySet()) {
            String name = entry.getKey();
            ShortcutsHelper.Shortcut shortcut = entry.getValue();

            StringBuilder keyStrBuilder = new StringBuilder();
            if (shortcut.hasCtrl()) keyStrBuilder.append("Ctrl+");
            if (shortcut.hasShift()) keyStrBuilder.append("Shift+");
            keyStrBuilder.append(ImGui.getKeyName(shortcut.key()));

            ImGui.bulletText("%s: %s".formatted(name, keyStrBuilder.toString()));
        }

        ImGui.end();
    }

    private static void drawRenderErrorWindow() {
        if (!renderErrorWindowOpen.get()) return;

        ImGui.begin("Render error !", renderErrorWindowOpen);
        ImGui.pushTextWrapPos(0.0f);

        ImGui.text("An error occurred while rendering your movie. ");
        ImGui.text("Check if the export directory still exists and if it's accessible. ");
        ImGui.text("Also try reinstalling FFMpeg. ");
        ImGui.text("If it still doesn't work, report it to github with your logs (maybe even discord soon).");

        ImGui.text("The link to the google search on where to find them:");
        ImGui.sameLine();
        ImGui.textLinkOpenURL("Google", "https://www.google.com/search?q=where+to+find+minecraft+logs");

        ImGui.popTextWrapPos();
        ImGui.end();
    }

    private static void saveMovie() {
        if (DirectorClient.currentMovie == null) return;

        try {
            DirectorClient.currentMovie.save();
        } catch (IOException e) {
            LogsWindow.addLog(LogsWindow.Level.ERROR, "Failed to save movie: %s".formatted(e.toString()));
        }
    }

    static {
        ShortcutsHelper.registerShortcut("Save", ImGuiKey.S, true, false, false, MovieWindow::saveMovie);
    }
}
