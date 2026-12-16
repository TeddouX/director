package teddy.director.client.utils;

import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

import java.util.concurrent.atomic.AtomicReference;

public class FileDialog {
    private final AtomicReference<String> RESULT = new AtomicReference<>();
    private volatile boolean isOpen = false;
    private final String title;
    private final String[] extensions;
    private final String fileDesc;

    public FileDialog(String title, String[] extensions, String fileDesc) {
        this.title = title;
        this.extensions = extensions;
        this.fileDesc = fileDesc;
    }

    public void open(String defaultPath) {
        if (isOpen) return;
        isOpen = true;

        new Thread(() -> {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                PointerBuffer filters = stack.mallocPointer(extensions.length);
                for (String ext : extensions)
                    filters.put(stack.UTF8(ext));
                filters.flip();

                String selected = TinyFileDialogs.tinyfd_openFileDialog(
                        "Select a file",
                        defaultPath,
                        filters,
                        fileDesc,
                        false
                );

                RESULT.set(selected);
            }
            finally {
                isOpen = false;
            }
        }, "folder_dialog_%s".formatted(title)).start();
    }

    public String poll() {
        return RESULT.getAndSet(null);
    }

    public boolean isOpen() {
        return isOpen;
    }
}
