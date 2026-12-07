package com.example.jjk;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.BiConsumer;

/** Визуальные эффекты: разряды, ореолы (bloom), спирали, орбиты, вспышки, снаряды, тряска. */
public final class Fx {
    private Fx() {}

    /** Набор из трёх слоёв: цветное свечение, яркое ядро, большой мягкий ореол. */
    public record Pal(SimpleParticleType glow, SimpleParticleType core, SimpleParticleType halo) {}

    public static final Pal RED   = new Pal(ModParticles.RED,    ModParticles.ORANGE, ModParticles.RED_HALO);
    public static final Pal SLASH = new Pal(ModParticles.RED,    ModParticles.WHITE,  ModParticles.RED_HALO);
    public static final Pal PINK  = new Pal(ModParticles.PINK,   ModParticles.WHITE,  ModParticles.PINK_HALO);
    public static final Pal BLUE  = new Pal(ModParticles.BLUE,   ModParticles.WHITE,  ModParticles.BLUE_HALO);
    public static final Pal FIRE  = new Pal(ModParticles.ORANGE, ModParticles.WHITE,  ModParticles.ORANGE_HALO);
    public static final Pal WHITE = new Pal(ModParticles.WHITE,  ModParticles.WHITE,  ModParticles.WHITE_HALO);

