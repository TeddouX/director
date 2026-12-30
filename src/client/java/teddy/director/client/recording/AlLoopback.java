package teddy.director.client.recording;

import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.EXTThreadLocalContext;
import org.lwjgl.openal.SOFTLoopback;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import teddy.director.Director;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;

public class AlLoopback {
    private static final int AUDIO_HZ = 48000;
    private static final int FRAME_SAMPLES_SIZE = 1024;
    private static final int FRAME_SIZE = FRAME_SAMPLES_SIZE * 2 * Short.BYTES; // 2 channels

    private static long alLoopbackDevice = 0;
    private static long alRealDeviceContext = 0;

    private static int[] origRealDeviceAttributes = null;
    private static Thread thread;

    private static volatile boolean running = false;
    private static volatile boolean recording = false;

    private static long remainder;
    private static final ByteBuffer frameBuffer = MemoryUtil.memAlloc(FRAME_SIZE);

    public static void startedRecording() {
        recording = true;
    }

    public static void stoppedRecording() {
        recording = false;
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

        long context = ALC10.alcCreateContext(alLoopbackDevice, attrs);
        Director.LOGGER.info("Initialized audio loopback");

        return context;
    }

    public static void initRealDevice(long realDevice, String deviceName) {
        alRealDeviceContext = ALC10.alcCreateContext(realDevice, origRealDeviceAttributes);
        Director.LOGGER.info("Initialized loopback audio output device \"{}\"", deviceName);

        origRealDeviceAttributes = null;
    }

    public static void startPump() {
        running = true;

        thread = new Thread(AlLoopback::pumpAudioToRealDevice);
        thread.setDaemon(true);
        thread.start();
        Director.LOGGER.info("Started pumping audio to current device");
    }

    public static void stopPump() {
        running = false;

        if (thread == null) return;

        try {
            thread.join();
        }
        catch (InterruptedException _) {}

        Director.LOGGER.info("Stopped pumping audio to current device");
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

    public static ByteBuffer captureFrame(int videoFps) {
        remainder += AUDIO_HZ;
        int samples = (int) (remainder / videoFps);
        remainder %= videoFps;

        while (samples > 0) {
            int n = Math.min(samples, FRAME_SAMPLES_SIZE);
            frameBuffer.clear().limit(n * 4);
            SOFTLoopback.alcRenderSamplesSOFT(alLoopbackDevice, frameBuffer, n);
            samples -= n;
        }

        return frameBuffer;
    }

    public static void pumpAudioToRealDevice() {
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

            pcm.clear();
            // Don't steam samples if we are recording
            if (recording)
                MemoryUtil.memSet(pcm, 0); // Play nothing
            else
                SOFTLoopback.alcRenderSamplesSOFT(alLoopbackDevice, pcm, FRAME_SAMPLES_SIZE);
            pcm.rewind();

            int buffer = AL10.alSourceUnqueueBuffers(source);
            AL10.alBufferData(buffer, AL10.AL_FORMAT_STEREO16, pcm, AUDIO_HZ);
            AL10.alSourceQueueBuffers(source, buffer);
            if (AL10.alGetSourcei(source, AL10.AL_SOURCE_STATE) != AL10.AL_PLAYING)
                AL10.alSourcePlay(source);
        }
    }
}
