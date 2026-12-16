package teddy.director.client.utils;

import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

public class FileDialog {
    private volatile CompletableFuture<String> future = CompletableFuture.completedFuture(null);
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

        CompletableFuture<String> f = new CompletableFuture<>();
        future = f;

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

                f.complete(selected);
            }
            catch (Throwable t) {
                f.completeExceptionally(t);
            }
            finally {
                isOpen = false;
            }
        }, "folder_dialog_%s".formatted(title)).start();
    }

    public String get() {
        try {
            return future.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } catch (ExecutionException e) {
            return null;
        }
    }

    public String poll() {
        CompletableFuture<String> f = future;
        if (!f.isDone()) return null;

        String res = f.getNow(null);
        future = CompletableFuture.completedFuture(null);
        return res;
    }

    public boolean isOpen() {
        return isOpen;
    }
}