    public static Vec3 randomUnit(RandomSource r) {
        Vec3 v = new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian());
        return v.lengthSqr() < 1.0E-6 ? new Vec3(0, 1, 0) : v.normalize();
    }

    public static void dot(ServerLevel lvl, SimpleParticleType t, Vec3 p) {
        lvl.sendParticles(t, p.x, p.y, p.z, 0, 0, 0, 0, 0);
    }

    /** Искра, разлетающаяся в случайную сторону. */
    public static void spark(ServerLevel lvl, Vec3 p, double speed) {
        Vec3 v = randomUnit(lvl.random).scale(speed);
        lvl.sendParticles(ModParticles.WHITE, p.x, p.y, p.z, 0, v.x, v.y, v.z, 1);
    }

    /** Огромная белая вспышка. */
    public static void flash(ServerLevel lvl, Vec3 c) {
        dot(lvl, ModParticles.FLASH, c);
        dot(lvl, ModParticles.WHITE_HALO, c);
        for (int i = 0; i < 10; i++) spark(lvl, c, 0.35);
    }

    private static Vec3[] basis(Vec3 dir) {
        Vec3 up = Math.abs(dir.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 u = dir.cross(up).normalize();
        Vec3 v = dir.cross(u);
        return new Vec3[]{u, v};
    }

    /** Зазубренный разряд от a до b: свечение + ядро + ореол + искры + ответвления. */
    public static void arc(ServerLevel lvl, Vec3 a, Vec3 b, Pal pal, double jitter, int branches) {
        RandomSource r = lvl.random;
        Vec3 d = b.subtract(a);
        double len = d.length();
        if (len < 0.1) return;
        Vec3 dir = d.scale(1.0 / len);
        Vec3[] uv = basis(dir);
        Vec3 u = uv[0], v = uv[1];
        int n = Math.max(3, (int) len);
        Vec3[] pts = new Vec3[n + 1];
        for (int i = 0; i <= n; i++) {
            double j = (i == 0 || i == n) ? 0 : jitter;
            pts[i] = a.add(d.scale((double) i / n))
                    .add(u.scale((r.nextDouble() - 0.5) * 2 * j))
                    .add(v.scale((r.nextDouble() - 0.5) * 2 * j));
        }
        double step = len > 20 ? 0.5 : 0.3;
        int idx = 0;
        for (int i = 0; i < n; i++) {
            Vec3 s = pts[i];
            Vec3 seg = pts[i + 1].subtract(s);
            int steps = Math.max(1, (int) (seg.length() / step));
            for (int k = 0; k <= steps; k++, idx++) {
                Vec3 pt = s.add(seg.scale((double) k / steps));
                dot(lvl, pal.glow(), pt);
                if (idx % 2 == 0) dot(lvl, pal.core(), pt);
                if (idx % 3 == 0) dot(lvl, pal.halo(), pt);
                if (r.nextInt(14) == 0) spark(lvl, pt, 0.25);
            }
        }
        for (int k = 0; k < branches; k++) {
            Vec3 from = pts[1 + r.nextInt(Math.max(1, n - 1))];
            Vec3 bd = dir.add(u.scale((r.nextDouble() - 0.5) * 1.6)).add(v.scale((r.nextDouble() - 0.5) * 1.6)).normalize();
            arc(lvl, from, from.add(bd.scale(len * 0.35)), pal, jitter * 0.6, 0);
        }
    }

    /** Паутина разрядов во все стороны. */
    public static void web(ServerLevel lvl, Vec3 c, int arcs, double minLen, double maxLen, Pal pal,
                           double jitter, int branches) {
        RandomSource r = lvl.random;
        for (int i = 0; i < arcs; i++) {
            arc(lvl, c, c.add(randomUnit(r).scale(minLen + r.nextDouble() * (maxLen - minLen))), pal, jitter, branches);
        }
    }

    /** Вертикальный столб разряда вверх. */
    public static void pillar(ServerLevel lvl, Vec3 base, double height, Pal pal) {
        arc(lvl, base, base.add(0, height, 0), pal, 0.25, 2);
    }

    /** Расширяющееся горизонтальное кольцо. */
    public static void ring(ServerLevel lvl, Vec3 c, double radius, SimpleParticleType t, int n) {
        for (int i = 0; i < n; i++) {
            double a = 2 * Math.PI * i / n;
            double ox = Math.cos(a), oz = Math.sin(a);
            lvl.sendParticles(t, c.x + ox * radius, c.y, c.z + oz * radius, 0, ox * 0.3, 0.02, oz * 0.3, 1);
        }
    }

    /** Оболочка-сфера из точек (с ореолом). */
    public static void sphere(ServerLevel lvl, Vec3 c, double radius, int n, SimpleParticleType glow, SimpleParticleType halo) {
        for (int i = 0; i < n; i++) {
            Vec3 pt = c.add(randomUnit(lvl.random).scale(radius));
            dot(lvl, glow, pt);
            if (i % 2 == 0) dot(lvl, halo, pt);
        }
    }

    /** Светящийся шар. */
    public static void orb(ServerLevel lvl, Vec3 c, double radius, Pal pal) {
        dot(lvl, pal.halo(), c);
        dot(lvl, pal.halo(), c);
        dot(lvl, pal.core(), c);
        for (int i = 0; i < 4; i++) dot(lvl, pal.glow(), c.add(randomUnit(lvl.random).scale(radius * lvl.random.nextDouble())));
    }

    /** Точки, летящие по кругу вокруг c (кольцо орбиты). */
    public static void orbit(ServerLevel lvl, Vec3 c, Vec3 axis, double radius, double angle, int count, Pal pal) {
        Vec3[] uv = basis(axis.normalize());
        for (int i = 0; i < count; i++) {
            double a = angle + i * 2 * Math.PI / count;
            Vec3 pt = c.add(uv[0].scale(Math.cos(a) * radius)).add(uv[1].scale(Math.sin(a) * radius));
            dot(lvl, pal.glow(), pt);
            if (i % 2 == 0) dot(lvl, pal.halo(), pt);
        }
    }

    /** Спираль вокруг оси from -> to. */
    public static void helix(ServerLevel lvl, Vec3 from, Vec3 to, double radius, double turns, double phase, Pal pal) {
        Vec3 d = to.subtract(from);
        double len = d.length();
        if (len < 0.1) return;
        Vec3[] uv = basis(d.scale(1.0 / len));
        int n = Math.max(4, (int) (len * 3));
        for (int i = 0; i <= n; i++) {
            double t = (double) i / n;
            double a = phase + turns * 2 * Math.PI * t;
            Vec3 pt = from.add(d.scale(t)).add(uv[0].scale(Math.cos(a) * radius)).add(uv[1].scale(Math.sin(a) * radius));
            dot(lvl, pal.glow(), pt);
            if (i % 2 == 0) dot(lvl, pal.core(), pt);
            if (i % 4 == 0) dot(lvl, pal.halo(), pt);
        }
    }

    public static void shake(ServerLevel lvl, Vec3 pos, double range, float intensity, int ticks) {
        ShakePayload pl = new ShakePayload(intensity, ticks);
        for (ServerPlayer sp : lvl.players()) {
            if (sp.distanceToSqr(pos) <= range * range) ServerPlayNetworking.send(sp, pl);
        }
    }

    /** Летящий шар со спиральным следом. onHit(позиция, цель или null). */
    public static void shoot(ServerLevel lvl, ServerPlayer owner, Vec3 start, Vec3 dir, double speed, double maxDist,
                             Pal pal, BiConsumer<Vec3, LivingEntity> onHit) {
        new Shot(lvl, owner, start, dir, speed, maxDist, pal, onHit).run();
    }

    private static final class Shot implements Runnable {
        final ServerLevel lvl;
        final ServerPlayer owner;
        Vec3 pos;
        final Vec3 dir;
        final Vec3 u, v;
        final double speed;
        double left;
        double spin;
        final Pal pal;
        final BiConsumer<Vec3, LivingEntity> onHit;

        Shot(ServerLevel lvl, ServerPlayer owner, Vec3 start, Vec3 dir, double speed, double maxDist,
             Pal pal, BiConsumer<Vec3, LivingEntity> onHit) {
            this.lvl = lvl; this.owner = owner; this.pos = start; this.dir = dir.normalize();
            Vec3[] uv = basis(this.dir);
            this.u = uv[0]; this.v = uv[1];
            this.speed = speed; this.left = maxDist; this.pal = pal; this.onHit = onHit;
        }

        @Override
        public void run() {
            double stepLen = 0.5;
            int n = Math.max(1, (int) (speed / stepLen));
            for (int i = 0; i < n; i++) {
                Vec3 next = pos.add(dir.scale(stepLen));
                BlockHitResult bh = lvl.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
                if (bh.getType() != HitResult.Type.MISS) {
                    onHit.accept(bh.getLocation().subtract(dir.scale(0.5)), null);
                    return;
                }
                pos = next;
                left -= stepLen;
                spin += 0.7;
                Vec3 s1 = pos.add(u.scale(Math.cos(spin) * 0.45)).add(v.scale(Math.sin(spin) * 0.45));
                Vec3 s2 = pos.add(u.scale(-Math.cos(spin) * 0.45)).add(v.scale(-Math.sin(spin) * 0.45));
                dot(lvl, pal.glow(), s1);
                dot(lvl, pal.glow(), s2);
                dot(lvl, pal.halo(), pos);
                dot(lvl, pal.core(), pos);
                if (lvl.random.nextInt(3) == 0) spark(lvl, pos, 0.2);
                List<LivingEntity> es = AbilityUtil.around(lvl, pos, 1.3, owner);
                if (!es.isEmpty()) {
                    onHit.accept(pos, es.get(0));
                    return;
                }
                if (left <= 0) {
                    onHit.accept(pos, null);
                    return;
                }
            }
            Tasks.later(1, this);
        }
    }
}
