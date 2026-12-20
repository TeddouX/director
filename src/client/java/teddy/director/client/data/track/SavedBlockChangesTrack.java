package teddy.director.client.data.track;

import imgui.ImGui;
import org.jspecify.annotations.Nullable;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.SavedBlockChangesData;
import teddy.director.client.rendering.controller.BlockStatePlaybackController;
import teddy.director.client.utils.imgui.FilteredCombo;

import java.util.List;
import java.util.UUID;

public class SavedBlockChangesTrack extends AbstractTrack<SavedBlockChangesTrack.Keyframe> {
    public static final String TYPE_ID = "saved_block_changes";

    @Override
    public String getTypeID() {
        return TYPE_ID;
    }

    @Override
    public void update(long ms) {
        Keyframe kf = getKeyframeBefore(ms);
        if (kf == null) return;

        SavedBlockChangesData data = kf.getData();
        if (data == null) return;

        int tick = (int)(ms / MS_PER_TICK);
        BlockStatePlaybackController.tickTo(tick, data);
    }

    @Override
    public Keyframe createKeyframe(long ms) {
        Keyframe kf = new Keyframe(ms);
        addKeyframe(ms, kf);
        return kf;
    }

    public static class Keyframe extends AbstractKeyframe {
        private static final FilteredCombo changesCombo = new FilteredCombo("Block Change", "Select saved block changes...");

        public UUID dataUUID = null;

        public Keyframe() { super(); }

        public Keyframe(long ms) {
            super(ms);
        }

        @Override
        protected void drawImGuiWindowContents() {
            List<SavedBlockChangesData> changes = DirectorClient.currentScene.getOrderedBakedBlockStateChanges();
            ImGui.separatorText("Select Block Changes");

            int selectedIdx = changesCombo.draw(changes.size(), i -> changes.get(i).name);
            if (selectedIdx >= 0)
                dataUUID = changes.get(selectedIdx).uuid;

            if (dataUUID != null) {
                SavedBlockChangesData blockChanges = getData();
                if (blockChanges == null) return;

                ImGui.separatorText("Block Changes Info");

                // TODO
            }
        }

        @Override
        public long getDurationMs() {
            SavedBlockChangesData path = getData();
            if (path == null) return 0;
            return path.lengthTicks() * MS_PER_TICK;
        }

        @Override
        public boolean snapToTicks() {
            return true;
        }

        private @Nullable SavedBlockChangesData getData() {
            SavedBlockChangesData data = DirectorClient.currentScene.bakedBlockStateChanges.get(dataUUID);
            // The path was deleted
            if (data == null) {
                dataUUID = null;
                return null;
            }

            return data;
        }
    }
}
