package teddy.director.client.data;

import java.nio.file.Path;
import java.util.UUID;

public class SkinData {
    public String name;
    public UUID uuid = UUID.randomUUID();
    public String path;

    public SkinData() {}

    public SkinData(String name, String path) {
        this.name = name;
        this.path = path;
    }

    public Path getPath() {
        return Path.of(path);
    }
}
