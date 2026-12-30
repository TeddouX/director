package teddy.director.client.recording;

import org.jspecify.annotations.Nullable;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.EXTThreadLocalContext;
import org.lwjgl.openal.SOFTLoopback;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import teddy.director.Director;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.channels.WritableByteChannel;

public class AlLoopback {
    private static final int AUDIO_HZ = 48000;
    private static final int FRAME_SAMPLES_SIZE = 1024;
    private static final int FRAME_SIZE = FRAME_SAMPLES_SIZE * 2 * Short.BYTES; // 2 channels

    private static long alLoopbackDevice = 0;
    private static long alRealDeviceContext = 0;

    private static int[] origRealDeviceAttributes = null;
    private static Thread thread;

    private static volatile boolean running = false;
    private static WritableByteChannel outputPipe = null;
    private static volatile IOException pipeError = null;

    public static void setOutputPipe(WritableByteChannel pipe) {
        outputPipe = pipe;
    }

    public static void removeOutputPipe() {
        outputPipe = null;
    }

    public static @Nullable IOException getPipeError() {
        return pipeError;
    }

    public static long init(long deviceHandle, MemoryStack stack, IntBuffer origAttributes) {
        if (!ALC10.alcIsExtensionPresent(0L, "ALC_SOFT_loopback")
                && !ALC10.alcIsExtensionPresent(0L, "ALC_EXT_thread_local_context")
        ) {
            Director.LOGGER.error("Missing ALC_SOFT_loopback and ALC_EXT_thread_local_context to record audio");
            return ALC10.alcCreateContext(deviceHandle, origAttributes);
        }

        alLoopbackDevice = SOFTLoopback.alcLoopbackOpenDeviceSOFT((ByteBuffer) null);

        origRealDeviceAttributes = new int[origAttributes.remaining()];
        origAttributes.get(origRealDeviceAttributes);

        // Copy original attributes + leave room for the attributes we put ourselves
        IntBuffer attrs = stack.callocInt(origAttributes.remaining() + 7);
        for (int i = origAttributes.position(); i + 1 < origAttributes.limit(); i += 2) {
            if (origAttributes.get(i) == 0)
                break;

            attrs.put(origAttributes.get(i))
                    .put(origAttributes.get(i + 1));
        }

        // Attributes required by the spec when creating a loopback device
        attrs.put(ALC10.ALC_FREQUENCY).put(AUDIO_HZ)
                .put(SOFTLoopback.ALC_FORMAT_CHANNELS_SOFT).put(SOFTLoopback.ALC_STEREO_SOFT)
                .put(SOFTLoopback.ALC_FORMAT_TYPE_SOFT).put(SOFTLoopback.ALC_SHORT_SOFT)
                .put(0)
                .flip();

        return ALC10.alcCreateContext(alLoopbackDevice, attrs);
    }

    public static void initRealDevice(long realDevice) {
        alRealDeviceContext = ALC10.alcCreateContext(realDevice, origRealDeviceAttributes);
        // ALC10.alcMakeContextCurrent(alRealDeviceContext);

        origRealDeviceAttributes = null;
    }

    public static void startPolling() {
        running = true;

        thread = new Thread(AlLoopback::poll);
        thread.setDaemon(true);
        thread.start();
    }

    public static void stopPolling() {
        running = false;

        if (thread == null) return;

        try {
            thread.join();
        }
        catch (InterruptedException _) {}

        thread = null;
    }

    public static void closeRealDeviceContext() {
        if (alRealDeviceContext == 0) return;
        ALC10.alcDestroyContext(alRealDeviceContext);
        alRealDeviceContext = 0;
    }

    public static void closeLoopback() {
        if (alRealDeviceContext == 0) return;
        ALC10.alcDestroyContext(alRealDeviceContext);
        alRealDeviceContext = 0;
    }

    public static boolean canRecord() {
        return alLoopbackDevice != 0;
    }

    private static void poll() {
        EXTThreadLocalContext.alcSetThreadContext(alRealDeviceContext);
        ByteBuffer pcm = MemoryUtil.memCalloc(FRAME_SIZE);
        int[] buffers = new int[4];
        AL10.alGenBuffers(buffers);

        // Init buffers
        int source = AL10.alGenSources();
        for (int b : buffers) {
            AL10.alBufferData(b, AL10.AL_FORMAT_STEREO16, pcm, AUDIO_HZ);
            AL10.alSourceQueueBuffers(source, b);
        }
        AL10.alSourcePlay(source);

        while (running) {
            // We are going too fast
            if (AL10.alGetSourcei(source, AL10.AL_BUFFERS_PROCESSED) == 0) {
                try {
                    Thread.sleep(2);
                }
                catch (InterruptedException e) {
                    break;
                }

                continue;
            }

            int buffer = AL10.alSourceUnqueueBuffers(source);
            SOFTLoopback.alcRenderSamplesSOFT(alLoopbackDevice, pcm, FRAME_SAMPLES_SIZE);

            writeToOutputPipe(pcm);
            pcm.rewind();

            AL10.alBufferData(buffer, AL10.AL_FORMAT_STEREO16, pcm, AUDIO_HZ);
            AL10.alSourceQueueBuffers(source, buffer);

            if (AL10.alGetSourcei(source, AL10.AL_SOURCE_STATE) != AL10.AL_PLAYING)
                AL10.alSourcePlay(source);
        }
    }

    private static synchronized void writeToOutputPipe(ByteBuffer pcm) {
        if (outputPipe == null) return;

        try {
            while (pcm.hasRemaining())
                outputPipe.write(pcm);
        }
        catch (IOException e) {
            pipeError = e;
            outputPipe = null;
        }
    }
}
