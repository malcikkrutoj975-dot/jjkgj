package com.example.jjk;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Какая техника сейчас у игрока, перезарядки и состояние Бесконечности. Энергии нет - она бесконечная. */
public final class Techniques {
    public enum Technique { NONE, GOJO, SUKUNA }

    @FunctionalInterface
    public interface AbilityFn {
        boolean use(ServerLevel level, ServerPlayer player);
    }

    public record Slot(String key, int cooldown, AbilityFn fn) {}

    public static final Slot[] GOJO = {
            new Slot("ability.jjk.gojo.1", 50, Abilities::blue),
            new Slot("ability.jjk.gojo.2", 50, Abilities::red),
            new Slot("ability.jjk.gojo.3", 200, Abilities::purple),
            new Slot("ability.jjk.gojo.4", 10, Abilities::infinity),
            new Slot("ability.jjk.gojo.5", 20, Abilities::blink),
            new Slot("ability.jjk.gojo.6", 1200, Abilities::unlimitedVoid),
            new Slot("ability.jjk.gojo.7", 100, Abilities::sixEyes),
            new Slot("ability.jjk.gojo.8", 60, Abilities::reverse),
    };

    public static final Slot[] SUKUNA = {
            new Slot("ability.jjk.sukuna.1", 10, Abilities::dismantle),
            new Slot("ability.jjk.sukuna.2", 40, Abilities::cleave),
            new Slot("ability.jjk.sukuna.3", 50, Abilities::fireArrow),
            new Slot("ability.jjk.sukuna.4", 300, Abilities::fireRain),
            new Slot("ability.jjk.sukuna.5", 400, Abilities::worldSlash),
            new Slot("ability.jjk.sukuna.6", 1200, Abilities::malevolentShrine),
            new Slot("ability.jjk.sukuna.7", 600, Abilities::cursedPower),
            new Slot("ability.jjk.sukuna.8", 60, Abilities::reverse),
    };

    private static final class State {
        Technique tech = Technique.NONE;
        boolean infinity;
        final long[] cd = new long[16];
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private static State st(ServerPlayer p) {
        return STATES.computeIfAbsent(p.getUUID(), k -> new State());
    }

    public static Slot[] slotsOf(Technique t) {
        return switch (t) {
            case GOJO -> GOJO;
            case SUKUNA -> SUKUNA;
            default -> null;
        };
    }

    public static Technique get(ServerPlayer p) { return st(p).tech; }

    public static void set(ServerPlayer p, Technique t) {
        State s = st(p);
        s.tech = t;
        s.infinity = false;
    }

    public static boolean isInfinity(ServerPlayer p) { return st(p).infinity; }
    public static void setInfinity(ServerPlayer p, boolean on) { st(p).infinity = on; }

    public static void onRespawn(ServerPlayer p) {
        State s = st(p);
        s.infinity = false;
        java.util.Arrays.fill(s.cd, 0L);
    }

    /** Нажата клавиша способности. */
    public static void useSlot(ServerPlayer p, int slot) {
        if (slot < 0 || slot > 7 || !p.isAlive()) return;
        State s = st(p);
        Slot[] slots = slotsOf(s.tech);
        if (slots == null) {
            p.displayClientMessage(Component.translatable("msg.jjk.no_technique"), true);
            return;
        }
        ServerLevel lvl = (ServerLevel) p.level();
        long now = lvl.getGameTime();
        int idx = slot + (s.tech == Technique.SUKUNA ? 8 : 0);
        if (now < s.cd[idx]) {
            String sec = String.format("%.1f", (s.cd[idx] - now) / 20.0);
            p.displayClientMessage(Component.translatable("msg.jjk.cooldown", sec), true);
            return;
        }
        Slot sl = slots[slot];
        p.displayClientMessage(Component.translatable(sl.key()), true);
        if (sl.fn().use(lvl, p)) {
            s.cd[idx] = now + sl.cooldown();
        }
    }

    private Techniques() {}
}
