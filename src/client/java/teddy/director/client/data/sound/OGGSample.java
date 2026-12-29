package teddy.director.client.data.sound;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.Sound;
import org.lwjgl.openal.AL10;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.libc.LibCStdlib;
import teddy.director.client.memory.TrackedAllocations;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;

public class OGGSample {
    private int alBuffer;
    private final float lengthSec;

    private OGGSample(int alBuffer, float lengthSec) {
        this.alBuffer = alBuffer;
        this.lengthSec = lengthSec;
    }

    public static OGGSample fromSound(Minecraft mc, Sound sound) throws IOException {
        try (InputStream in = mc.getResourceManager().open(sound.getPath())) {
            return decode(in.readAllBytes());
        }
    }

    public float getLengthSec() {
        return lengthSec;
    }

    public long getLengthMs() {
        return (long) getLengthSec() * 1000;
    }

    public int getAlBuffer() {
        return alBuffer;
    }

    public void deleteBuffer() {
        if (alBuffer == 0) return;
        TrackedAllocations.deleteAlBuffer(alBuffer);
        alBuffer = 0;
    }

    static OGGSample decode(byte[] ogg) throws IOException {
        ByteBuffer data = MemoryUtil.memAlloc(ogg.length).put(ogg).flip();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer pChannels = stack.mallocInt(1);
            IntBuffer pSampleRate = stack.mallocInt(1);
            ShortBuffer pPcm = STBVorbis.stb_vorbis_decode_memory(data, pChannels, pSampleRate);

            if (pPcm == null)
                throw new IOException("Bad ogg");

            try {
                int channels = pChannels.get(0);
                int hz = pSampleRate.get(0);
                int frames = pPcm.remaining() / channels;

                int buffer = AL10.alGenBuffers();
                AL10.alBufferData(buffer, channels == 1 ? AL10.AL_FORMAT_MONO16 : AL10.AL_FORMAT_STEREO16, pPcm, hz);
                TrackedAllocations.addAlBuffer(buffer);

                return new OGGSample(buffer, (float) frames / hz);
            } finally {
                LibCStdlib.free(pPcm);
            }
        } finally {
            MemoryUtil.memFree(data);
        }
    }
}
