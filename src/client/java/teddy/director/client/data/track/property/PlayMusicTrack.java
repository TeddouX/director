package teddy.director.client.data.track.property;

import imgui.ImGui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import teddy.director.Director;
import teddy.director.client.data.sound.OGGSample;
import teddy.director.client.data.track.AbstractTarget;
import teddy.director.client.playback.sound.SoundLookup;
import teddy.director.client.utils.imgui.FilteredCombo;
import teddy.director.client.utils.imgui.ImGuiColors;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.List;

public class PlayMusicTrack extends AbstractPropertyTrack<PlayMusicTrack.Value> {
    private final FilteredCombo soundEventCombo = new FilteredCombo("Sound Event", "Select a sound event...");
    private final FilteredCombo soundPathCombo = new FilteredCombo("Sound Path", "Random");

    private final Runnable sourceDirtied;

    public PlayMusicTrack(TrackType type, AbstractTarget parentTarget, UpdateFunc<Value> updateFunc, Runnable onSourceDirtied) {
        super(type, parentTarget, updateFunc, null, Value::new);

        this.sourceDirtied = onSourceDirtied;
    }

    @Override
    protected void saveValue(Value v, DataOutputStream out) throws IOException {
        boolean hasSoundEvent = v.soundEvent != null;
        out.writeBoolean(hasSoundEvent);
        if (hasSoundEvent)
            out.writeUTF(v.soundEvent.toShortString());

        boolean hasLocation = v.soundLocation != null;
        out.writeBoolean(hasLocation);
        if (hasLocation)
            out.writeUTF(v.soundLocation.toShortString());

        out.writeLong(v.endAtMs);
        out.writeFloat(v.gain);
        out.writeFloat(v.pitch);
    }

    @Override
    protected Value loadValue(DataInputStream in, int inVersion) throws IOException {
        String soundEvent = null;
        boolean hasSoundEvent = in.readBoolean();
        if (hasSoundEvent)
            soundEvent = in.readUTF();

        String soundLocation = null;
        boolean hasLocation = in.readBoolean();
        if (hasLocation)
            soundLocation = in.readUTF();

        Value v = new Value(soundEvent, soundLocation);
        v.endAtMs = in.readLong();
        v.gain = in.readFloat();
        v.pitch = in.readFloat();

        try {
            v.tryComputeCache();
        } catch (IOException e) {
            Director.LOGGER.info("Failed to build sample cache for sound event {} (location: {})", soundEvent, soundLocation, e);
        }

        return v;
    }

    @Override
    public void openKeyframeWindow(AbstractPropertyTrack<?>.Keyframe kfRaw) {
        super.openKeyframeWindow(kfRaw);

        @SuppressWarnings("unchecked")
        Keyframe kf = (Keyframe) kfRaw;

        if (kf.value.soundEvent == null) return;

        for (int i = 0; i < SoundLookup.getAllSounds().size(); i++)
            if (SoundLookup.getAllSounds().get(i).equals(kf.value.soundEvent))
                soundEventCombo.setSelectedItemIdx(i);

        if (kf.value.soundLocation == null) return;

        List<Sound> sounds = SoundLookup.getAllSounds(kf.value.soundEvent);
        if (sounds == null) return;

        for (int i = 0; i < sounds.size(); i++)
            if (sounds.get(i).getLocation().equals(kf.value.soundLocation))
                soundPathCombo.setSelectedItemIdx(i);
    }

