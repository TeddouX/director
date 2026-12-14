package teddy.director.client.screen.window;

import imgui.ImGui;
import imgui.ImGuiIO;

import java.util.HashMap;
import java.util.Map;

public class ShortcutsHelper {
    private static final Map<String, Shortcut> keybinds = new HashMap<>();

    public static void registerShortcut(String name, int key, boolean hasCtrl, boolean hasShift, boolean hasAlt, Runnable onKeybind) {
        keybinds.put(name, new Shortcut(key, hasCtrl, hasShift, hasAlt, onKeybind));
    }

    public static void update() {
        ImGuiIO io = ImGui.getIO();

        if (io.getWantTextInput()) return;

        boolean ctrl = io.getKeyCtrl() || io.getKeySuper();
        boolean shift = io.getKeyShift();
        boolean alt = io.getKeyAlt();

        for (Shortcut keybind : keybinds.values()) {
            boolean keyPressed = ImGui.isKeyPressed(keybind.key, false);
            if (keyPressed) {
                boolean valid = keybind.hasCtrl == ctrl
                        && keybind.hasShift == shift
                        && keybind.hasAlt == alt;

                if (valid)
                    keybind.onKeybind.run();
            }
        }
    }

    public static Map<String, Shortcut> getRegisteredShortcuts() {
        return keybinds;
    }

    public record Shortcut(
            int key,
            boolean hasCtrl,
            boolean hasShift,
            boolean hasAlt,
            Runnable onKeybind
    ) { }
}
