package teddy.director.client.data.track;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import imgui.ImGui;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.BlockChangesData;
import teddy.director.client.data.PlayerPathData;
import teddy.director.client.data.sound.SoundRecordingData;
import teddy.director.client.data.TimelineData;
import teddy.director.client.data.track.property.AbstractPropertyTrack;
import teddy.director.client.data.track.property.FollowPathTrack;
import teddy.director.client.data.track.property.TrackType;
import teddy.director.client.data.track.property.Vec3PropertyTrack;
import teddy.director.client.entity.DummyEntity;
import teddy.director.client.screen.Freecam;
import teddy.director.client.utils.imgui.ImGuiRendering;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

public class DummyTarget extends AbstractTarget {
    public static final String ID = "dummy";

    public @Nullable UUID controlledDummy = null;
    private int lastAppliedBlockChangeTick = -1;
    private Vec3 offsetPos = Vec3.ZERO;
    private int lastPathTick = -1;
    private int lastSoundTick = -1;

    public DummyTarget(TimelineData parentTimeline) {
        super(parentTimeline);
    }

    @Override
    public String getID() {
        return ID;
    }

    @Override
    protected List<AbstractPropertyTrack<?>> initProperties() {
        return List.of(
                new FollowPathTrack(TrackType.FOLLOW_TRACK, this, (ms, path) -> updatePath(ms, (FollowPathTrack) path))
                        .shouldSnapToTicks(true),

                new Vec3PropertyTrack(TrackType.POSITION, this,
                        (ms, track) -> updatePosition(ms, (Vec3PropertyTrack) track),
                        (kf, _) -> {
                            if (ImGui.button("Copy freecam pos")) {
                                kf.value = Freecam.pos;
                                return true;
                            }
                            return false;
                        }).defaultValSupplier(() -> {
                            if (controlledDummy != null) {
                                DummyEntity dummyEntity = getDummyEntity();
                                if (dummyEntity == null) return Vec3.ZERO;
                                else return dummyEntity.position();
                            }
                            else {
                                return Vec3.ZERO;
                            }
                        }),

                new Vec3PropertyTrack(TrackType.POS_OFFSET, this, (ms, track) -> updatePosOffset(ms, (Vec3PropertyTrack) track), null)
        );
    }

    @Override
    public void drawEditWindowContents() {
        ImGui.separatorText("Controlled Dummy");
        UUID selected = ImGuiRendering.drawDummySelectCombo(parentScene().dummies, controlledDummy);
        if (selected != null)
            controlledDummy = selected;
    }

    @Override
    public boolean hasEditWindow() {
        return true;
    }

    @Override
    public void save(JsonObject obj, Gson gson) throws IOException {
        super.save(obj, gson);

        if (controlledDummy != null)
            obj.addProperty("controlled_dummy", controlledDummy.toString());
    }

    @Override
    public void load(JsonObject obj, Gson gson) throws IOException {
        super.load(obj, gson);

        controlledDummy = obj.has("controlled_dummy") ? UUID.fromString(obj.get("controlled_dummy").getAsString()) : null;
    }

    @Override
    public boolean isValid() {
        return controlledDummy != null;
    }

    @Override
    public String getInvalidReason() {
        if (isValid()) return super.getInvalidReason();
        else return "No controlled dummy selected";
    }

    private void updatePosition(long ms, Vec3PropertyTrack track) {
        updatePosition(ms, track, false);
    }

    private void updatePosOffset(long ms, Vec3PropertyTrack track) {
        updatePosition(ms, track, true);
    }

    private void updatePath(long ms, FollowPathTrack track) {
        if (controlledDummy == null) return;

        var kf = track.getKeyframeBeforeOrAt(ms);
        if (kf == null) return;

        int tick = msToTick(ms);

        PlayerPathData pathData = kf.value.getPath();

        if (pathData == null) return;

        int numTicks = pathData.ticks.size();
        int relativeTick = tick - kf.getTick();
        int idx = Math.min(relativeTick, numTicks - 1);
        if (idx >= 0) {
            int nextIdx = Math.min(idx + 1, numTicks - 1);

            PlayerPathData.Tick pathTick1 = pathData.ticks.get(idx);
            PlayerPathData.Tick pathTick2 = pathData.ticks.get(nextIdx);
            DummyEntity dummyEntity = getDummyEntity();

            if (dummyEntity == null) return;

            long pathTick1Ms = (kf.getTick() + idx) * 1000L / 20;
            long pathTick2Ms = (kf.getTick() + nextIdx) * 1000L / 20;

            long dPathTick = pathTick2Ms - pathTick1Ms;
            double t = (double) (ms - pathTick1Ms) / dPathTick;

            // We have reached the end
            if (dPathTick == 0) t = 0;

            Vec3 lerpedPos = pathTick1.pos().lerp(pathTick2.pos(), t);
            float xRot = (float) Mth.rotLerp(t, pathTick1.xRot(), pathTick2.xRot());
            float body = (float) Mth.rotLerp(t, pathTick1.yBodyRot(), pathTick2.yBodyRot());
            float head = (float) Mth.rotLerp(t, pathTick1.yHeadRot(), pathTick2.yHeadRot());

            dummyEntity.setOldPosAndRot();

            dummyEntity.setPos(lerpedPos.add(offsetPos));
            dummyEntity.setXRot(xRot);
            dummyEntity.yBodyRot = body;
            dummyEntity.yHeadRot = head;

            if (tick == lastPathTick) return;
            lastPathTick = tick;

            if (pathTick1.swung())
                dummyEntity.swing();

            dummyEntity.currentSwingDuration = pathTick1.currentSwingDuration();
            dummyEntity.crouching = pathTick1.sneaking();
        }

        if (kf.value.playbackBlockChanges) {
            BlockChangesData data = pathData.blockChangesData;
            if (data != null) {
                boolean changed = DirectorClient.getBsPlaybackController().tickTo(
                        relativeTick, data,
                        kf.value.doBlockBreakEffects,
                        lastAppliedBlockChangeTick
                );

                if (changed)
                    lastAppliedBlockChangeTick = relativeTick;
            }
        }

        if (kf.value.playbackSounds && tick != lastSoundTick) {
            SoundRecordingData data = pathData.soundRecordingData;
            if (data != null)
                DirectorClient.getSoundPlaybackController().tickTo(relativeTick, pathData.soundRecordingData);

            lastSoundTick = tick;
        }
    }

    private void updatePosition(long ms, Vec3PropertyTrack track, boolean isOffset) {
        if (controlledDummy == null) return;

        var keyframes = track.getKeyframesAround(ms);
        if (keyframes == null) return;

        var before = keyframes.getBefore();
        var after = keyframes.getAfter();

        double t = getEaseCoeff(ms, before, after);
        Vec3 lerpedPos = before.easing.apply(t, before.easingParam1, before.easingParam2, before.value, after.value);

        DummyEntity dummyEntity = DirectorClient.getScenePlaybackController().getDummyEntity(controlledDummy);
        if (dummyEntity == null) {
            controlledDummy = null;
        }
        else {
            dummyEntity.setOldPosAndRot();

            if (isOffset)
                offsetPos = lerpedPos;
            else
                dummyEntity.setPos(lerpedPos.add(offsetPos));
        }
    }

    private @Nullable DummyEntity getDummyEntity() {
        if (controlledDummy == null) return null;

        DummyEntity dummyEntity = DirectorClient.getScenePlaybackController().getDummyEntity(controlledDummy);
        if (dummyEntity == null) {
            controlledDummy = null;
            return null;
        }
        return dummyEntity;
    }
}
