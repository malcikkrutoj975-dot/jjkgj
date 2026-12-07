package com.example.jjk;

import java.util.ArrayList;
import java.util.List;

/** Мини-планировщик: выполнить что-то через N тиков сервера. */
public final class Tasks {
    private static final class Entry {
        int delay;
        final Runnable run;
        Entry(int delay, Runnable run) { this.delay = delay; this.run = run; }
    }

    private static final List<Entry> LIST = new ArrayList<>();

    public static void later(int ticks, Runnable r) {
        LIST.add(new Entry(ticks, r));
    }

    public static void tick() {
        if (LIST.isEmpty()) return;
        for (Entry e : new ArrayList<>(LIST)) {
            if (--e.delay <= 0) {
                LIST.remove(e);
                e.run.run();
            }
        }
    }

    private Tasks() {}
}
