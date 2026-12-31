package teddy.director.client;

import com.mojang.brigadier.CommandDispatcher;
import foundry.imgui.fabric.api.event.ImGuiLoadEventsFabric;
import foundry.imgui.fabric.api.event.RenderImGuiEventsFabric;
import imgui.ImGui;
import imgui.ImGuiIO;
import imgui.ImVec2;
import imgui.extension.imguizmo.ImGuizmo;
import imgui.flag.ImGuiConfigFlags;
import imgui.flag.ImGuiKey;
import imgui.flag.ImGuiPopupFlags;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import org.jspecify.annotations.Nullable;
import teddy.director.Director;
import teddy.director.client.data.*;
import teddy.director.client.data.track.AbstractTarget;
import teddy.director.client.data.track.TargetRegistry;
import teddy.director.client.entity.ClientEntities;
import teddy.director.client.entity.rendering.DummyEntityRenderer;
import teddy.director.client.memory.TrackedAllocations;
import teddy.director.client.playback.BlockStatePlaybackController;
import teddy.director.client.playback.EnvironmentState;
import teddy.director.client.playback.MovieSkinsController;
import teddy.director.client.playback.ScenePlaybackController;
import teddy.director.client.playback.event.OneTimePlaybackPausedListeners;
import teddy.director.client.playback.sound.SoundPlaybackController;
import teddy.director.client.recording.SceneRecorder;
import teddy.director.client.rendering.RenderCamera;
import teddy.director.client.rendering.RenderState;
import teddy.director.client.screen.DirectorScreen;
import teddy.director.client.screen.Freecam;
import teddy.director.client.screen.ingame.InGameHUD;
import teddy.director.client.screen.window.LogsWindow;
import teddy.director.client.screen.window.ShortcutsHelper;
import teddy.director.client.screen.window.movie.MovieWindow;
import teddy.director.client.screen.window.scene.SceneWindow;
import teddy.director.client.screen.window.timeline.TimelineWindow;
import teddy.director.client.utils.Named;
import teddy.director.client.utils.Scheduler;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

public class DirectorClient implements ClientModInitializer {
	private static final String ROOT_DIR_NAME = "director";

	private static boolean isActive = true;

	private static IntegratedServer integratedServer;
	private static Minecraft minecraft;
	private static boolean openDirectorScreenNextTick = false;
	private static int clientEntityId = Integer.MIN_VALUE / 2;

	public static final InGameHUD inGameHUD = new InGameHUD();
	public static final RenderState renderState = new RenderState();
	private static final EnvironmentState environmentState = new EnvironmentState();

	private static boolean renderingMovie = false;
	private static volatile boolean shouldStopRenderingMovie = false;
	private static SceneRecorder sceneRecorder = null;
	private static volatile int numRenderedScenes = 0;

	private static boolean isRecordingPlayerPath = false;
	private static PlayerPathData currPlayerPathRecording = null;
	private static int playerPathCountdownSec = 3;
	private static boolean countingDownPlayerPathRecording = false;

	private static final MovieSkinsController skinsController = new MovieSkinsController();
	private static BlockStatePlaybackController bsPlaybackController = null;
	private static final ScenePlaybackController scenePlaybackController = new ScenePlaybackController();
	private static SoundPlaybackController soundPlaybackController = null;

	public static MovieData currentMovie = null;
	public static volatile SceneData currentScene = null;
	public static TimelineData currentTimeline = null;

