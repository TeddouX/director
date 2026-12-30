package teddy.director.client.data.track.property;

import imgui.ImGui;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.track.AbstractTarget;
import teddy.director.client.playback.sound.BasicSound;
import teddy.director.client.playback.sound.EventSound;
import teddy.director.client.playback.sound.SoundLookup;
import teddy.director.client.screen.Freecam;
import teddy.director.client.utils.imgui.FilteredCombo;
import teddy.director.client.utils.imgui.ImGuiColors;
import teddy.director.client.utils.imgui.ImGuiRendering;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.List;

public class PlaySoundTrack extends AbstractPropertyTrack<PlaySoundTrack.Value> {
    private final FilteredCombo soundEventCombo = new FilteredCombo("Sound Event", "Select a sound event...");
    private final FilteredCombo soundPathCombo = new FilteredCombo("Sound Path", "Random");

    private AbstractSoundInstance soundPlaying = null;

    public PlaySoundTrack(
            TrackType type,
            AbstractTarget parentTarget,
            UpdateFunc<Value> updateFunc
    ) {
        super(type, parentTarget, updateFunc, null, Value::new);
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

        out.writeFloat((float) v.pos.x);
        out.writeFloat((float) v.pos.y);
        out.writeFloat((float) v.pos.z);

        out.writeFloat(v.pitch);
        out.writeFloat(v.volume);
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

        Vec3 pos = new Vec3(in.readFloat(), in.readFloat(), in.readFloat());
        float pitch = in.readFloat();
        float volume = in.readFloat();

        Value v = new Value(soundEvent, soundLocation, pos, pitch, volume);
        v.tryCacheSound();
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

        List<Identifier> soundEvents = SoundLookup.getAllSounds();
        int soundEventIdx = soundEventCombo.draw(soundEvents.size(), i -> soundEvents.get(i).toString());
        if (soundEventIdx >= 0) {
            Identifier selected = soundEvents.get(soundEventIdx);
            if (selected != kf.value.soundEvent) {
                kf.value.soundEvent = selected;
                kf.value.soundLocation = null;
                kf.value.cachedSound = null;

                dirty = true;
            }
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
                    kf.value.cachedSound = null;

                    dirty = true;
                }
                else if (soundPathIdx > 0) {
                    Sound sound = sounds.get(soundPathIdx - 1);
                    kf.value.soundLocation = sound.getLocation();
                    kf.value.cachedSound = sound;

                    dirty = true;
                }
            }
        }

        if (kf.value.soundEvent == null)
            return dirty;

        ImGui.separator();

        Vec3 v = kf.value.pos;
        float[] pPos = new float[]{ (float)v.x(), (float)v.y(), (float)v.z() };
        if (ImGui.dragScalarN("Position", pPos, pPos.length, 0.1f)) {
            kf.value.pos = new Vec3(pPos[0], pPos[1], pPos[2]);
            dirty = true;
        }

        if (ImGui.button("Copy freecam position"))
            kf.value.pos = Freecam.pos;

        ImGui.separator();

        float[] pPitch = new float[]{ kf.value.pitch };
        if (ImGui.dragFloat("Pitch", pPitch, 0.001f, 0.5f, 2.0f)) {
            kf.value.pitch = pPitch[0];
            dirty = true;
        }

        float[] pVolume = new float[]{ kf.value.volume };
        if (ImGui.dragFloat("Volume", pVolume, 0.001f, 0f, Float.MAX_VALUE)) {
            kf.value.volume = pVolume[0];
            dirty = true;
        }

        SoundManager soundManager = DirectorClient.getSoundPlaybackController().getSoundManager();
        if (kf.value.soundEvent != null) {
            ImGui.separator();

            ImGui.text("Preview the sound:");

            if (ImGui.button("Play")) {
                if (soundPlaying != null)
                    soundManager.stop(soundPlaying);

                soundPlaying = kf.value.soundLocation == null
                        ? new EventSound(kf.value.soundEvent, kf.value.pos, kf.value.pitch, kf.value.volume)
                        : new BasicSound(kf.value.cachedSound, kf.value.pos, kf.value.pitch, kf.value.volume);

                soundManager.play(soundPlaying);
            }
            ImGui.sameLine();
            if (ImGui.button("Stop")) {
                soundManager.stop(soundPlaying);
                soundPlaying = null;
            }
        }

        if (soundPlaying != null) {
            ImGui.textDisabled("Playing sound: %s (pitch: %.3f, volume %.3f, pos:(%.3f;%.3f;%.3f))".formatted(
                    soundPlaying.getSound().getLocation(),
                    soundPlaying.getPitch(), soundPlaying.getVolume(),
                    soundPlaying.getX(), soundPlaying.getY(), soundPlaying.getZ()
            ));
        }

        if (soundPlaying != null && !soundManager.isActive(soundPlaying))
            soundPlaying = null;

        dirty |= drawTransformGizmo(kf);
        ImGuiRendering.drawCubeOutline(kf.value.pos, .125f, ImGuiColors.LIGHT_PURPLE);

        return dirty;
    }

    private boolean drawTransformGizmo(Keyframe kf) {
        if (!Freecam.isInFront(kf.value.pos)) return false;

        Matrix4f newModel = ImGuiRendering.drawTGizmo(
                Freecam.viewMat.get(new float[16]),
                Freecam.projMat.get(new float[16]),
                Freecam.getModelMat(kf.value.pos)
        );

        if (newModel == null) return false;
        kf.value.pos = ImGuiRendering.getTranslation(newModel, Freecam.pos);
        return true;
    }

    public static final class Value {
        public Identifier soundEvent = null;
        public Identifier soundLocation = null;

        public Vec3 pos = Vec3.ZERO;
        public float pitch = 1f;
        public float volume = 1f;

        // Only if soundLocation isn't empty
        public Sound cachedSound = null;

        public Value() {}

        public Value(@Nullable String soundEvent, @Nullable String soundLocation, Vec3 pos, float pitch, float volume) {
            if (soundEvent != null) this.soundEvent = Identifier.parse(soundEvent);
            if (soundLocation != null) this.soundLocation = Identifier.parse(soundLocation);

            this.pos = pos;
            this.pitch = pitch;
            this.volume = volume;
        }

        public void tryCacheSound() {
            if (soundLocation == null) return;

            cachedSound = SoundLookup.getSound(soundEvent, soundLocation);
        }
    }
}
