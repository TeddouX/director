package teddy.director.client.data.track;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import imgui.ImGui;
import imgui.type.ImBoolean;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.PlayerPathData;
import teddy.director.client.data.DummyData;
import teddy.director.client.data.BlockChangesData;
import teddy.director.client.entity.DummyEntity;
import teddy.director.client.rendering.controller.BlockStatePlaybackController;
import teddy.director.client.rendering.controller.ScenePlaybackController;
import teddy.director.client.screen.window.timeline.TimelineWindow;
import teddy.director.client.utils.imgui.FilteredCombo;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public class PlayerPathTrack extends AbstractTrack<PlayerPathTrack.Keyframe> {
    public static final String TYPE_ID = "player_path";

    private UUID controlledDummy = null;
    private int lastAppliedBlockChangeTick = -1;

    @Override
    public String getTypeID() {
        return TYPE_ID;
    }

    @Override
    public void save(JsonObject obj, Gson gson) {
        super.save(obj, gson);
        if (controlledDummy != null)
            obj.addProperty("controlled_dummy", controlledDummy.toString());
    }

    @Override
    public void load(JsonObject obj, Gson gson) {
        super.load(obj, gson);
        this.controlledDummy = obj.has("controlled_dummy") ? UUID.fromString(obj.get("controlled_dummy").getAsString()) : null;
    }

    @Override
    public void update(long ms) {
        if (controlledDummy == null) return;

        Keyframe kf = getKeyframeBeforeOrAt(ms);
        if (kf == null) return;

        int tick = msToTick(ms);
        UUID pathUUID = kf.pathUUID;

        if (pathUUID == null) return;

        PlayerPathData pathData = DirectorClient.currentScene.bakedPlayerPaths.get(pathUUID);

        int numTicks = pathData.ticks.size();
        int idx = Math.min(tick - kf.getStartingTick(), numTicks - 1);
        if (idx >= 0) {
            int nextIdx = Math.min(idx + 1, numTicks - 1);

            PlayerPathData.Tick pathTick1 = pathData.ticks.get(idx);
            PlayerPathData.Tick pathTick2 = pathData.ticks.get(nextIdx);
            DummyEntity dummyEntity = ScenePlaybackController.getDummyEntity(controlledDummy);

            long pathTick1Ms = (kf.getStartingTick() + idx) * MS_PER_TICK;
            long pathTick2Ms = (kf.getStartingTick() + nextIdx) * MS_PER_TICK;

            long dPathTick = pathTick2Ms - pathTick1Ms;
            double t = (double) (ms - pathTick1Ms) / dPathTick;

            // We have reached the end
            if (dPathTick == 0) t = 0;

            Vec3 lerpedPos = pathTick1.pos().lerp(pathTick2.pos(), t);
            float xRot = (float)Mth.rotLerp(t, pathTick1.xRot(), pathTick2.xRot());
            float body = (float)Mth.rotLerp(t, pathTick1.yBodyRot(), pathTick2.yBodyRot());
            float head = (float)Mth.rotLerp(t, pathTick1.yHeadRot(), pathTick2.yHeadRot());

            dummyEntity.setPos(lerpedPos.x, lerpedPos.y, lerpedPos.z);
            dummyEntity.setXRot(xRot);
            dummyEntity.yBodyRot = body;
            dummyEntity.yHeadRot = head;
            dummyEntity.crouching = pathTick1.sneaking();
            dummyEntity.sprinting = pathTick1.sprinting();

            if (pathTick1.swinging())
                dummyEntity.swing();

            dummyEntity.currentSwingDuration = pathTick1.currentSwingDuration();

            dummyEntity.setOldPosAndRot();
        }

        if (kf.playbackBlockChanges) {
            BlockChangesData data = pathData.blockChangesData;
            if (data != null) {
                boolean changed = BlockStatePlaybackController.tickTo(tick, data, kf.doBlockBreakEffects, lastAppliedBlockChangeTick);
                if (changed)
                    lastAppliedBlockChangeTick = tick;
            }
        }
    }

    @Override
    public @NonNull Keyframe createKeyframe(long ms) {
        Keyframe kf = new Keyframe(ms);
        addKeyframe(ms, kf);
        return kf;
    }

    @Override
    public void drawEditWindowContents() {
        ImGui.separatorText("Controlled Dummy");

        Map<UUID, DummyData> allDummies = DirectorClient.getAllDummies();

        String comboDefault = "Set controlled dummy...";
        if (controlledDummy != null)
            comboDefault = allDummies.get(controlledDummy).name;

        if (ImGui.beginCombo("Dummy##combo", comboDefault)) {
            boolean anyDrawn = false;
            for (DummyData dummy : allDummies.values()) {
                if (!dummy.isPlayer()) continue;

                anyDrawn = true;
                if (ImGui.selectable(dummy.name))
                    controlledDummy = dummy.uuid;
            }

            if (!anyDrawn)
                ImGui.textDisabled("There are no player dummies in this scene");

            ImGui.endCombo();
        }
    }

    @Override
    public boolean isInvalid() {
        return controlledDummy == null;
    }

    @Override
    public String getInvalidReason() {
        if (controlledDummy == null) return "No controlled dummy selected";
        else return "";
    }

    public static class Keyframe extends AbstractKeyframe {
        private transient final FilteredCombo pathsCombo = new FilteredCombo("Path", "Select a path...");
        private transient final ImBoolean playbackBlockChangesIB = new ImBoolean(true);
        private transient final ImBoolean doBlockBreakEffectsIB = new ImBoolean(true);

        public UUID pathUUID = null;

        public boolean playbackBlockChanges = true;
        public boolean doBlockBreakEffects = true;

        public Keyframe() { super(); }

        public Keyframe(long ms) {
            super(ms);
        }

        @Override
        public void updateInputs() {
            playbackBlockChangesIB.set(playbackBlockChanges);
        }

        @Override
        protected void drawImGuiWindowContents() {
            List<PlayerPathData> paths = DirectorClient.currentScene.getOrderedPaths();
            ImGui.separatorText("Select Track");

            int selectedIdx = pathsCombo.draw(paths.size(), i -> paths.get(i).name);
            if (selectedIdx >= 0) {
                PlayerPathData path = getPath();
                if (path != null) {
                    if (path.blockChangesData != null)
                        BlockStatePlaybackController.undoAllChanges(path.blockChangesData);

                    ((PlayerPathTrack)track).lastAppliedBlockChangeTick = -1;
                }

                pathUUID = paths.get(selectedIdx).uuid;
                TimelineWindow.playhead.setMs(ms);
            }

            if (pathUUID != null) {
                PlayerPathData path = getPath();
                if (path == null) return;

                ImGui.separatorText("Track Info");

                int lengthTicks = path.lengthTicks();
                ImGui.text("Length (in ticks): %d".formatted(lengthTicks));
                ImGui.text("Length (in seconds): %.2f".formatted((float)lengthTicks * SECOND_PER_TICK));
                ImGui.text("End (in seconds): %.2f".formatted((float)getEndMs() / 1000));

                if (path.blockChangesData != null) {
                    ImGui.separatorText("Block Changes Playback");
                    ImGui.checkbox("Enable block changes playback", playbackBlockChangesIB);
                    playbackBlockChanges = playbackBlockChangesIB.get();

                    ImGui.checkbox("Do block break effects", doBlockBreakEffectsIB);
                    doBlockBreakEffects = doBlockBreakEffectsIB.get();
                }
            }
        }

        @Override
        public long getDurationMs() {
            PlayerPathData path = getPath();
            if (path == null) return 0;
            return path.lengthTicks() * MS_PER_TICK;
        }

        @Override
        public boolean snapToTicks() {
            return true;
        }

        private @Nullable PlayerPathData getPath() {
            PlayerPathData path = DirectorClient.currentScene.bakedPlayerPaths.get(pathUUID);
            // The path was deleted
            if (path == null) {
                pathUUID = null;
                return null;
            }

            return path;
        }
    }
}
