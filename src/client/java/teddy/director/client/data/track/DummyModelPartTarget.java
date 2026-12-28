package teddy.director.client.data.track;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import imgui.ImGui;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import teddy.director.Director;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.DummyData;
import teddy.director.client.data.TimelineData;
import teddy.director.client.data.track.property.AbstractPropertyTrack;
import teddy.director.client.data.track.property.TrackType;
import teddy.director.client.data.track.property.Vec3PropertyTrack;
import teddy.director.client.entity.DummyEntity;
import teddy.director.client.entity.rendering.ModelPartLookup;
import teddy.director.client.rendering.controller.ScenePlaybackController;
import teddy.director.client.screen.Freecam;
import teddy.director.client.utils.imgui.ImGuiRendering;

import java.io.IOException;
import java.lang.reflect.Type;
import java.util.*;

public class DummyModelPartTarget extends AbstractTarget {
    public static final String ID = "dummy_model_part";

    protected List<UUID> controlledDummies = new ArrayList<>();

    private String dummyEntityTypeId = "";
    protected EntityType<?> dummyEntityType = null;

    private String modelPartPath = "";
    private Vec3 defaultModelPartPos = Vec3.ZERO;
    private Vec3 defaultModelPartRot = Vec3.ZERO;

    public DummyModelPartTarget(TimelineData parentTimeline) {
        super(parentTimeline);
    }

    @Override
    public String getID() {
        return ID;
    }

    @Override
    protected List<AbstractPropertyTrack<?>> initProperties() {
        return List.of(
                new Vec3PropertyTrack(TrackType.POSITION, this,
                        (ms, track) -> updateModelPart(ms, (Vec3PropertyTrack) track),
                        (kf, _) -> {
                            boolean dirty = false;
                            if (ImGui.button("Reset")) {
                                kf.value = defaultModelPartPos;
                                dirty = true;
                            }

                            dirty |= drawGizmo(kf, true);

                            return dirty;
                        })
                        .defaultValSupplier(() -> defaultModelPartPos),

                new Vec3PropertyTrack(TrackType.ROTATION, this,
                        (ms, track) -> updateModelPart(ms, (Vec3PropertyTrack) track),
                        (kf, _) -> {
                            boolean dirty = false;
                            if (ImGui.button("Reset")) {
                                kf.value = defaultModelPartRot;
                                dirty = true;
                            }

                            dirty |= drawGizmo(kf, false);

                            return dirty;
                        })
                        .convertToRadians(true)
                        .defaultValSupplier(() -> defaultModelPartRot)
        );
    }

    @Override
    public void save(JsonObject obj, Gson gson) throws IOException {
        super.save(obj, gson);

        obj.add("controlled_dummies", gson.toJsonTree(controlledDummies));
        obj.addProperty("controlled_entity_type", dummyEntityTypeId);
        obj.addProperty("controlled_model_part", modelPartPath);
    }

