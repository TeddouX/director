package teddy.director.client.recording;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import teddy.director.Director;
import teddy.director.client.data.SceneData;
import teddy.director.client.rendering.RenderCamera;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Path;

public class SceneRecorder {
    private final Settings settings;
    private GpuBuffer[] readbacks;
    private volatile FFmpegEncoder encoder;

    private boolean hasError = false;

    public SceneRecorder(Settings settings) {
        this.settings = settings;

        readbacks = new GpuBuffer[settings.numBuffers];
        for (int i = 0; i < readbacks.length; i++) {
            readbacks[i] = RenderSystem.getDevice().createBuffer(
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
        FFmpegEncoder enc = encoder;
        encoder = null;
        if (enc != null)
            enc.finish();

        RenderClock.stop();
    }

    public void start(SceneData scene) throws IOException {
        this.encoder = new FFmpegEncoder(
                getOutputFile(scene),
                settings.width, settings.height,
                settings.fps,
                settings.numBuffers,
                settings.debugLog
        );

        RenderClock.fps = settings.fps;
        RenderClock.start();
    }

    public void close() {
        if (readbacks == null)
            return;

        for (GpuBuffer buf : readbacks)
            buf.close();

        readbacks = null;
    }

    public void captureFrame(RenderCamera cam) {
        FFmpegEncoder encoder = this.encoder;
        GpuBuffer[] readbacks = this.readbacks;
        if (encoder == null || readbacks == null) return;

        RenderTarget target = cam.getRenderTarget();
        GpuTexture color = target.getColorTexture();

        if (color.getWidth(0) != settings.width || color.getHeight(0) != settings.height) {
            stop();
            return;
        }

        try {
            FFmpegEncoder.Slot writeBuffer = encoder.getSlot();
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
            if (e instanceof InterruptedException)
                Director.LOGGER.error("Encoder got interrupted");
            else
                Director.LOGGER.error("Encoder failed: ", e);

            hasError = true;
            stop();
        }
    }

    public Path getOutputFile(SceneData scene) {
        return settings.outputFolderPath().resolve(scene.name + ".mp4");
    }

    public static class Settings {
        public int width = 1920, height = 1080;
        public int fps = 60;
        public int numBuffers = 3;
        public boolean debugLog = false;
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
