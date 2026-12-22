package teddy.director.client.rendering.controller;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import teddy.director.Director;
import teddy.director.client.data.SkinData;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class MovieSkinsController {
    private final Map<UUID, Identifier> skinOverrides = new HashMap<>();

    public MovieSkinsController() {}

    public void add(SkinData skinData) throws IOException {
        Identifier texId = Director.id("skins/" + skinData.uuid);
        try (InputStream in = Files.newInputStream(skinData.getPath())) {
            NativeImage image = NativeImage.read(in);
            Minecraft.getInstance()
                    .getTextureManager()
                    .register(texId, new DynamicTexture(texId::toString, image));
        }

        skinOverrides.put(skinData.uuid, texId);
    }

    public void reload(SkinData skin) throws IOException {
        release(skin);
        add(skin);
    }

    public void release(SkinData skin) {
        Identifier id = skinOverrides.remove(skin.uuid);
        if (id == null)
            return;

    }

    public void clear() {
        for (Identifier id : skinOverrides.values())
            Minecraft.getInstance().getTextureManager().release(id);

        skinOverrides.clear();
    }

    public Identifier getOverride(UUID skinUUID) {
        return skinOverrides.get(skinUUID);
    }
}
