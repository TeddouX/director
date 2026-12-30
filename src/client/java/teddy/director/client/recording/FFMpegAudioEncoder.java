package teddy.director.client.recording;

import teddy.director.Director;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.WritableByteChannel;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class FFMpegAudioEncoder {
    private final Path output;
    private final Process process;
    private final WritableByteChannel ffmpegOut;
    private final int videoFps;
    private final float gain;

    public FFMpegAudioEncoder(Path output, int fps, float gain, boolean debugLog) throws IOException {
        this.output = output;
        this.videoFps = fps;
        this.gain = gain;

        List<String> cmd = List.of(
                "ffmpeg",
                "-y", // Overwrite previous output
                "-hide_banner",
                "-f", "s16le", // 16 bits little endian
                "-ar", "48000", // 48kHz
                "-ac", "2", // 2 channels (stereo)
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

    public void mergeIntoVideo(Path videoPath, boolean debug) throws IOException {
        String videoFileName = videoPath.getFileName().toString();
        int dot = videoFileName.indexOf('.');

        String mergedFileName = dot > 0
                ? videoFileName.substring(0, dot) + " Merged" + videoFileName.substring(dot)
                : videoFileName + " Merged";

        Path mergedFilePath = videoPath.resolveSibling(mergedFileName);

        List<String> cmd = List.of(
                "ffmpeg",
                "-y", // Overwrite previous output
                "-i", videoPath.toString(),
                "-i", output.toString(),
                "-map", "0:v:0", // Take video 0 from input 0
                "-map", "1:a:0", // Take audio 0 from input 1
                "-c:v", "copy", // Copy video
                "-c:a", "aac", // Encode audio to AAC
                "-b:a", "192k", // Audio bitrate
                mergedFilePath.toString()
        );

        try {
            File log = new File(mergedFilePath + ".log");
            int exit = new ProcessBuilder(cmd)
                    .redirectErrorStream(true)
                    .redirectOutput(debug
                            ? ProcessBuilder.Redirect.to(log)
                            : ProcessBuilder.Redirect.DISCARD)
                    .start()
                    .waitFor();

            if (exit == 0)
                Director.LOGGER.info("Merged {} to {}", output, mergedFileName);
            else
                Director.LOGGER.error("Merge failed (FFMpeg exit code: {}), see {}", exit, log.getAbsolutePath());

        } catch (InterruptedException _) {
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
