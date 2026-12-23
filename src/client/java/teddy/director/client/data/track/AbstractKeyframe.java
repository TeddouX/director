package teddy.director.client.data.track;

import imgui.ImGui;
import imgui.type.ImBoolean;

public abstract class AbstractKeyframe {
    private transient AbstractTrack<?> track;
    public transient ImBoolean windowOpen = new ImBoolean(true);

    public long ms = 0;

    public AbstractKeyframe() {}

    public AbstractKeyframe(long ms, AbstractTrack<?> parent) {
        this.ms = ms;
        this.track = parent;
    }

    protected abstract void drawImGuiWindowContents();

    public void openImGuiWindow() {
        this.windowOpen.set(true);
    }

    public void setParentTrack(AbstractTrack<?> track) {
        this.track = track;
    }

    public final AbstractTrack<?> getParentTrack() {
        return track;
    }

    public final void drawImGuiWindow() {
        if (!windowOpen.get())
            return;

        if (ImGui.begin("Keyframe", windowOpen)) {
            ImGui.text("Editing keyframe");

            ImGui.separator();

            long[] ptr = new long[]{ms};
            ImGui.dragScalar("Millisecond", ptr, 20, 0, Integer.MAX_VALUE);

            if (ptr[0] != this.ms)
                track.moveKeyframe(this.ms, ptr[0]);

            drawImGuiWindowContents();
        }

        ImGui.end();
    }

    public void updateInputs() {}

    public long getDurationMs() {
        return 0;
    }

    public boolean snapToTicks() { return false; }

    public int getStartingTick() {
        return (int)(ms / AbstractTrack.MS_PER_TICK);
    }

    public long getEndMs() {
        long duration = getDurationMs();
        if (duration <= 0) return -1;
        return ms + duration;
    }
}
