package teddy.director.client.data;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.phys.Vec3;
import teddy.director.client.utils.Named;

import java.util.UUID;

public class DummyData extends Named {
    public UUID uuid;

    // The displayed entity
    public String displayEntityID;
    public Vec3 pos;
    public boolean isSlim = true;
    public UUID skinUUID;
    public boolean hasWalkAnim;

    public DummyData() {
        super("");
    }

    public DummyData(String name) {
        super(name);

        this.uuid = UUID.randomUUID();
    }

    public EntityType<?> getEntityType() {
        Identifier id = Identifier.parse(displayEntityID);
        return BuiltInRegistries.ENTITY_TYPE.getValue(id);
    }

    public boolean isPlayer() {
        return getEntityType() == EntityTypes.PLAYER;
    }
}
