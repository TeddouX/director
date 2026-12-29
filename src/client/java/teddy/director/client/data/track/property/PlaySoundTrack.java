package teddy.director.client.data.track.property;

import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import teddy.director.client.data.track.AbstractTarget;
import teddy.director.client.playback.sound.SoundLookup;
import teddy.director.client.utils.imgui.FilteredCombo;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.List;

public class PlaySoundTrack extends AbstractPropertyTrack<PlaySoundTrack.Value> {
    private final FilteredCombo soundEventCombo = new FilteredCombo("Sound Event", "Select a sound event...");
    private final FilteredCombo soundPathCombo = new FilteredCombo("Sound Path", "Random");

    public PlaySoundTrack(
            TrackType type,
            AbstractTarget parentTarget,
            UpdateFunc<Value> updateFunc
    ) {
        super(type, parentTarget, updateFunc, (_, _) -> false, Value::new);
    }

    @Override
    protected void saveValue(Value v, DataOutputStream out) throws IOException {
        out.writeUTF(v.soundEvent.toShortString());
        out.writeUTF(v.soundLocation.toShortString());
    }

    @Override
    protected Value loadValue(DataInputStream in, int inVersion) throws IOException {
        String soundEvent = in.readUTF();
        String soundLocation = in.readUTF();
        return new Value(soundEvent, soundLocation);
    }

    @Override
    protected boolean drawKeyframeValueEdit(Keyframe kf) {
        boolean dirty = false;

        List<Identifier> soundEvents = SoundLookup.getAllSounds();
        int soundEventIdx = soundEventCombo.draw(soundEvents.size(), i -> soundEvents.get(i).toString());
        if (soundEventIdx >= 0) {
            kf.value.soundEvent = soundEvents.get(soundEventIdx);
            dirty = true;
        }

        if (kf.value.soundEvent != null) {
            List<Sound> sounds = SoundLookup.getAllSounds(kf.value.soundEvent);
            if (sounds != null) {
                int soundPathIdx = soundPathCombo.draw(sounds.size() + 1, i -> {
                    if (i == 0) return "Random";
                    else return sounds.get(i - 1).getLocation().toString();
                });

                if (soundPathIdx == 0) {
                    kf.value.soundLocation = null;
                    dirty = true;
                }
                else if (soundEventIdx > 0) {
                    Sound sound = sounds.get(soundPathIdx);
                    kf.value.soundLocation = sound.getLocation();
                    kf.value.cachedSound = sound;

                    dirty = true;
                }
            }
        }

        return dirty;
    }

    public static final class Value {
        public Identifier soundEvent = null;
        public Identifier soundLocation = null;

        public Vec3 pos = Vec3.ZERO;
        public float pitch = 1f;
        public float volume = 1f;

        // Only if soundPath isn't empty
        public @Nullable Sound cachedSound = null;

        public Value() {}

        public Value(String soundEvent, String soundPath) {
            this.soundEvent = Identifier.parse(soundEvent);
            this.soundLocation = Identifier.parse(soundPath);
        }
    }
}
