package teddy.director.client.utils;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import java.util.ArrayList;
import java.util.List;

public class Scheduler {
    private static final List<Task> tasks = new ArrayList<>();

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(_ -> {
            List<Runnable> due = new ArrayList<>();
            tasks.removeIf(task -> {
                if (--task.ticksLeft > 0) return false;
                due.add(task.runAfter);
                return true;
            });

            due.forEach(Runnable::run);
        });
    }

    public static void schedule(int ticks, Runnable action) {
        if (ticks == 0) {
            action.run();
            return;
        }

        tasks.add(new Task(ticks, action));
    }

    public static void scheduleSeconds(int seconds, Runnable action) {
        schedule(20 * seconds, action);
    }

    private static class Task {
        private int ticksLeft;
        private final Runnable runAfter;

        Task(int ticksLeft, Runnable runAfter) {
            this.ticksLeft = ticksLeft;
            this.runAfter = runAfter;
        }
    }
}
