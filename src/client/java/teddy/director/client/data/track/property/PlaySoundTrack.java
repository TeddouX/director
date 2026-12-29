package teddy.director.client.data.track.property;

import teddy.director.client.data.track.AbstractTarget;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public class PlaySoundTrack extends AbstractPropertyTrack<PlaySoundTrack.Value> {
    public PlaySoundTrack(
            TrackType type,
            AbstractTarget parentTarget,
            UpdateFunc<Value> updateFunc
    ) {
        super(type, parentTarget, updateFunc, (_, _) -> false, Value::new);
    }

    @Override
    protected void saveValue(Value v, DataOutputStream out) throws IOException {
        out.writeByte((v.useSoundEvent ? 1 : 0) | (v.useSoundPath ? 2 : 0));
        if (v.useSoundEvent)
            out.writeUTF(v.soundEvent);
        else if (v.useSoundPath)
            out.writeUTF(v.soundPath);
    }

    @Override
    protected Value loadValue(DataInputStream in, int inVersion) throws IOException {
        byte flag = in.readByte();
        boolean useSoundEvent = (flag & 1) != 0;
        boolean useSoundPath = (flag & 2) != 0;
        String soundEvent = "";
        String soundPath = "";

        if (useSoundEvent)
            soundEvent = in.readUTF();
        else if (useSoundPath)
            soundPath = in.readUTF();

        return new Value(useSoundEvent, useSoundPath, soundEvent, soundPath);
    }

    @Override
    protected boolean drawKeyframeEditData(Keyframe kf) {
        return false;
    }

    public static final class Value {
        public boolean useSoundEvent = true;
        public boolean useSoundPath = false;
        public String soundEvent = "";
        public String soundPath = "";

        public Value() {}

        public Value(boolean useSoundEvent, boolean useSoundPath, String soundEvent, String soundPath) {
            this.useSoundEvent = useSoundEvent;
            this.useSoundPath = useSoundPath;
            this.soundEvent = soundEvent;
            this.soundPath = soundPath;
        }
    }
}
