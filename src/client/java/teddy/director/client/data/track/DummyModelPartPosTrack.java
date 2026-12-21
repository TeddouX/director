package teddy.director.client.data.track;

import imgui.ImGui;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;
import teddy.director.client.entity.DummyEntity;
import teddy.director.client.rendering.controller.ScenePlaybackController;
import teddy.director.client.screen.window.timeline.TimelineWindow;
import teddy.director.client.utils.imgui.Vec3Input;

import java.util.UUID;

public class DummyModelPartPosTrack extends AbstractDummyModelPartTrack<DummyModelPartPosTrack.Keyframe> {
    public static final String TYPE_ID = "dummy_model_part_pos";

    @Override
    public String getTypeID() {
        return TYPE_ID;
    }

    @Override
    public void update(long ms) {
        KeyframePair<Keyframe> keyframes = getKeyframesAround(ms);
        if (keyframes == null) return;

        Keyframe before = keyframes.before();
        Keyframe after = keyframes.after();

        float t = getLerpCoeff(keyframes, ms);
        Vec3 lerpedPos = before.position.lerp(after.position, t);

        for (UUID controlledDummyUUID : controlledDummies) {
            DummyEntity dummyEntity = ScenePlaybackController.dummyEntities.get(controlledDummyUUID);
            dummyEntity.updateModelPartPos(dummyModelPart, lerpedPos);
        }
    }

    @Override
    public @NonNull Keyframe createKeyframe(long ms) {
        Keyframe kf = new Keyframe(ms);
        addKeyframe(ms, kf);
        return kf;
    }

    public static class Keyframe extends AbstractKeyframe {
        public Vec3 position = new Vec3(0, 0, 0);

        private final transient Vec3Input posInput = new Vec3Input("Position", 0.01f);

        public Keyframe() {
            super(0);
        }

        public Keyframe(long ms) {
            super(ms);
        }

        @Override
        public void updateInputs() {
            posInput.setValue(position);
        }

        @Override
        protected void drawImGuiWindowContents() {
            ImGui.separatorText("Edit model part position");

            if (posInput.draw(pos -> position = pos))
                TimelineWindow.playhead.setMs(ms);

            track.update(TimelineWindow.playhead.getMs());
        }
    }
}
