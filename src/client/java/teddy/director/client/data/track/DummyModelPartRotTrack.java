package teddy.director.client.data.track;

import imgui.ImGui;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;
import teddy.director.client.data.TimelineData;
import teddy.director.client.screen.window.timeline.TimelineWindow;
import teddy.director.client.utils.imgui.Vec3Input;

public class DummyModelPartRotTrack extends AbstractDummyModelPartTrack<DummyModelPartRotTrack.Keyframe> {
    public static final String TYPE_ID = "dummy_model_part_rot";

    public DummyModelPartRotTrack(TimelineData parentTimeline) {
        super(parentTimeline);
    }

    @Override
    public String getTypeID() {
        return TYPE_ID;
    }

    @Override
    public void update(long ms) {
        KeyframePair<Keyframe> keyframes = getKeyframesAround(ms);
        if (keyframes == null) return;

//        Keyframe before = keyframes.before();
//        Keyframe after = keyframes.after();
//
//        float t = getLerpCoeff(before, after, ms);
//        Vec3 lerpedRot = before.rotation.lerp(after.rotation, t);
//
//        for (UUID controlledDummyUUID : controlledDummies) {
//            DummyEntity dummyEntity = DirectorClient.getScenePlaybackController().getDummyEntity(controlledDummyUUID);
//            dummyEntity.updateModelPartRot(getModelPartPath(), lerpedRot);
//        }
    }

    @Override
    public @NonNull Keyframe createKeyframe(long ms) {
        Keyframe kf = new Keyframe(ms, this);
        addKeyframe(ms, kf);
        return kf;
    }

    public static class Keyframe extends AbstractKeyframe {
        public Vec3 rotation = new Vec3(0, 0, 0);

        private final transient Vec3Input rotInput = new Vec3Input("Position", 0.01f);

        public Keyframe() {
            super();
        }

        public Keyframe(long ms, DummyModelPartRotTrack parent) {
            super(ms, parent);
        }

        @Override
        public void updateInputs() {
            rotInput.setValue(rotation);
        }

        @Override
        protected void drawImGuiWindowContents() {
            ImGui.separatorText("Edit model part position");

            if (rotInput.draw(pos -> rotation = pos))
                TimelineWindow.playhead.setMs(ms);

            getParentTrack().update(TimelineWindow.playhead.getMs());
        }
    }
}
