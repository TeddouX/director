package teddy.director.client.recording;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import org.jspecify.annotations.Nullable;
import teddy.director.Director;
import teddy.director.client.data.SceneData;
import teddy.director.client.rendering.RenderCamera;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Path;

public class SceneRecorder {
    private final Settings settings;
    private GpuBuffer[] videoReadbacks;
    private volatile @Nullable FFMpegVideoEncoder videoEncoder;
    private volatile @Nullable FFMpegAudioEncoder audioEncoder;

    private boolean hasError = false;

    public SceneRecorder(Settings settings) {
        this.settings = settings;

        videoReadbacks = new GpuBuffer[settings.numBuffers];
        for (int i = 0; i < videoReadbacks.length; i++) {
            videoReadbacks[i] = RenderSystem.getDevice().createBuffer(
                    () -> "Recorder Readback #%d",
                    GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_MAP_READ,
                    settings.width * settings.height * 4L
            );
        }
    }

    public boolean hasError() {
        return hasError;
    }

    public void stop() {
        FFMpegAudioEncoder audioEnc = audioEncoder;
        audioEncoder = null;
        if (audioEnc != null) audioEnc.close();

        FFMpegVideoEncoder vidEnc = videoEncoder;
        videoEncoder = null;
        if (vidEnc != null){
            vidEnc.finish();

            if (settings.mergeAudio && audioEnc != null) {
                try {
                    audioEnc.mergeIntoVideo(vidEnc.getOutput(), settings.debugVideo);
                } catch (IOException e) {
                    Director.LOGGER.info("Failed to merge video and audio file", e);
                }
            }
        }

        RenderClock.stop();
    }

    public void start(SceneData scene) throws IOException {
        videoEncoder = new FFMpegVideoEncoder(
                getVideoOutputFile(scene),
                settings.width, settings.height,
                settings.fps,
                settings.numBuffers,
                settings.debugVideo
        );

        if (settings.recordAudio) {
            audioEncoder = new FFMpegAudioEncoder(
                    getAudioOutputFile(scene),
                    settings.fps,
                    settings.audioGain,
                    settings.debugAudio
            );
        }

        RenderClock.fps = settings.fps;
        RenderClock.start();
    }

    public void close() {
        if (videoReadbacks == null)
            return;

        for (GpuBuffer buf : videoReadbacks)
            buf.close();

        videoReadbacks = null;
    }

    public void captureFrame(RenderCamera cam) {
        FFMpegAudioEncoder audioEncoder = this.audioEncoder;
        if (audioEncoder != null) {
            try {
                audioEncoder.update();
            } catch (IOException e) {
                Director.LOGGER.error("Audio encoder failed: ", e);

                hasError = true;
                stop();

                return;
            }
        }

        FFMpegVideoEncoder encoder = this.videoEncoder;
        GpuBuffer[] readbacks = this.videoReadbacks;
        if (encoder == null || readbacks == null) return;

        RenderTarget target = cam.getRenderTarget();
        GpuTexture color = target.getColorTexture();

        if (color.getWidth(0) != settings.width || color.getHeight(0) != settings.height) {
            stop();
            return;
        }

        try {
            FFMpegVideoEncoder.Slot writeBuffer = encoder.getSlot();
            GpuBuffer readback = readbacks[writeBuffer.index()];
            final int frameBytes = settings.width * settings.height * 4;

            CommandEncoder cmd = RenderSystem.getDevice().createCommandEncoder();
            cmd.copyTextureToBuffer(color, readback, 0, () -> {
                if (readback.isClosed()) {
                    encoder.releaseSlot(writeBuffer);
                    return;
                }

                try (GpuBufferSlice.MappedView view = readback.map(true, false)) {
                    ByteBuffer src = view.data().duplicate();
                    if (src.remaining() > frameBytes) src.limit(src.position() + frameBytes);

                    writeBuffer.buffer().clear();
                    writeBuffer.buffer().put(src);
                    writeBuffer.buffer().flip();
                }

                try {
                    encoder.putFrame(writeBuffer);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }, 0);

            RenderClock.advance();
        } catch (Exception e) {
            if (!(e instanceof InterruptedException))
                Director.LOGGER.error("Video encoder failed: ", e);

            hasError = true;
            stop();
        }
    }

    private Path getVideoOutputFile(SceneData scene) {
        return settings.outputFolderPath().resolve(scene.name + ".mp4");
    }

    private Path getAudioOutputFile(SceneData scene) {
        return settings.outputFolderPath().resolve(scene.name + ".wav");
    }

    public Settings getSettings() {
        return settings;
    }

    public static class Settings {
        public int width = 1920, height = 1080;
        public int fps = 60;
        public int numBuffers = 3;
        public boolean debugVideo = false;

        public boolean recordAudio = true;
        public float audioGain = 1f;
        public boolean mergeAudio = false;
        public boolean debugAudio = false;

        public String outputFolder;

        public Settings() {}

        public Settings(String outputFolder) {
            this.outputFolder = outputFolder;
        }

        public Path outputFolderPath() {
            return Path.of(outputFolder);
        }
    }
}
