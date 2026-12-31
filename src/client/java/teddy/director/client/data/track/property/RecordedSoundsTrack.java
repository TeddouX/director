package teddy.director.client.data.track.property;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import imgui.ImGui;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.Easing;
import teddy.director.client.data.PlayerPathData;
import teddy.director.client.data.sound.SoundData;
import teddy.director.client.data.sound.SoundRecordingData;
import teddy.director.client.data.track.AbstractTarget;
import teddy.director.client.playback.sound.ReplayedSound;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

public class RecordedSoundsTrack extends AbstractPropertyTrack<SoundData> {
    private Map<String, Short> soundEventIdx = null;
    private Map<String, Short> soundPathIdx = null;
    private String[] soundEvents = null;
    private String[] soundPaths = null;

    private AbstractSoundInstance soundPlaying = null;

    public RecordedSoundsTrack(TrackType type, AbstractTarget parentTarget, UpdateFunc<SoundData> updateFunc) {
        super(type, parentTarget, updateFunc, null, () -> null);
    }

    @Override
    public JsonObject save(Gson gson) throws IOException {
        JsonObject obj = super.save(gson);

        soundEventIdx = null;
        soundPathIdx = null;

        return obj;
    }

    @Override
    public void load(JsonObject obj, Gson gson) throws IOException {
        super.load(obj, gson);

        soundEvents = null;
        soundPaths = null;
    }

    @Override
    protected void saveAdditional(DataOutputStream out) throws IOException {
        soundEventIdx = new LinkedHashMap<>();
        soundPathIdx = new LinkedHashMap<>();

        for (Keyframe kf : getAllKeyframes()) {
            soundEventIdx.putIfAbsent(kf.value.soundEvent, (short) soundEventIdx.size());
            soundPathIdx.putIfAbsent(kf.value.soundPath, (short) soundPathIdx.size());
        }

        SoundRecordingData.writeLookupTable(soundEventIdx, out);
        SoundRecordingData.writeLookupTable(soundPathIdx, out);
    }

    @Override
    protected void loadAdditional(DataInputStream in) throws IOException {
        soundEvents = SoundRecordingData.readLookupTable(in);
        soundPaths = SoundRecordingData.readLookupTable(in);
    }

    @Override
    protected void saveValue(SoundData value, DataOutputStream out) throws IOException {
        value.save(out, soundEventIdx, soundPathIdx);
    }

    @Override
    protected SoundData loadValue(DataInputStream in, int inVersion) throws IOException {
        return SoundData.load(in, soundEvents, soundPaths);
    }

    @Override
    public boolean canCreateKeyframes() {
        return false;
    }

    @Override
    protected boolean drawKeyframeValueEdit(AbstractPropertyTrack<SoundData>.Keyframe kf) {
        ImGui.text("Sound event: " + kf.value.soundEvent);
        ImGui.text("Sound path: " + kf.value.soundPath);

        ImGui.separator();

        ImGui.text("Preview the sound:");

        SoundManager soundManager = DirectorClient.getSoundPlaybackController().getSoundManager();
        if (ImGui.button("Play")) {
            if (soundPlaying != null)
                soundManager.stop(soundPlaying);
            soundManager.play(new ReplayedSound(kf.value));
        }

        ImGui.sameLine();

        if (ImGui.button("Stop")) {
            soundManager.stop(soundPlaying);
            soundPlaying = null;
        }

        return false;
    }

    @Override
    public boolean canMoveKeyframes() {
        return false;
    }

    public void loadFromPlayerPath(PlayerPathData playerPath) {
        SoundRecordingData soundRecording = playerPath.soundRecordingData;
        if (soundRecording == null) return;

        for (SoundData sound : soundRecording.allSoundData) {
            long firstFrameMs = sound.getFirstFrameTick() * 1000L/20;
            addKeyframe(new Keyframe(firstFrameMs, Easing.DEFAULT, sound));
        }

        setUsed(true);
    }
}
