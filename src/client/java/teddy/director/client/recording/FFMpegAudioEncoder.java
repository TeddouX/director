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
    private final float gain;

    public FFMpegAudioEncoder(Path output, int fps, float gain, boolean debugLog) throws IOException {
        this.videoFps = fps;
        this.gain = gain;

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

        if (gain != 1f)
            applyGain(captured);

        ffmpegOut.write(captured);
    }

    public void applyGain(ByteBuffer buf) {
        for (int i = 0; i + 1 < buf.limit(); i += 2) {
            int scaled = Math.round(buf.getShort(i) * gain);
            buf.putShort(i, (short) Math.clamp(scaled, Short.MIN_VALUE, Short.MAX_VALUE));
        }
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
