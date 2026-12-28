package teddy.director.client.rendering;

import net.minecraft.util.Mth;

public class Rotation2D {
    private float yawRad = 0f;
    private float pitchRad = 0f;

    public Rotation2D() {}

    private Rotation2D(float yaw, float pitch) {
        this.yawRad = yaw;
        this.pitchRad = pitch;
    }

    public static Rotation2D fromDeg(float yaw, float pitch) {
        return new Rotation2D(yaw * Mth.DEG_TO_RAD, pitch * Mth.DEG_TO_RAD);
    }

    public static Rotation2D fromRad(float yaw, float pitch) {
        return new Rotation2D(yaw, pitch);
    }

    public static Rotation2D zero() {
        return fromRad(0, 0);
    }

    public static Rotation2D lerpDeg(double t, Rotation2D a, Rotation2D b) {
        return Rotation2D.fromDeg(
                (float) Mth.lerp(t, a.getYawDeg(), b.getYawDeg()),
                (float) Mth.lerp(t, a.getPitchDeg(), b.getPitchDeg())
        );
    }

    public void set(Rotation2D other) {
        yawRad = other.yawRad;
        pitchRad = other.pitchRad;
    }

    public void setYawClampedRad(float v) {
        yawRad = Mth.clamp(v, -Mth.PI, Mth.PI);
    }

    public void setPitchClampedRad(float v) {
        pitchRad = Mth.clamp(v, -Mth.PI/2, Mth.PI/2);
    }

    public void setYawClampedDeg(float v) {
        setYawClampedRad(v * Mth.DEG_TO_RAD);
    }

    public void setPitchClampedDeg(float v) {
        setPitchClampedRad(v * Mth.DEG_TO_RAD);
    }

    public void setYawRad(float v) {
        yawRad = v;
    }

    public void setPitchRad(float v) {
        pitchRad = v;
    }

    public void setYawDeg(float v) {
        yawRad = v * Mth.DEG_TO_RAD;
    }

    public void setPitchDeg(float v) {
        pitchRad = v * Mth.DEG_TO_RAD;
    }

    public float getYawRad() {
        return yawRad;
    }

    public float getPitchRad() {
        return pitchRad;
    }

    public float getYawDeg() {
        return yawRad * Mth.RAD_TO_DEG;
    }

    public float getPitchDeg() {
        return pitchRad * Mth.RAD_TO_DEG;
    }

    @Override
    public String toString() {
        return "Rotation2D(yaw = %.3f rad (%.3f°); pitch = %.3f rad (%.3f°))".formatted(
                getYawRad(), getYawDeg(),
                getPitchRad(), getPitchDeg()
        );
    }
}
