package teddy.director.client.recording;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.WritableByteChannel;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

public class FFMpegVideoEncoder {
    private static final Slot STOP_SLOT = new Slot(-1, ByteBuffer.allocate(0));

    private final Path output;
    private final Process process;
    private final WritableByteChannel ffmpegOut;
    private final BlockingQueue<Slot> freeSlots;
    private final BlockingQueue<Slot> fullSlots;
    private final Thread writerThread;
    private volatile Throwable writerThreadError;
    private final int bufferCount;

    public FFMpegVideoEncoder(Path output, int width, int height, int fps, int bufferCount, boolean debugLog) throws IOException {
        if (width % 2 != 0 || height % 2 != 0)
            throw new IllegalArgumentException("H.264 needs even dimensions");

        this.output = output;

        List<String> cmd = List.of(
                "ffmpeg",
                "-y", // Overwrite previous output
                "-hide_banner",
                "-f", "rawvideo", // We are giving raw, uncompressed frames
                "-pix_fmt", "rgba", // in RGBA format
                "-s", width + "x" + height,
                "-framerate", String.valueOf(fps),
                "-i", "pipe:0",
                "-vf", "vflip", // Flip each frame vertically
                "-c:v", "libx264", // H.264 encoder
                "-preset", "fast", // Encoding speed
                "-crf", "16", // Lower is better quality, default 23
                "-pix_fmt", "yuv420p",
                output.toString()
        );

        ProcessBuilder pb = new ProcessBuilder(cmd);
        // Merge stderr into stdout
        pb.redirectErrorStream(true);
        // Redirect the processe's stdout into our stdout
        pb.redirectOutput(debugLog
                ? ProcessBuilder.Redirect.to(new File(output + ".log"))
                : ProcessBuilder.Redirect.DISCARD
        );

        process = pb.start();
        ffmpegOut = Channels.newChannel(process.getOutputStream());

        this.bufferCount = bufferCount;
        freeSlots = new ArrayBlockingQueue<>(bufferCount);
        fullSlots = new ArrayBlockingQueue<>(bufferCount);
        for (int i = 0; i < bufferCount; i++)
            freeSlots.add(new Slot(i, ByteBuffer.allocateDirect(width * height * 4)));

        writerThread = new Thread(this::writeLoopThread, "ffmpeg-writer");
        writerThread.setDaemon(true);
        writerThread.start();
    }

    public Slot getSlot() throws InterruptedException {
        while (true) {
            if (writerThreadError != null)
                throw new IllegalStateException("Encoder failed", writerThreadError);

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

    public Path getOutput() {
        return output;
    }

    public record Slot(int index, ByteBuffer buffer) {}
}
