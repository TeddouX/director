package teddy.director.client.recording;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.WritableByteChannel;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class FFMpegAudioEncoder {
    private final Process process;
    private final WritableByteChannel ffmpegOut;
    private final int videoFps;

    public FFMpegAudioEncoder(Path output, int fps, boolean debugLog) throws IOException {
        videoFps = fps;

        List<String> cmd = List.of(
                "ffmpeg",
                "-y",
                "-hide_banner",
                "-f", "s16le",
                "-ar", "48000",
                "-ac", "2",
                "-i", "pipe:0",
                output.toString()
        );

        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.redirectErrorStream(true);
        pb.redirectOutput(debugLog
                ? ProcessBuilder.Redirect.to(new File(output + ".log"))
                : ProcessBuilder.Redirect.DISCARD
        );

        process = pb.start();
        ffmpegOut = Channels.newChannel(process.getOutputStream());

        AlLoopback.startedRecording();
    }

    public void update() throws IOException {
        ByteBuffer captured = AlLoopback.captureFrame(videoFps);
        ffmpegOut.write(captured);
    }

    public void close() {
        try {
            AlLoopback.stoppedRecording();
            ffmpegOut.close();
            process.waitFor(30, TimeUnit.SECONDS);
        } catch (Exception e) {
            process.destroyForcibly();
        }
    }
}
