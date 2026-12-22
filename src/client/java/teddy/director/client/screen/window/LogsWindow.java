package teddy.director.client.screen.window;

import imgui.ImGui;
import imgui.flag.ImGuiWindowFlags;
import teddy.director.Director;
import teddy.director.client.utils.CircularStack;
import teddy.director.client.utils.imgui.ImGuiColors;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class LogsWindow {
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter
            .ofPattern("HH:mm:ss")
            .withZone(ZoneId.systemDefault());

    private static final int MAX_LINES = 100;
    private static final CircularStack<Line> lines = new CircularStack<>(MAX_LINES);

    public static void draw() {
        ImGui.begin("Logs", null, ImGuiWindowFlags.MenuBar);

        if (ImGui.beginMenuBar()) {
            if (ImGui.menuItem("Clear"))
                lines.clear();

            ImGui.endMenuBar();
        }

        for (int i = 0; i < lines.size(); i++) {
            Line line = lines.get(i);
            String fmtMessage = "[%s]: %s".formatted(DATE_TIME_FORMATTER.format(line.time), line.mess);

            switch (line.level) {
                case INFO: ImGui.text("INFO %s".formatted(fmtMessage));
                case WARN: ImGui.textColored(ImGuiColors.withAlpha(ImGuiColors.WARN_TEXT), "WARN %s".formatted(fmtMessage));
                case ERROR: ImGui.textColored(ImGuiColors.withAlpha(ImGuiColors.ERROR_TEXT), "ERROR %s".formatted(fmtMessage));
            }
        }

        if (ImGui.getScrollY() >= ImGui.getScrollMaxY())
            ImGui.setScrollHereY(1.0f);

        ImGui.end();
    }

    public static void addLog(Level level, String message) {
        lines.push(new Line(Instant.now(), level, message));

        switch (level) {
            case INFO -> Director.LOGGER.info(message);
            case WARN -> Director.LOGGER.warn(message);
            case ERROR -> Director.LOGGER.error(message);
        }
    }

    public enum Level {
        INFO,
        WARN,
        ERROR,
    }

    private record Line(Instant time, Level level, String mess) {}
}
