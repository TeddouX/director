package teddy.director.client.data.track;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import imgui.ImGui;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import teddy.director.Director;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.DummyData;
import teddy.director.client.data.TimelineData;
import teddy.director.client.entity.DummyEntity;
import teddy.director.client.entity.rendering.ModelPartLookup;
import teddy.director.client.rendering.controller.ScenePlaybackController;

import java.lang.reflect.Type;
import java.util.*;

public abstract class AbstractDummyModelPartTrack<T extends AbstractKeyframe> extends AbstractTrack<T> {
    private boolean useOffset = true;

    protected List<UUID> controlledDummies = new ArrayList<>();

    private String dummyEntityTypeId = "";
    protected EntityType<?> dummyEntityType = null;

    private ModelPart modelPart = null;
    private String modelPartPath = "";
    private Vec3 defaultModelPartPos = Vec3.ZERO;
    private Vec3 defaultModelPartRot = Vec3.ZERO;

    public AbstractDummyModelPartTrack(TimelineData parentTimeline) {
        super(parentTimeline);
    }

    @Override
    public void save(JsonObject obj, Gson gson) {
        super.save(obj, gson);

        obj.add("controlled_dummies", gson.toJsonTree(controlledDummies));
        obj.addProperty("controlled_entity_type", dummyEntityTypeId);
        obj.addProperty("controlled_model_part", modelPartPath);
        obj.addProperty("use_offset", useOffset);
    }

    @Override
    public void load(JsonObject obj, Gson gson) {
        Type dummyUUIDsTy = new TypeToken<List<UUID>>(){}.getType();

        JsonElement controlledDummiesElem = obj.get("controlled_dummies");
        if (controlledDummiesElem != null)
            controlledDummies = gson.fromJson(controlledDummiesElem, dummyUUIDsTy);

        dummyEntityTypeId = obj.has("controlled_entity_type") ? obj.get("controlled_entity_type").getAsString() : "";
        modelPartPath = obj.has("controlled_model_part") ? obj.get("controlled_model_part").getAsString() : "";
        useOffset = obj.has("use_offset") ? obj.get("use_offset").getAsBoolean() : true;

        if (!controlledDummies.isEmpty()) {
            // All dummies should be of the same type, so we can just take the first one
            DummyData dummy = getParentScene().dummies.get(controlledDummies.getFirst());
            if (dummy != null)
                loadDummyFields(dummy);
        }

        super.load(obj, gson);
    }

    @Override
    public void drawEditWindowContents() {
        ImGui.separatorText("Controlled Dummies");

        if (!controlledDummies.isEmpty())
            ImGui.text("Controlled dummy entity type: %s".formatted(dummyEntityTypeId));

        float btnSize = ImGui.getFrameHeight();
        float padding = ImGui.getStyle().getWindowPaddingX();

        Map<UUID, DummyData> allDummies = getParentScene().dummies;

        ImGui.setNextItemWidth(-1);
        if (ImGui.beginCombo("##combo", "Add controlled dummy...")) {
            boolean anyShown = false;

            int i = 0;
            for (DummyData dummy : allDummies.values()) {
                if (controlledDummies.contains(dummy.uuid))
                    continue;

                anyShown = true;
                ImGui.pushID(i);

                ImGui.alignTextToFramePadding();
                ImGui.text(dummy.name);

                ImGui.sameLine(ImGui.getWindowWidth() - btnSize - padding);

                if (ImGui.button("+###add_button_%s".formatted(dummy.uuid), btnSize, btnSize)) {
                    boolean showWarnOnAdd = false;
                    boolean shouldAdd = true;
                    if (!dummyEntityTypeId.isEmpty() && !Objects.equals(dummyEntityTypeId, dummy.displayEntityID)) {
                        shouldAdd = false;
                        if (controlledDummies.isEmpty())
                            showWarnOnAdd = true;
                    }

                    if (showWarnOnAdd) {
                        // TODO : Warn user and delete old keyframes
                    }
                    else if (shouldAdd) {
                        if (controlledDummies.isEmpty())
                            loadDummyFields(dummy);

                        controlledDummies.add(dummy.uuid);
                    }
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
                DummyData dummyData = allDummies.get(dummyUUID);
                if (dummyData == null) continue;

                if (!Objects.equals(dummyData.displayEntityID, dummyEntityTypeId)) {
                    toRemove = i;
                    continue;
                }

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

        if (ImGui.checkbox("Use Offset ?", useOffset))
            useOffset = !useOffset;

        if (dummyEntityType != null) {
            if (ImGui.beginCombo("Model part", modelPartPath.isEmpty() ? "Select a model part..." : modelPartPath)) {
                Model<?> dummyModel = ModelPartLookup.getEntityModel(dummyEntityType);
                for (String modelPart : ModelPartLookup.getModelParts(dummyModel).keySet()) {
                    if (ImGui.selectable(modelPart, modelPartPath.equals(modelPart))) {
                        modelPartPath = modelPart;
                        loadDummyModelData(modelPartPath);
                    }
                }

                ImGui.endCombo();
            }
        }
    }

    @Override
    public boolean isInvalid() {
        return controlledDummies.isEmpty() || modelPartPath.isEmpty();
    }

    @Override
    public String getInvalidReason() {
        if (controlledDummies.isEmpty())
            return "No controlled dummies selected";
        else if (modelPartPath.isEmpty())
            return "No model part selected";
        else
            return "";
    }

    private void loadDummyFields(DummyData dummy) {
        dummyEntityTypeId = dummy.displayEntityID;
        dummyEntityType = Director.entityTypeFromStringId(dummyEntityTypeId);

        if (!modelPartPath.isEmpty())
            loadDummyModelData(modelPartPath);
    }

    private void loadDummyModelData(String modelPartPath) {
        if (modelPartPath.isEmpty()) return;

        Model<?> model = ModelPartLookup.getEntityModel(dummyEntityType);
        modelPart = ModelPartLookup.getModelParts(model).get(modelPartPath);
        defaultModelPartPos = new Vec3(modelPart.x, modelPart.y, modelPart.z);
        defaultModelPartRot = new Vec3(modelPart.xRot, modelPart.yRot, modelPart.zRot);
    }

    protected @Nullable DummyEntity getFirstDummyEntity() {
        ScenePlaybackController controller = DirectorClient.getScenePlaybackController();
        if (controlledDummies.isEmpty()) return null;

        return controller.getDummyEntity(controlledDummies.getFirst());
    }

    protected String getModelPartPath() {
        return modelPartPath;
    }

    protected ModelPart getModelPart() {
        return modelPart;
    }

    protected Vec3 getDefaultModelPartPos() {
        return defaultModelPartPos;
    }

    protected Vec3 getDefaultModelPartRot() {
        return defaultModelPartRot;
    }

    protected boolean shouldUseOffset() {
        return useOffset;
    }
}
