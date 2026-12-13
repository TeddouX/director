package teddy.director.client.rendering;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.WritableByteChannel;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

public class FFmpegEncoder {
    private static final Slot STOP_SLOT = new Slot(-1, ByteBuffer.allocate(0));

    private final Process process;
    private final WritableByteChannel ffmpegOut;
    private final BlockingQueue<Slot> freeSlots;
    private final BlockingQueue<Slot> fullSlots;
    private final Thread writerThread;
    private volatile Throwable writerThreadError;
    private volatile boolean closed;
    private final int bufferCount;

    public FFmpegEncoder(Path output, int width, int height, int fps, int bufferCount, boolean debugLog) throws IOException {
        if (width % 2 != 0 || height % 2 != 0)
            throw new IllegalArgumentException("H.264 needs even dimensions");

        List<String> cmd = List.of(
                "ffmpeg",
                "-y",
                "-hide_banner",
                "-loglevel", debugLog ? "info" : "error",
                "-f", "rawvideo", "-pix_fmt", "rgba",
                "-s", width + "x" + height,
                "-framerate", String.valueOf(fps),
                "-i", "-",
                "-vf", "vflip",
                "-c:v", "libx264",
                "-preset", "fast",
                "-crf", "16",
                "-pix_fmt", "yuv420p",
                "-movflags", "+faststart",
                output.toString()
        );

        ProcessBuilder pb = new ProcessBuilder(cmd);
        // Merge stderr into stdout
        pb.redirectErrorStream(true);
        // Redirect the processe's stdout into our stdout
        pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);

        process = pb.start();
        ffmpegOut = Channels.newChannel(process.getOutputStream());

        this.bufferCount = bufferCount;
        freeSlots = new ArrayBlockingQueue<>(bufferCount);
        fullSlots = new ArrayBlockingQueue<>(bufferCount);
        for (int i = 0; i < bufferCount; i++)
            freeSlots.add(new Slot(i, ByteBuffer.allocateDirect(width * height * 4)));

        writerThread = new Thread(this::writeLoopThread, "ffmpeg-writer");
        writerThread.start();
    }

    public Slot getSlot() throws InterruptedException {
        while (true) {
            if (writerThreadError != null)
                throw new IllegalStateException("Encoder failed", writerThreadError);
            if (closed)
                throw new InterruptedException("Encoder closed");

            Slot slot = freeSlots.poll(50, TimeUnit.MILLISECONDS);
            if (slot != null && slot != STOP_SLOT)
                return slot;
        }
    }

    public void releaseSlot(Slot slot) {
        slot.buffer().clear();
        freeSlots.offer(slot);
    }

    public void finish() {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(100);
        try {
            while (
                    freeSlots.size() < bufferCount
                    && writerThreadError == null
                    && System.nanoTime() < deadline
            ) {
                Thread.sleep(5);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        close();
    }

    public void putFrame(Slot slot) throws InterruptedException {
        fullSlots.put(slot);
    }

    private void writeLoopThread() {
        try {
            while (true) {
                Slot slot = fullSlots.take();
                if (slot == STOP_SLOT)
                    break;

                ByteBuffer buf = slot.buffer();
                while (buf.hasRemaining())
                    ffmpegOut.write(buf);

                releaseSlot(slot);
            }
        } catch (Throwable t) {
            writerThreadError = t;
            freeSlots.offer(STOP_SLOT);
        }
    }

    public void close() {
        try {
            fullSlots.put(STOP_SLOT);
            writerThread.join();
            ffmpegOut.close();
            process.waitFor(30, TimeUnit.SECONDS);
        } catch (Exception e) {
            process.destroyForcibly();
        }
    }

    public record Slot(int index, ByteBuffer buffer) {}
}
