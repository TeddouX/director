package teddy.director.client.data.track;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import imgui.ImGui;
import net.minecraft.client.model.Model;
import net.minecraft.world.entity.EntityType;
import teddy.director.Director;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.DummyData;
import teddy.director.client.entity.rendering.ModelPartLookup;

import java.lang.reflect.Type;
import java.util.*;

public abstract class AbstractDummyModelPartTrack<T extends AbstractKeyframe> extends AbstractTrack<T> {
    protected List<UUID> controlledDummies = new ArrayList<>();
    protected EntityType<?> dummyEntityType = null;
    protected String dummyModelPart = "";
    private String dummyEntityTypeId = "";

    @Override
    public void save(JsonObject obj, Gson gson) {
        super.save(obj, gson);

        obj.add("controlled_dummies", gson.toJsonTree(controlledDummies));
        obj.addProperty("controlled_entity_type", dummyEntityTypeId);
        obj.addProperty("controlled_model_part", dummyModelPart);
    }

    @Override
    public void load(JsonObject obj, Gson gson) {
        super.load(obj, gson);

        Type dummyUUIDsTy = new TypeToken<List<UUID>>(){}.getType();

        JsonElement controlledDummiesElem = obj.get("controlled_dummies");
        if (controlledDummiesElem != null)
            this.controlledDummies = gson.fromJson(controlledDummiesElem, dummyUUIDsTy);
        this.dummyEntityTypeId = obj.has("controlled_entity_type") ? obj.get("controlled_entity_type").getAsString() : "";
        this.dummyModelPart = obj.has("controlled_model_part") ? obj.get("controlled_model_part").getAsString() : "";
    }

    @Override
    public void drawEditWindowContents() {
        ImGui.separatorText("Controlled Dummies");

        if (!controlledDummies.isEmpty())
            ImGui.text("Controlled dummy entity type: %s".formatted(dummyEntityTypeId));

        float btnSize = ImGui.getFrameHeight();
        float padding = ImGui.getStyle().getWindowPaddingX();

        Map<UUID, DummyData> allDummies = DirectorClient.getAllDummies();

        ImGui.setNextItemWidth(-1);
        if (ImGui.beginCombo("##combo", "Add controlled dummy...")) {
            boolean anyShown = false;

            int i = 0;
            for (DummyData dummy : allDummies.values()) {
                if (controlledDummies.contains(dummy.uuid))
                    continue;

                boolean showWarnOnAdd = false;
                if (!dummyEntityTypeId.isEmpty() && !Objects.equals(dummyEntityTypeId, dummy.displayEntityID)) {
                    if (controlledDummies.isEmpty())
                        showWarnOnAdd = true;
                    else continue;
                }

                anyShown = true;
                ImGui.pushID(i);

                ImGui.alignTextToFramePadding();
                ImGui.text(dummy.name);

                ImGui.sameLine(ImGui.getWindowWidth() - btnSize - padding);
                if (ImGui.button("+###%s".formatted(dummy.uuid), btnSize, btnSize)) {
                    if (showWarnOnAdd);
                        // TODO : Warn user and delete keyframes
                    else
                        controlledDummies.add(dummy.uuid);
                }

                ImGui.popID();
            }

            if (!anyShown)
                ImGui.textDisabled("Every dummy is already added");

            ImGui.endCombo();
        }

        ImGui.separator();

        if (ImGui.treeNode("Controlled Dummies")) {
            int toRemove = -1;
            for (int i = 0; i < controlledDummies.size(); i++) {
                UUID dummyUUID = controlledDummies.get(i);
                DummyData dummyData = DirectorClient.getDummy(dummyUUID);

                if (dummyData == null)
                    continue;

                ImGui.pushID(i);

                ImGui.alignTextToFramePadding();
                ImGui.bulletText(dummyData.name);

                ImGui.sameLine(ImGui.getWindowWidth() - btnSize - padding);
                if (ImGui.button("x", btnSize, btnSize))
                    toRemove = i;

                ImGui.popID();
            }

            if (toRemove >= 0)
                controlledDummies.remove(toRemove);

            ImGui.treePop();
        }

        ImGui.separatorText("Controlled model part");

        EntityType<?> entityType = getDummyEntityType();
        if (entityType != null) {
            if (ImGui.beginCombo("Model part", dummyModelPart.isEmpty() ? "Select a model part..." : dummyModelPart)) {
                Model<?> dummyModel = ModelPartLookup.getEntityModel(entityType);
                for (String modelPart : ModelPartLookup.get(dummyModel).keySet()) {
                    if (ImGui.selectable(modelPart, dummyModelPart.equals(modelPart)))
                        dummyModelPart = modelPart;
                }

                ImGui.endCombo();
            }
        }
    }

    @Override
    public boolean isInvalid() {
        return controlledDummies.isEmpty() || dummyModelPart.isEmpty();
    }

    @Override
    public String getInvalidReason() {
        if (controlledDummies.isEmpty())
            return "No controlled dummies selected";
        else if (dummyModelPart.isEmpty())
            return "No model part selected";
        else
            return "";
    }

    private EntityType<?> getDummyEntityType() {
        if (dummyEntityTypeId.isEmpty() && !controlledDummies.isEmpty())
            dummyEntityTypeId = DirectorClient.getDummy(controlledDummies.getFirst()).displayEntityID;

        if (dummyEntityType == null && !dummyEntityTypeId.isEmpty())
            dummyEntityType = Director.entityTypeFromStringId(dummyEntityTypeId);
        return dummyEntityType;
    }
}
