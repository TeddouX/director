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

public final class FFmpegEncoder {
    private static final ByteBuffer STOP_BUFFER = ByteBuffer.allocate(0);

    private final Process process;
    private final WritableByteChannel ffmpegOut;
    private final BlockingQueue<ByteBuffer> freeBuffers;
    private final BlockingQueue<ByteBuffer> fullBuffers;
    private final Thread writerThread;
    private volatile Throwable writerThreadError;
    private volatile boolean closed;
    private final int bufferCount;


    public FFmpegEncoder(Path output, int width, int height, int fps, int bufferCount) throws IOException {
        if (width % 2 != 0 || height % 2 != 0)
            throw new IllegalArgumentException("H.264 needs even dimensions");

        List<String> cmd = List.of(
                "ffmpeg", "-y",
                "-f", "rawvideo", "-pix_fmt", "rgba",
                "-s", width + "x" + height,
                "-framerate", String.valueOf(fps),
                "-i", "-",
                "-vf", "vflip",
                "-c:v", "libx264", "-preset", "fast", "-crf", "16",
                "-pix_fmt", "yuv420p",
                "-movflags", "+faststart",
                output.toString()
        );

        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.redirectErrorStream(true);
        pb.redirectOutput(output.resolveSibling(output.getFileName() + ".log").toFile());

        process = pb.start();
        ffmpegOut = Channels.newChannel(process.getOutputStream());

        this.bufferCount = bufferCount;
        freeBuffers = new ArrayBlockingQueue<>(bufferCount);
        fullBuffers = new ArrayBlockingQueue<>(bufferCount);
        for (int i = 0; i < bufferCount; i++)
            freeBuffers.add(ByteBuffer.allocateDirect(width * height * 4));

        writerThread = new Thread(this::writeLoopThread, "ffmpeg-writer");
        writerThread.start();
    }

    public ByteBuffer getWriteBuffer() throws InterruptedException {
        while (true) {
            if (writerThreadError != null)
                throw new IllegalStateException("Encoder failed", writerThreadError);
            if (closed)
                throw new InterruptedException("Encoder closed");
            ByteBuffer b = freeBuffers.poll(50, TimeUnit.MILLISECONDS);
            if (b != null && b != STOP_BUFFER && b.capacity() > 0)
                return b;
        }
    }

    public void releaseBuffer(ByteBuffer buf) {
        buf.clear();
        freeBuffers.offer(buf);
    }

    public void finish() {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(100);
        try {
            while (
                    freeBuffers.size() < bufferCount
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

    public void putFrame(ByteBuffer buf) throws InterruptedException {
        fullBuffers.put(buf);
    }

    private void writeLoopThread() {
        try {
            while (true) {
                ByteBuffer buf = fullBuffers.take();
                if (buf == STOP_BUFFER)
                    break;

                while (buf.hasRemaining())
                    ffmpegOut.write(buf);

                buf.clear();
                freeBuffers.put(buf);
            }
        } catch (Throwable t) {
            writerThreadError = t;
            freeBuffers.offer(ByteBuffer.allocate(0));
        }
    }

    public void close() {
        try {
            fullBuffers.put(STOP_BUFFER);
            writerThread.join();
            ffmpegOut.close();
            process.waitFor(30, TimeUnit.SECONDS);
        } catch (Exception e) {
            process.destroyForcibly();
        }
    }
}
