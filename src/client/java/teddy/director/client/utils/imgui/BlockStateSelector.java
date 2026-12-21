package teddy.director.client.utils.imgui;

import imgui.ImGui;
import imgui.type.ImBoolean;
import imgui.type.ImString;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.*;

public class BlockStateSelector {
    private static final List<Entry> entries;

    private final String title;
    private final ImBoolean windowOpen = new ImBoolean(false);
    private final ImString searchIString = new ImString();
    private BlockState selected = Blocks.STONE.defaultBlockState();

    public BlockStateSelector(String title) {
        this.title = title;
    }

    public void open() {
        windowOpen.set(true);
    }

    public BlockState getSelected() {
        return selected;
    }

    public void setSelected(BlockState selected) {
        this.selected = selected;
    }

    public boolean draw() {
        if (!windowOpen.get()) return false;

        boolean hasChangedThisFrame = false;

        ImGui.begin(title, windowOpen);

        ImGui.separatorText("Search");
        ImGui.inputTextWithHint("###search_block", "Search for a block...", searchIString);

        ImGui.beginChild("List", 0f, 260f, true);
        String query = searchIString.get().toLowerCase(Locale.ROOT).trim();
        for (Entry entry : entries) {
            if (!entry.searchText().contains(query)) continue;

            boolean clicked = ImGui.selectable(entry.id, selected.is(entry.block()));
            if (clicked && !selected.is(entry.block())) {
                hasChangedThisFrame = true;
                selected = entry.block.defaultBlockState();
            }
        }
        ImGui.endChild();

        ImGui.separatorText("Properties");

        Collection<Property<?>> properties = selected.getBlock().defaultBlockState().getProperties();
        if (properties.isEmpty()) {
            ImGui.textDisabled("This block has no properties");
        }

        for (Property<?> property : properties) {
            hasChangedThisFrame |= drawProperty(property);
        }

        ImGui.separator();
        if (ImGui.button("Reset to default")) {
            selected = selected.getBlock().defaultBlockState();
            hasChangedThisFrame = true;
        }

        ImGui.end();

        return hasChangedThisFrame;
    }

    private <T extends Comparable<T>> boolean drawProperty(Property<T> prop) {
        T current = selected.getValue(prop);

        boolean changed = false;
        if (prop instanceof BooleanProperty boolProp) {
            boolean value = selected.getValue(boolProp);
            if (ImGui.checkbox(prop.getName(), value)) {
                selected = selected.setValue(boolProp, !value); // Value changed
                changed = true;
            }

            return changed;
        }

        if (ImGui.beginCombo(prop.getName(), prop.getName(current))) {
            for (T value : prop.getPossibleValues()) {
                boolean isCurrent = value.equals(current);
                if (ImGui.selectable(prop.getName(value), isCurrent)) {
                    selected = selected.setValue(prop, value);
                    changed = true;
                }

                if (isCurrent)
                    ImGui.setItemDefaultFocus();
            }

            ImGui.endCombo();
        }

        return changed;
    }

    private static List<Entry> loadEntries() {
        List<Entry> res = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            String id = BuiltInRegistries.BLOCK.getKey(block).toString();
            String name = block.getName().getString();
            // ID and name separated by a space to make searching easier
            String searchText = (id + " " + name).toLowerCase(Locale.ROOT);

            res.add(new Entry(block, id, searchText));
        }

        res.sort(Comparator.comparing(Entry::id));
        return res;
    }

    static {
        entries = loadEntries();
    }

    private record Entry(Block block, String id, String searchText) {}
}