    @Override
    public void load(JsonObject obj, Gson gson) throws IOException {
        Type dummyUUIDsTy = new TypeToken<List<UUID>>(){}.getType();

        JsonElement controlledDummiesElem = obj.get("controlled_dummies");
        if (controlledDummiesElem != null)
            controlledDummies = gson.fromJson(controlledDummiesElem, dummyUUIDsTy);

        dummyEntityTypeId = obj.has("controlled_entity_type") ? obj.get("controlled_entity_type").getAsString() : "";
        modelPartPath = obj.has("controlled_model_part") ? obj.get("controlled_model_part").getAsString() : "";

        if (!controlledDummies.isEmpty()) {
            // All dummies should be of the same type, so we can just take the first one
            DummyData dummy = parentScene().dummies.get(controlledDummies.getFirst());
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

        Map<UUID, DummyData> allDummies = parentScene().dummies;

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
    public boolean isValid() {
        return !controlledDummies.isEmpty() && !modelPartPath.isEmpty();
    }

    @Override
    public String getInvalidReason() {
        if (isValid()) return super.getInvalidReason();

        StringBuilder sb = new StringBuilder();
        boolean hasDummies = !controlledDummies.isEmpty();
        if (!hasDummies)
            sb.append("No controlled dummies added");
        if (modelPartPath.isEmpty())
            sb.append("%s No model part selected".formatted(hasDummies ? "" : " &"));
        return sb.toString();
    }

    private void updateModelPart(long ms, Vec3PropertyTrack track) {
        var keyframes = track.getKeyframesAround(ms);
        if (keyframes == null) return;

        var before = keyframes.getBefore();
        var after = keyframes.getAfter();

        Vec3 lerpedVal;
        if (before == after) {
            lerpedVal = after.value;
        }
        else {
            double t = getEaseCoeff(ms, before, after);
            lerpedVal = before.value.lerp(after.value, t);
        }

        for (UUID controlledDummyUUID : controlledDummies) {
            DummyEntity dummyEntity = DirectorClient.getScenePlaybackController().getDummyEntity(controlledDummyUUID);
            if (dummyEntity == null) {
                controlledDummies.remove(controlledDummyUUID);
                continue;
            }

            if (track.getType() == TrackType.POSITION)
                dummyEntity.updateModelPartPos(modelPartPath, lerpedVal, false /*TODO: re-add offsets*/);
            else
                dummyEntity.updateModelPartRot(modelPartPath, lerpedVal, false);
        }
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
        ModelPart modelPart = ModelPartLookup.getModelParts(model).get(modelPartPath);
        defaultModelPartPos = new Vec3(modelPart.x, modelPart.y, modelPart.z);
        defaultModelPartRot = new Vec3(modelPart.xRot, modelPart.yRot, modelPart.zRot);
    }

    private boolean drawGizmo(Vec3PropertyTrack.Keyframe kf, boolean isPos) {
        if (controlledDummies.isEmpty()) return false;

        ScenePlaybackController controller = DirectorClient.getScenePlaybackController();
        DummyEntity dummyEntity = controller.getDummyEntity(controlledDummies.getFirst());
        if (dummyEntity == null) return false;

        float bodyYaw = dummyEntity.yBodyRot * Mth.DEG_TO_RAD;
        Vec3 dummyPos = dummyEntity.position();
        Vec3 worldPos = (isPos ? Vec3.ZERO : defaultModelPartPos)
                .add(isPos ? kf.value : Vec3.ZERO)
                .yRot(Mth.PI + bodyYaw)
                .scale(1f/16)
                .add(0, -1.501f, 0)
                .multiply(-1, -1, 1)
                .add(dummyPos);

        if (!Freecam.isInFront(worldPos))
            return false;

        Quaternionf parentRotation = new Quaternionf().rotateY(bodyYaw).rotateX(Mth.PI);
        Matrix4f newModel;
        if (isPos) {
            newModel = ImGuiRendering.drawTGizmo(
                    Freecam.viewMat.get(new float[16]),
                    Freecam.projMat.get(new float[16]),
                    Freecam.getModelMat(worldPos, dummyEntity.yBodyRot, 0f)
            );
        }
        else {
            Quaternionf full = parentRotation.rotateZYX(
                    (float)(defaultModelPartRot.z + kf.value.z),
                    (float)(defaultModelPartRot.y + kf.value.y),
                    (float)(defaultModelPartRot.x + kf.value.x)
            );

            float[] modelMat = new Matrix4f()
                    .set(Freecam.getModelMat(worldPos))
                    .rotate(full)
                    .get(new float[16]);

            newModel = ImGuiRendering.drawRXRYRZGizmos(
                    Freecam.viewMat.get(new float[16]),
                    Freecam.projMat.get(new float[16]),
                    modelMat
            );
        }

        if (newModel == null) return false;

        if (isPos) {
            worldPos = ImGuiRendering.getTranslation(newModel, Freecam.pos);
            kf.value = worldPos
                    .subtract(dummyPos)
                    .multiply(-1, -1, 1)
                    .subtract(0, -1.501f, 0)
                    .scale(16f)
                    .yRot(-Mth.PI - bodyYaw);
        }
        else {
            Vector3f euler = new Quaternionf(parentRotation)
                    .conjugate()
                    .mul(newModel.getNormalizedRotation(new Quaternionf()))
                    .getEulerAnglesZYX(new Vector3f());

            kf.value = kf.value.add(new Vec3(euler.x, euler.y, euler.z));
        }

        return true;
    }

    @Override
    public boolean hasEditWindow() {
        return true;
    }
}