    @Override
    protected boolean drawKeyframeValueEdit(Keyframe kf) {
        boolean dirty = false;
        boolean sourceDirty = false;

        List<Identifier> soundEvents = SoundLookup.getAllSounds();
        int soundEventIdx = soundEventCombo.draw(soundEvents.size(), i -> soundEvents.get(i).toString());
        if (soundEventIdx >= 0) {
            Identifier selected = soundEvents.get(soundEventIdx);
            if (selected != kf.value.soundEvent) {
                kf.value.soundEvent = selected;
                kf.value.soundLocation = null;
                kf.value.cachedSample = null;

                dirty = true;
            }
        }

        if (kf.value.soundEvent != null) {
            List<Sound> sounds = SoundLookup.getAllSounds(kf.value.soundEvent);
            if (sounds != null) {
                int soundPathIdx = soundPathCombo.draw(sounds.size(), i -> sounds.get(i).getLocation().toString());

                if (soundPathIdx >= 0) {
                    Sound sound = sounds.get(soundPathIdx);
                    kf.value.soundLocation = sound.getLocation();
                    kf.value.resetAll();

                    try {
                        kf.value.tryComputeCache();
                    }
                    catch (IOException e) {
                        Director.LOGGER.info("Failed to compute keyframe value cache", e);
                    }

                    dirty = true;
                    sourceDirty = true;
                }
            }
        }

        if (kf.value.soundEvent == null)
            ImGui.textColored(ImGuiColors.withAlpha(ImGuiColors.ERROR_TEXT), "You need to select a sound event for the keyframe to work");
        else if (kf.value.soundLocation == null)
            ImGui.textColored(ImGuiColors.withAlpha(ImGuiColors.ERROR_TEXT), "You need to select a sound location for the keyframe to work");

        if (kf.value.soundEvent == null || kf.value.soundLocation == null || kf.value.cachedSample == null)
            return dirty;

        ImGui.separator();

        long[] pEndAtMs = new long[]{ kf.value.endAtMs };
        if (ImGui.dragScalar("End At (song ms)", pEndAtMs, 1f, -1L, kf.value.cachedSample.getLengthMs())) {
            kf.value.endAtMs = pEndAtMs[0];
            dirty = true;
        }

        ImGui.pushTextWrapPos();
        ImGui.textDisabled("Set to -1 if you want to play the whole song");
        ImGui.popTextWrapPos();

        ImGui.separator();

        float[] pGain = new float[]{ kf.value.gain };
        if (ImGui.dragFloat("Gain", pGain, 0.001f, 0f, 1f)) {
            kf.value.gain = pGain[0];
            dirty = true;
            sourceDirty = true;
        }

        ImGui.pushTextWrapPos();
        ImGui.textDisabled("0 is muted; 0.5 is half the volume; 1 is full volume (1 is often very loud)");
        ImGui.popTextWrapPos();

        float[] pPitch = new float[]{ kf.value.pitch };
        if (ImGui.dragFloat("Pitch", pPitch, 0.001f, 0.01f, Float.MAX_VALUE)) {
            kf.value.pitch = pPitch[0];
            dirty = true;
            sourceDirty = true;
        }

        ImGui.pushTextWrapPos();
        ImGui.textDisabled("This also changes the speed of the music");
        ImGui.popTextWrapPos();

        if (sourceDirty)
            sourceDirtied.run();

        return dirty;
    }

    @Override
    public boolean keyframesHaveDuration() {
        return true;
    }

    @Override
    public long getKeyframeDurationMs(AbstractPropertyTrack<?>.Keyframe kf) {
        Value v = (Value) kf.value;
        OGGSample sample = v.cachedSample;

        if (sample == null) return 0;

        long end = v.endAtMs == -1 ? sample.getLengthMs() : v.endAtMs;
        return (long) (end / v.pitch);
    }

    public static class Value {
        public Identifier soundEvent = null;
        public Identifier soundLocation = null;

        public long endAtMs = -1;
        public float gain = 1f;
        public float pitch = 1f;

        public OGGSample cachedSample = null;

        public Value() {}

        public Value(@Nullable String soundEvent, @Nullable String soundLocation) {
            if (soundEvent != null) this.soundEvent = Identifier.parse(soundEvent);
            if (soundLocation != null) this.soundLocation = Identifier.parse(soundLocation);
        }

        public void tryComputeCache() throws IOException {
            if (soundEvent == null || soundLocation == null) return;

            Sound sound = SoundLookup.getSound(soundEvent, soundLocation);
            if (sound == null) return;

            cachedSample = OGGSample.fromSound(Minecraft.getInstance(), sound);
        }

        public void resetAll() {
            endAtMs = -1;
            gain = 1f;
            pitch = 1f;

            if (cachedSample != null) {
                cachedSample.deleteBuffer();
                cachedSample = null;
            }
        }
    }
}
