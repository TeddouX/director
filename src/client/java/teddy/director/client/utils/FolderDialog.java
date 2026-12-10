package teddy.director.client.utils;

import org.lwjgl.util.tinyfd.TinyFileDialogs;

import java.util.concurrent.atomic.AtomicReference;

public class FolderDialog {
    private final AtomicReference<String> RESULT = new AtomicReference<>();
    private volatile boolean isOpen = false;
    private final String title;

    public FolderDialog(String title) {
        this.title = title;
    }

    public void open(String defaultPath) {
        if (isOpen) return;
        isOpen = true;

        new Thread(() -> {
            try {
                String path = TinyFileDialogs.tinyfd_selectFolderDialog(title, defaultPath);
                RESULT.set(path);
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
