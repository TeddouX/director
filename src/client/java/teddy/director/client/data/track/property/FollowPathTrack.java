package teddy.director.client.data.track.property;

import org.jspecify.annotations.Nullable;
import teddy.director.client.data.PlayerPathData;
import teddy.director.client.data.track.AbstractTarget;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.UUID;

public class FollowPathTrack extends AbstractPropertyTrack<FollowPathTrack.Value> {
    public FollowPathTrack(
            TrackType type,
            AbstractTarget parentContainer,
            UpdateFunc<Value> updateFunction,
            AdditionalDrawFunc<Value> additionalDraw
    ) {
        super(type, parentContainer, updateFunction, additionalDraw, null);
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
    }

    @Override
    protected Keyframe loadKeyframe(long kfMs, DataInputStream in) throws IOException {
        boolean hasPath = in.readBoolean();
        UUID uuid = null;
        if (hasPath) {
            long least = in.readLong();
            long most = in.readLong();
            uuid = new UUID(most, least);
        }

        boolean enableBlockChangePlayback = in.readBoolean();
        boolean doBlockBreakEffects = in.readBoolean();
        return new Keyframe(kfMs, new Value(this, uuid, enableBlockChangePlayback, doBlockBreakEffects));
    }

    @Override
    protected void drawKeyframeEditData(Keyframe kf) {
        // Drawn by the parent target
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

        public Value(FollowPathTrack parent) {
            this.parent = parent;
        }

        public Value(FollowPathTrack parent, @Nullable UUID pathUUID, boolean enableBlockChangePlayback, boolean doBlockBreakEffects) {
            this.parent = parent;
            this.pathUUID = pathUUID;
            this.playbackBlockChanges = enableBlockChangePlayback;
            this.doBlockBreakEffects = doBlockBreakEffects;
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
