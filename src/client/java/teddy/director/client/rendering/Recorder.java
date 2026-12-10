package teddy.director.client.rendering;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import teddy.director.Director;
import teddy.director.client.data.SceneData;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;

public class Recorder {
    private final Settings settings;
    private GpuBuffer[] readbacks;
    private volatile FFmpegEncoder encoder;

    public Recorder(Settings settings) throws IOException {
        this.settings = settings;

        Files.createDirectories(settings.outputFolderPath());

        readbacks = new GpuBuffer[settings.numBuffers];
        for (int i = 0; i < readbacks.length; i++) {
            readbacks[i] = RenderSystem.getDevice().createBuffer(
                    () -> "Recorder Readback #%d",
                    GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_MAP_READ,
                    settings.width * settings.height * 4L
            );
        }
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
                settings.numBuffers
        );

        RenderClock.fps = settings.fps;
        RenderClock.start();
    }

    private void closeReadbacks() {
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
            if (!(e instanceof InterruptedException))
                Director.LOGGER.info(e.getMessage());

            stop();
        }
    }

    public Path getOutputFile(SceneData scene) {
        return settings.outputFolderPath().resolve(scene.name + ".mp4");
    }

    public static class Settings {
        public int width, height;
        public int fps;
        public int numBuffers;
        public String outputFolder;

        public Settings() {}

        public Settings(int width, int height, int fps, int numBuffers, String outputFolder) {
            this.width = width;
            this.height = height;
            this.fps = fps;
            this.numBuffers = numBuffers;
            this.outputFolder = outputFolder;
        }

        public Path outputFolderPath() {
            return Path.of(outputFolder);
        }
    }
}
