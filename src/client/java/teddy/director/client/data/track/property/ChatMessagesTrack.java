package teddy.director.client.data.track.property;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.RegistryOps;
import teddy.director.client.data.track.AbstractTarget;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public class ChatMessagesTrack extends AbstractPropertyTrack<ChatMessagesTrack.Value> {
    public ChatMessagesTrack(AbstractTarget parentTarget, UpdateFunc<Value> updateFunc) {
        super(TrackType.SEND_CHAT, parentTarget, updateFunc, null, Value::new);
    }

    @Override
    protected void saveValue(Value value, DataOutputStream out) throws IOException {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;

        RegistryOps<Tag> ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        Tag tag = ComponentSerialization.CODEC.encodeStart(ops, value.message).getOrThrow();
        NbtIo.writeAnyTag(tag, out);
    }

    @Override
    protected Value loadValue(DataInputStream in, int inVersion) throws IOException {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return new Value();

        RegistryOps<Tag> ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        Tag tag = NbtIo.readAnyTag(in, NbtAccounter.unlimitedHeap());
        Component message = ComponentSerialization.CODEC.parse(ops, tag).getOrThrow();

        return new Value(message);
    }

    public static class Value {
        public Component message = Component.empty();

        public Value() {}

        public Value(Component message) {
            this.message = message;
        }
    }
}