	@Override
	public void onInitializeClient() {
		ClientEntities.registerAll();
		DirectorKeybinds.registerKeyMappings();
		OneTimePlaybackPausedListeners.init();

		registerEntityRenderers();
		registerEventCallbacks();
		registerImGuiEvents();

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, _) -> registerCommands(dispatcher));

		minecraft = Minecraft.getInstance();

		Scheduler.init();
	}

	public static int nextClientEntityId() {
		return clientEntityId++;
	}

	public static Path rootDir() {
		return FabricLoader.getInstance()
				.getGameDir()
				.resolve(ROOT_DIR_NAME);
	}

	private void registerCommands(CommandDispatcher<FabricClientCommandSource> dispatcher) {
		dispatcher.register(ClientCommands.literal("director").executes(_ -> {
			if (!isActive)
				return 0;

			openDirectorScreenNextTick = true;

			return 1;
		}));
	}

	private void registerEntityRenderers() {
		EntityRenderers.register(ClientEntities.DUMMY, DummyEntityRenderer::new);
	}

	private void registerEventCallbacks() {
		// The mod is only active in singleplayer
		ClientPlayConnectionEvents.JOIN.register((_, _, client) -> {
			boolean isSinglePlayer = client.hasSingleplayerServer();
			isActive = isSinglePlayer;

			if (isSinglePlayer) {
				renderState.renderCamera = new RenderCamera();
				integratedServer = client.getSingleplayerServer();

				bsPlaybackController = new BlockStatePlaybackController(client, integratedServer);
				soundPlaybackController = new SoundPlaybackController(client.getSoundManager(), integratedServer);

				client.getSoundManager().addListener(soundPlaybackController);
			}
		});

		ClientPlayConnectionEvents.DISCONNECT.register((_, _) -> {
			if (!isActive) return;
			isActive = false;

			onQuit();
		});

		ClientLifecycleEvents.CLIENT_STOPPING.register((_) -> {
			if (!isActive) return;
			onQuit();
		});

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (!isActive)
				return;

			inGameHUD.tick();

			if (openDirectorScreenNextTick) {
				openDirectorScreenNextTick = false;
				mc.gui.setScreen(new DirectorScreen());
			}

			if (DirectorKeybinds.openDirectorUIKey.isDown() && !DirectorScreen.active && !inGameHUD.isOpen())
				mc.gui.setScreen(new DirectorScreen());

			if (isRecordingPlayerPath)
				currPlayerPathRecording.savePlayerTransform(mc);

			if (soundPlaybackController != null)
				soundPlaybackController.tick();
		});
	}

	private void registerImGuiEvents() {
		ImGuiLoadEventsFabric.POST.register(() -> {
			ImGuiIO io = ImGui.getIO();

			io.setIniFilename(rootDir().resolve("imgui.ini").toString());
			io.addConfigFlags(ImGuiConfigFlags.DockingEnable);
		});

		RenderImGuiEventsFabric.PRE.register(() -> {
			ImVec2 size = ImGui.getIO().getDisplaySize();

			ImGuizmo.beginFrame();
			ImGuizmo.setOrthographic(false);
			ImGuizmo.setDrawList(ImGui.getBackgroundDrawList());
			ImGuizmo.setRect(0, 0, size.x, size.y);

			boolean popupOpen = ImGui.isPopupOpen("", ImGuiPopupFlags.AnyPopupId | ImGuiPopupFlags.AnyPopupLevel);
			ImGuizmo.enable(!popupOpen);
		});

		RenderImGuiEventsFabric.POST.register(() -> {
			ShortcutsHelper.update();

			if (inGameHUD.isOpen())
				inGameHUD.draw();
			else
				DirectorScreen.renderImGui();
		});
	}

	public static void resetData() {
		currentTimeline = null;
		currentScene = null;
		currentMovie = null;

		scenePlaybackController.refreshScene(currentScene);
	}

	private static void onQuit() {
		try {
			if (currentMovie != null) {
				currentMovie.save();
			}
		} catch (IOException _) {
		}

		TrackedAllocations.freeAll();

		Minecraft.getInstance().execute(() -> {
			renderState.renderCamera.close();
			renderState.renderCamera = null;

			if (sceneRecorder != null)
				sceneRecorder.close();
		});

		resetData();
		inGameHUD.closeAll();
	}

	// --- HELPERS ---

	private static <T extends Named> void delete(List<T> list, int idx, String kind) {
		Director.LOGGER.info("Deleted {} \"{}\"", kind, list.remove(idx).name);
	}

	private static <T extends Named> void rename(List<T> list, int idx, String newName, String kind) {
		T item = list.get(idx);
		Director.LOGGER.info("Renamed {} \"{}\" to \"{}\"", kind, item.name, newName);
		item.name = newName;
	}

	// --- MOVIE ---
	public static void createAndSetCurrentMovie(String name) {
		resetData();

		MovieData movieData = new MovieData(name);
		setCurrentMovie(movieData);

		Director.LOGGER.info("Created movie \"{}\"", movieData.name);
	}

	public static void setCurrentMovie(MovieData movie) {
		resetData();
		skinsController.clear();
		scenePlaybackController.removeAllDummyEntities();

		currentMovie = movie;
		loadAllCurrentMovieSkins();
	}

	private static void loadAllCurrentMovieSkins() {
		for (SkinData skin : currentMovie.getOrderedSkins()) {
			try {
				skinsController.add(skin);
			}
			catch (IOException e) {
				LogsWindow.addLog(
						LogsWindow.Level.ERROR,
						"Failed to load skin \"%s\": %s".formatted(skin.name, e.toString())
				);
			}
		}
	}

	public static void createSkin(String name, String file) throws IOException {
		if (currentMovie == null) return;

		SkinData skinData = new SkinData(name, file);
		skinsController.add(skinData);
		currentMovie.skins.put(skinData.uuid, skinData);
	}

	public static void deleteSkin(int idx) {
		if (currentMovie == null) return;

		SkinData skin = currentMovie.getOrderedSkins().get(idx);
		skinsController.release(skin);
		currentMovie.skins.remove(skin.uuid);
	}

	// --- SCENES ---

	public static String getSceneName(int idx) {
		return currentMovie == null ? "ERROR: No movie selected" : currentMovie.scenes.get(idx).name;
	}

	public static void deleteScene(int idx) {
		if (currentMovie != null) delete(currentMovie.scenes, idx, "scene");
	}

	public static void renameScene(int idx, String newName) {
		if (currentMovie != null) rename(currentMovie.scenes, idx, newName, "scene");
	}

	public static void setCurrentScene(int idx) {
		SceneWindow.reset();

		currentTimeline = null;
		currentScene = currentMovie.scenes.get(idx);
		renderState.renderCamera.cameraData = currentScene.camera;
		if (currentScene.camera != null)
			renderState.renderCamera.pos = currentScene.camera.origPos;

		scenePlaybackController.refreshScene(currentScene);
	}

	public static int createAndAddScene(String name) {
		SceneData sceneData = new SceneData(name);
		sceneData.camera.origPos = Freecam.pos;
		sceneData.camera.origYaw = Freecam.rot.getYawDeg();
		sceneData.camera.origPitch = Freecam.rot.getPitchDeg();

		currentMovie.scenes.add(sceneData);

		scenePlaybackController.refreshScene(currentScene);

		Director.LOGGER.info("Created scene \"{}\"", name);

		return currentMovie.scenes.size() - 1;
	}

	public static void createAndSummonDummy(String name, EntityType<?> displayEntityType) {
		if (currentScene == null) return;

		DummyData dummyData = new DummyData(name);
		dummyData.displayEntityID = BuiltInRegistries.ENTITY_TYPE.getKey(displayEntityType).toString();
		dummyData.pos = Freecam.pos;

		currentScene.dummies.put(dummyData.uuid, dummyData);
		scenePlaybackController.summonDummy(dummyData);
	}

	public static Map<UUID, DummyData> getAllDummies() {
		if (currentScene == null) return new HashMap<>();
		return currentScene.dummies;
	}

	@Nullable
	public static DummyData getDummy(UUID uuid) {
		if (currentScene == null) return null;
		return currentScene.dummies.get(uuid);
	}

	public static void deleteDummy(UUID uuid) {
		if (currentScene == null) return;

		currentScene.dummies.remove(uuid);
		scenePlaybackController.removeDummyEntity(uuid);
	}

	public static void deleteBakedPlayerPath(int idx) {
		if (currentScene == null) return;

		PlayerPathData path = currentScene.getOrderedPaths().get(idx);
		currentScene.bakedPlayerPaths.remove(path.uuid);
	}

	// --- TIMELINES ---

	public static String getTimelineName(int idx) {
		return currentScene == null ? "ERROR: No scene selected" : currentScene.timelines.get(idx).name;
	}

	public static void deleteTimeline(int idx) {
		if (currentScene != null) delete(currentScene.timelines, idx, "timeline");
	}

	public static void renameTimeline(int idx, String newName) {
		if (currentScene != null) rename(currentScene.timelines, idx, newName, "timeline");
	}

	public static void setCurrentTimeline(int idx) {
		TimelineWindow.reset();
		currentTimeline = currentScene.timelines.get(idx);
	}

	public static int createAndAddTimeline(String name) {
		if (currentScene == null) return -1;

		TimelineData timeline = new TimelineData(name, currentScene);
		currentScene.timelines.add(timeline);

		Director.LOGGER.info("Created timeline {}", name);

		return currentScene.timelines.size() - 1;
	}

	// --- TRACKS ---

	public static AbstractTarget getTrackContainer(int idx) {
		return currentTimeline.targets.get(idx);
	}

	public static String getTrackContainerName(int idx) {
		return currentTimeline == null ? "ERROR: No timeline loaded" : currentTimeline.targets.get(idx).name;
	}

	public static void deleteTrackContainer(int idx) {
		if (currentTimeline != null)
			delete(currentTimeline.targets, idx, "track container");
	}

	public static void renameTrackContainer(int idx, String newName) {
		if (currentTimeline != null)
			rename(currentTimeline.targets, idx, newName, "track container");
	}

	public static void createAndAddTarget(String name, String type) {
		if (currentTimeline == null) return;

		try {
			AbstractTarget trackContainer = TargetRegistry.getTrackFactory(type).create(currentTimeline);
			trackContainer.name = name;

			currentTimeline.targets.add(trackContainer);
		}
		catch (IOException e) {
            Director.LOGGER.info("Failed to create track: ", e);
			return;
        }

		Director.LOGGER.info("Created track \"{}\"", name);
	}

	public static void renderAllScenes() {
		SceneData currentSceneAtStart = currentScene;

		sceneRecorder = new SceneRecorder(currentMovie.recordingSettings);
		renderingMovie = true;

		inGameHUD.enterRenderingMovieMode(currentMovie);

		new Thread(() -> {
			Director.LOGGER.info("Started rendering movie \"{}\"", currentMovie.name);

			boolean hasError = false;
			for (SceneData scene : currentMovie.scenes) {
				currentScene = scene;
				scenePlaybackController.refreshScene(currentScene);

				try {
					sceneRecorder.start(scene);
				} catch (IOException e) {
					Director.LOGGER.info("Error while trying to start the scene recorder: ", e);
					hasError = true;

					break;
				}

				CompletableFuture<Void> done = new CompletableFuture<>();
				scenePlaybackController.startPlayback(0, success -> {
					if (success) done.complete(null);
					else done.cancel(true);
				});

				try {
					done.get();
				} catch (InterruptedException | ExecutionException | CancellationException e) {
					// If the future was canceled, we don't really need a trace
					if (!(e instanceof CancellationException)) {
						Director.LOGGER.error("Error while waiting for the scene to finish rendering: ", e);
						hasError = true;
					}

					sceneRecorder.stop();

					break;
				}

				numRenderedScenes += 1;

				if (sceneRecorder.getSettings().mergeAudio)
					inGameHUD.mergingAudio = true;

				sceneRecorder.stop();

				inGameHUD.mergingAudio = false;

				if (shouldStopRenderingMovie)
					break;
			}

			if (hasError) {
				MovieWindow.showRenderError();
			}
			else if (shouldStopRenderingMovie) {
				Director.LOGGER.info("Movie render was cancelled by user.");
				shouldStopRenderingMovie = false;
			}
			else {
				Director.LOGGER.info("Finished rendering movie.");
			}

			minecraft.execute(() -> {
				sceneRecorder.close();
				sceneRecorder = null;
			});

			inGameHUD.exitRenderingMovieMode();

			renderingMovie = false;
			currentScene = currentSceneAtStart;

			numRenderedScenes = 0;

			scenePlaybackController.refreshScene(currentScene);
		}, "movie-renderer").start();
	}

	public static void stopRendering() {
		shouldStopRenderingMovie = true;
	}

	public static void enterPlayerRecordingMode(String name) {
		inGameHUD.enterPlayerPathRecordingMode();
		currPlayerPathRecording = new PlayerPathData(name);

		minecraft.gui.setScreen(null);
	}

	public static void exitPlayerRecordingMode() {
		inGameHUD.playerPathRecordingEnded();
		renderState.shouldRenderScene = false;
		isRecordingPlayerPath = false;
		countingDownPlayerPathRecording = false;

		if (!currPlayerPathRecording.isEmpty()) {
			BlockChangesData bsData = bsPlaybackController.stopRecording();
			currPlayerPathRecording.blockChangesData = bsData;

			if (bsData != null)
				integratedServer.execute(() -> bsPlaybackController.undoAllChanges(bsData));

			currPlayerPathRecording.soundRecordingData = soundPlaybackController.stopRecording();

			currentScene.addPlayerPath(currPlayerPathRecording);
		}

		currPlayerPathRecording = null;
		minecraft.gui.setScreen(new DirectorScreen());
	}

	private static void toggleRecordingPlayer() {
		if (!inGameHUD.isOpen()) return;

		if (countingDownPlayerPathRecording) return;

		if (!isRecordingPlayerPath) {
			if (inGameHUD.shouldRunPlayback())
				renderState.shouldRenderScene = true;

			playerPathCountdownSec = inGameHUD.getPlayerPathCountdownLengthSec();
			inGameHUD.playerPathRecordingCountdown();
			countingDownPlayerPathRecording = true;

			Scheduler.scheduleSeconds(playerPathCountdownSec, () -> {
				// Interrupted
				if (!countingDownPlayerPathRecording) return;

				countingDownPlayerPathRecording = false;
				isRecordingPlayerPath = true;
				inGameHUD.playerPathRecordingStarted();

				if (inGameHUD.shouldRunPlayback())
					scenePlaybackController.startPlayback(inGameHUD.getStartPlaybackAt());

				if (inGameHUD.shouldSaveBSChanges())
					bsPlaybackController.startRecording();

				if (inGameHUD.shouldRecordSound())
					soundPlaybackController.startRecording(() -> minecraft.player.position(), inGameHUD.getSoundRecordRadius());
			});
		}
		else {
			exitPlayerRecordingMode();
		}
	}

	public static boolean isRenderingMovie() {
		return renderingMovie;
	}

	public static @Nullable SceneRecorder getRecorder() {
		return sceneRecorder;
	}

	public static int getPlayerPathCountdownSec() {
		return playerPathCountdownSec;
	}

	public static boolean isRecordingPlayerPath() {
		return isRecordingPlayerPath;
	}

	public static MovieSkinsController getSkinsController() {
		return skinsController;
	}

	public static BlockStatePlaybackController getBsPlaybackController() {
		return bsPlaybackController;
	}

	public static ScenePlaybackController getScenePlaybackController() {
		return scenePlaybackController;
	}

	public static SoundPlaybackController getSoundPlaybackController() {
		return soundPlaybackController;
	}

	public static boolean isActive() {
		return isActive;
	}

	public static int getNumRenderedScenes() {
		return numRenderedScenes;
	}

	public static boolean shouldStopRenderingMovie() {
		return shouldStopRenderingMovie;
	}

	public static EnvironmentState getEnvironmentState() {
		return environmentState;
	}

	static {
		ShortcutsHelper.registerShortcut("Start/Stop recording player path", ImGuiKey.F12, true, false, false, DirectorClient::toggleRecordingPlayer);
		ShortcutsHelper.registerShortcut("Exit player recording mode", ImGuiKey.Escape, true, false, false, () -> {
			if (inGameHUD.getMode() == InGameHUD.Mode.REC_PLAYER_PATH)
				exitPlayerRecordingMode();
		});
	}
}