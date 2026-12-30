package teddy.director.client.utils.imgui;

import foundry.imgui.api.ImGuiMC;
import foundry.imgui.api.ImGuiTextureProvider;
import imgui.ImDrawList;
import imgui.ImGui;
import imgui.ImVec2;
import imgui.extension.imguizmo.ImGuizmo;
import imgui.extension.imguizmo.flag.Mode;
import imgui.extension.imguizmo.flag.Operation;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import teddy.director.client.data.DummyData;
import teddy.director.client.rendering.Rotation2D;

import java.util.Map;
import java.util.UUID;

public class ImGuiRendering {
    private static final int[][] CUBE_EDGES = {
            {0,1},{1,3},{3,2},{2,0},   // bottom
            {4,5},{5,7},{7,6},{6,4},   // top
            {0,4},{1,5},{2,6},{3,7}    // verticals
    };

    public static boolean isUsingAnyGizmos = false;
    private static int gizmoID = 0;

    public static void drawBoundingBox(AABB bb, int color) {
        Vec3[] c = new Vec3[8];
        for (int i = 0; i < 8; i++) {
            c[i] = new Vec3(
                    (i & 0b001) == 0 ? bb.minX : bb.maxX,
                    (i & 0b010) == 0 ? bb.minY : bb.maxY,
                    (i & 0b100) == 0 ? bb.minZ : bb.maxZ
            );
        }

        ImDrawList dl = ImGui.getBackgroundDrawList();
        for (int[] e : CUBE_EDGES)
            drawLine3D(dl, c[e[0]], c[e[1]], color, 1.5f);
    }

    public static void drawFrustum(
            Vec3 pos,
            float yawRad, float pitchRad,
            float fovDeg,
            float aspect,
            float near, float far,
            int color
    ) {
        Vec3 look = new Vec3(
                -Mth.sin(yawRad) * Mth.cos(pitchRad),
                -Mth.sin(pitchRad),
                Mth.cos(yawRad) * Mth.cos(pitchRad)
        );

        Vec3 up = new Vec3(
                -Mth.sin(yawRad) * Mth.sin(pitchRad),
                Mth.cos(pitchRad),
                Mth.cos(yawRad) * Mth.sin(pitchRad)
        );

        Vec3 right = look.cross(up);

        double tanHalf = Math.tan(Math.toRadians(fovDeg) * 0.5);

        Vec3[] c = new Vec3[8];
        for (int i = 0; i < 8; i++) {
            double d = (i & 4) == 0 ? near : far;
            double hh = tanHalf * d;
            double hw = hh * aspect;
            double sx = (i & 1) == 0 ? -1 : 1;
            double sy = (i & 2) == 0 ? -1 : 1;
            c[i] = pos
                    .add(look.scale(d))
                    .add(right.scale(sx * hw))
                    .add(up.scale(sy * hh));
        }

        ImDrawList dl = ImGui.getBackgroundDrawList();
        for (int[] e : CUBE_EDGES)
            drawLine3D(dl, c[e[0]], c[e[1]], color, 1.5f);
    }

    public static void drawLine3D(ImDrawList dl, Vec3 a, Vec3 b, int color, float thickness) {
        Minecraft mc = Minecraft.getInstance();
        Camera cam = mc.gameRenderer.mainCamera();
        Vec3 viewPos = cam.position();
        Vec3 look = new Vec3(cam.forwardVector());

        float nearEps = 0.05f;

        double da = a.subtract(viewPos).dot(look);
        double db = b.subtract(viewPos).dot(look);

        if (da < nearEps && db < nearEps)
            return;

        if (da < nearEps)
            a = a.add(b.subtract(a).scale((nearEps - da) / (db - da)));
        else if (db < nearEps)
            b = b.add(a.subtract(b).scale((nearEps - db) / (da - db)));

        ImVec2 size = ImGui.getIO().getDisplaySize();
        Vec3 aScreen = mc.gameRenderer.projectPointToScreen(a);
        Vec3 bScreen = mc.gameRenderer.projectPointToScreen(b);

        dl.addLine(
                (float) ((aScreen.x * 0.5 + 0.5) * size.x), (float) ((1.0 - (aScreen.y * 0.5 + 0.5)) * size.y),
                (float) ((bScreen.x * 0.5 + 0.5) * size.x), (float) ((1.0 - (bScreen.y * 0.5 + 0.5)) * size.y),
                color, thickness
        );
    }

    public static void drawBlockOutline(BlockPos pos, int color) {
        drawBoundingBox(new AABB(
                pos.getX(),
                pos.getY(),
                pos.getZ(),
                pos.getX() + 1,
                pos.getY() + 1,
                pos.getZ() + 1
        ), color);
    }

