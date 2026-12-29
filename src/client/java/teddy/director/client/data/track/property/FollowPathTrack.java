package teddy.director.client.data.track.property;

import imgui.ImGui;
import org.jspecify.annotations.Nullable;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.PlayerPathData;
import teddy.director.client.data.track.AbstractTarget;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

public class FollowPathTrack extends AbstractPropertyTrack<FollowPathTrack.Value> {
    public FollowPathTrack(
            TrackType type,
            AbstractTarget parentContainer,
            UpdateFunc<Value> updateFunction
    ) {
        super(type, parentContainer, updateFunction, null, null);

        defaultValSupplier(() -> new Value(this));
    }

    @Override
    protected void saveKeyframe(Keyframe kf, DataOutputStream out) throws IOException {
        Value v = kf.value;
        boolean hasPath = v.pathUUID != null;

        out.writeBoolean(hasPath);
        if (hasPath) {
            out.writeLong(v.pathUUID.getLeastSignificantBits());
            out.writeLong(v.pathUUID.getMostSignificantBits());
        }

        out.writeBoolean(v.playbackBlockChanges);
        out.writeBoolean(v.doBlockBreakEffects);
        out.writeBoolean(v.playbackSounds);
    }

    @Override
    protected Value loadValue(DataInputStream in, int inVersion) throws IOException {
        boolean hasPath = in.readBoolean();
        UUID uuid = null;
        if (hasPath) {
            long least = in.readLong();
            long most = in.readLong();
            uuid = new UUID(most, least);
        }

        boolean enableBlockChangePlayback = in.readBoolean();
        boolean doBlockBreakEffects = in.readBoolean();
        boolean playbackSounds = in.readBoolean();
        return new Value(this, uuid, enableBlockChangePlayback, doBlockBreakEffects, playbackSounds);
    }

    @Override
    protected boolean drawKeyframeEditData(Keyframe kf) {
        List<PlayerPathData> paths = DirectorClient.currentScene.getOrderedPaths();
        ImGui.bulletText("Select Track");

        PlayerPathData oldPath = kf.value.getPath();
        boolean dirty = false;

        if (ImGui.beginCombo("Path", oldPath == null ? "Select a path..." : oldPath.name)) {
            for (PlayerPathData path : paths) {
                if (ImGui.selectable(path.name, path.uuid == kf.value.pathUUID)) {
                    if (oldPath != null) {
                        if (path.blockChangesData != null)
                            DirectorClient.getBsPlaybackController().undoAllChanges(path.blockChangesData);
                    }

                    kf.value.pathUUID = path.uuid;
                    dirty = true;
                }
            }
            ImGui.endCombo();
        }

        if (kf.value.pathUUID != null) {
            PlayerPathData path = kf.value.getPath();
            if (path == null) return dirty;

            ImGui.bulletText("Track Playback");
            if (path.blockChangesData != null) {
                if (ImGui.checkbox("Enable block changes playback", kf.value.playbackBlockChanges)) {
                    kf.value.playbackBlockChanges = !kf.value.playbackBlockChanges;
                    dirty = true;
                }

                if (ImGui.checkbox("Do block break effects", kf.value.doBlockBreakEffects)) {
                    kf.value.doBlockBreakEffects = !kf.value.doBlockBreakEffects;
                    dirty = true;
                }
            }

            if (path.soundRecordingData != null) {
                if (ImGui.checkbox("Enable sound playback", kf.value.playbackSounds)) {
                    kf.value.playbackSounds = !kf.value.playbackSounds;
                    dirty = true;
                }
            }
        }

        return dirty;
    }

    @Override
    public boolean keyframesHaveDuration() {
        return true;
    }

    @Override
    public long getKeyframeDurationMs(AbstractPropertyTrack<?>.Keyframe kf) {
        PlayerPathData pathData = ((Value)kf.value).getPath();
        if (pathData == null) return 0;
        return pathData.lengthTicks() * 1000L/20;
    }

    public static class Value {
        private final FollowPathTrack parent;
        public @Nullable UUID pathUUID = null;
        public boolean playbackBlockChanges = false;
        public boolean doBlockBreakEffects = false;
        public boolean playbackSounds = false;

        public Value(FollowPathTrack parent) {
            this.parent = parent;
        }

        public Value(
                FollowPathTrack parent,
                @Nullable UUID pathUUID,
                boolean enableBlockChangePlayback, boolean doBlockBreakEffects, boolean playbackSounds
        ) {
            this.parent = parent;
            this.pathUUID = pathUUID;
            this.playbackBlockChanges = enableBlockChangePlayback;
            this.doBlockBreakEffects = doBlockBreakEffects;
            this.playbackSounds = playbackSounds;
        }

        public @Nullable PlayerPathData getPath() {
            PlayerPathData path = parent.parentScene().bakedPlayerPaths.get(pathUUID);
            // The path was deleted
            if (path == null) {
                pathUUID = null;
                return null;
            }

            return path;
        }
    }
}
