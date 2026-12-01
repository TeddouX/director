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
    private final GpuBuffer readback;
    private volatile FFmpegEncoder encoder;

    public Recorder(Settings settings) throws IOException {
        this.settings = settings;

        this.readback = RenderSystem.getDevice().createBuffer(
                () -> "Recorder Readback",
                GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_MAP_READ,
                settings.width * settings.height * 4L
        );

        Files.createDirectories(settings.outputFolder);
    }

    public void close() {
        stop();

        readback.close();
    }

    public void stop() {
        FFmpegEncoder enc = encoder;
        encoder = null;
        if (enc != null)
            enc.finish();

        Director.LOGGER.info("stopped");

        RenderClock.stop();
    }

    public void start(SceneData scene) throws IOException {
        this.encoder = new FFmpegEncoder(
                getOutputFile(scene),
                settings.width, settings.height,
                settings.fps,
                settings.numBuffers
        );

        RenderClock.start(settings.fps);
    }

    public void captureFrame(RenderCamera cam) {
        FFmpegEncoder encoder = this.encoder;
        if (encoder == null) return;

        RenderTarget target = cam.getRenderTarget();
        GpuTexture color = target.getColorTexture();

        if (color.getWidth(0) != settings.width || color.getHeight(0) != settings.height) {
            close();
            return;
        }

        try {
            Director.LOGGER.info("before");
            ByteBuffer writeBuffer = encoder.getWriteBuffer();
            Director.LOGGER.info("after");
            final int frameBytes = settings.width * settings.height * 4;

            CommandEncoder cmd = RenderSystem.getDevice().createCommandEncoder();
            cmd.copyTextureToBuffer(color, readback, 0, () -> {
                if (readback.isClosed()) {
                    encoder.releaseBuffer(writeBuffer);
                    return;
                }

                try (GpuBufferSlice.MappedView view = readback.map(true, false)) {
                    ByteBuffer src = view.data().duplicate();
                    if (src.remaining() > frameBytes) src.limit(src.position() + frameBytes);

                    writeBuffer.clear();
                    writeBuffer.put(src);
                    writeBuffer.flip();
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

            close();
        }
    }

    public Path getOutputFile(SceneData scene) {
        return settings.outputFolder.resolve(scene.name + ".mp4");
    }

    public record Settings(
        int width, int height,
        int fps,
        int numBuffers,
        Path outputFolder
    ) { }
}