    public static void drawCubeOutline(Vec3 pos, float halfSize, int color) {
        drawBoundingBox(new AABB(
                pos.x() - halfSize,
                pos.y() - halfSize,
                pos.z() - halfSize,
                pos.x() + halfSize,
                pos.y() + halfSize,
                pos.z() + halfSize
        ), color);
    }

    public static void resetGizmos() {
        isUsingAnyGizmos = false;
        gizmoID = 0;
    }

    @Nullable
    public static Matrix4f drawRXRYTGizmos(float[] view, float[] proj, float[] model) {
        ImGuizmo.setID(gizmoID++);
        ImGuizmo.manipulate(view, proj, Operation.TRANSLATE | Operation.ROTATE_Y, Mode.WORLD, model);
        boolean usedA = ImGuizmo.isUsing();
        isUsingAnyGizmos |= usedA;

        ImGuizmo.setID(gizmoID++);
        ImGuizmo.manipulate(view, proj, Operation.ROTATE_X, Mode.LOCAL, model);
        boolean usedB = ImGuizmo.isUsing();
        isUsingAnyGizmos |= usedB;

        if (usedA || usedB)
            return new Matrix4f().set(model);
        else
            return null;
    }

    @Nullable
    public static Matrix4f drawRXRYGizmos(float[] view, float[] proj, float[] model) {
        ImGuizmo.setID(gizmoID++);
        ImGuizmo.manipulate(view, proj, Operation.ROTATE_X, Mode.LOCAL, model);
        boolean usedX = ImGuizmo.isUsing();
        isUsingAnyGizmos |= usedX;

        ImGuizmo.setID(gizmoID++);
        ImGuizmo.manipulate(view, proj, Operation.ROTATE_Y, Mode.WORLD, model);
        boolean usedY = ImGuizmo.isUsing();
        isUsingAnyGizmos |= usedY;

        if (usedX || usedY)
            return new Matrix4f().set(model);
        else
            return null;
    }

    @Nullable
    public static Matrix4f drawRXRYRZGizmos(float[] view, float[] proj, float[] model) {
        ImGuizmo.setID(gizmoID++);
        ImGuizmo.manipulate(view, proj, Operation.ROTATE_X | Operation.ROTATE_Y | Operation.ROTATE_Z, Mode.LOCAL, model);
        boolean used = ImGuizmo.isUsing();
        isUsingAnyGizmos |= used;

        if (used)
            return new Matrix4f().set(model);
        else
            return null;
    }

    @Nullable
    public static Matrix4f drawTGizmo(float[] view, float[] proj, float[] model) {
        ImGuizmo.setID(gizmoID++);
        ImGuizmo.manipulate(view, proj, Operation.TRANSLATE, Mode.WORLD, model);
        boolean used = ImGuizmo.isUsing();
        isUsingAnyGizmos |= used;

        if (used)
            return new Matrix4f().set(model);
        else
            return null;
    }

    public static void drawTexture(ImGuiTextureProvider tex, float width, float height, ImVec2 availableSpace) {
        if (availableSpace.x <= 1 || availableSpace.y <= 1)
            return;

        float scale = Math.min(availableSpace.x / width, availableSpace.y / height);
        float w = width * scale;
        float h = height * scale;

        ImGui.setCursorPos(
                ImGui.getCursorPosX() + (availableSpace.x - w) * 0.5f,
                ImGui.getCursorPosY() + (availableSpace.y - h) * 0.5f
        );

        ImGuiMC.image(tex, w, h, 0, 1, 1, 0);
    }

    public static Vec3 getTranslation(Matrix4f model, Vec3 camPos) {
        Vector3f t = model.getColumn(3, new Vector3f());
        return new Vec3(t).add(camPos);
    }

    public static Rotation2D get2DRotation(Matrix4f model) {
        Vector3f f = model.getColumn(2, new Vector3f()).negate().normalize();
        float yaw = (float) Mth.atan2(-f.x, f.z);
        float pitch = (float) Math.asin(Math.clamp(-f.y, -1, 1));
        return Rotation2D.fromRad(yaw, pitch);
    }

    public static @Nullable UUID drawDummySelectCombo(Map<UUID, DummyData> allDummies, @Nullable UUID selectedDummy) {
        UUID selected = null;
        String comboDefault = "Set controlled dummy...";
        if (selectedDummy != null)
            comboDefault = allDummies.get(selectedDummy).name;

        if (ImGui.beginCombo("Dummy##combo", comboDefault)) {
            boolean anyDrawn = false;
            for (DummyData dummy : allDummies.values()) {
                if (!dummy.isPlayer()) continue;

                anyDrawn = true;
                if (ImGui.selectable(dummy.name))
                    selected = dummy.uuid;
            }

            if (!anyDrawn)
                ImGui.textDisabled("There are no player dummies in this scene");

            ImGui.endCombo();
        }

        return selected;
    }
}
