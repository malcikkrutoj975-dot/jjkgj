package com.example.jjk;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** Все способности. Энергии нет: ограничивает только перезарядка (см. Techniques). */
public final class Abilities {
    private Abilities() {}

    /** Точка перед руками игрока. */
    private static Vec3 hand(ServerPlayer p, double dist) {
        return p.getEyePosition().add(p.getLookAngle().scale(dist)).add(0, -0.25, 0);
    }

    // ============================ ГОДЖО ============================

    /** 1. Синий (Ао): вихрь с орбитами, который затягивает врагов. */
    public static boolean blue(ServerLevel lvl, ServerPlayer p) {
        Vec3 c = AbilityUtil.aimPoint(p, 14);
        AbilityUtil.sound(lvl, c, SoundEvents.BEACON_ACTIVATE, 1.6F);
        Fx.flash(lvl, c);
        Fx.ring(lvl, c.add(0, 0.1, 0), 3, ModParticles.BLUE, 24);
        Fx.shake(lvl, c, 30, 0.3F, 10);
        final Vec3[] axes = {new Vec3(1, 0.2, 0), new Vec3(0, 1, 0.3), new Vec3(0.3, 0.4, 1)};
        for (int t = 0; t < 40; t++) {
            final int tt = t;
            Tasks.later(t, () -> {
                RandomSource r = lvl.random;
                for (int k = 0; k < 3; k++) Fx.orbit(lvl, c, axes[k], 2.4 - k * 0.3, tt * 0.5 + k * 2.1, 6, Fx.BLUE);
                Fx.orb(lvl, c, 0.4, Fx.BLUE);
                for (int i = 0; i < 4; i++) {
                    Vec3 s = c.add(Fx.randomUnit(r).scale(4.0));
                    Vec3 v = c.subtract(s).scale(0.1);
                    lvl.sendParticles(ModParticles.BLUE, s.x, s.y, s.z, 0, v.x, v.y, v.z, 1);
                }
                if (tt % 6 == 0) Fx.arc(lvl, c, c.add(Fx.randomUnit(r).scale(3.2)), Fx.BLUE, 0.4, 1);
                if (tt % 2 == 0) {
                    for (LivingEntity e : AbilityUtil.around(lvl, c, 9, p)) {
                        Vec3 pull = c.subtract(e.getBoundingBox().getCenter()).scale(0.18);
                        if (pull.length() > 1.2) pull = pull.normalize().scale(1.2);
                        e.setDeltaMovement(pull);
                        e.hurtMarked = true;
                        if (tt % 10 == 0) AbilityUtil.damage(e, p, 3);
                    }
                }
            });
        }
        Tasks.later(40, () -> {
            Fx.flash(lvl, c);
            Fx.ring(lvl, c.add(0, 0.1, 0), 4, ModParticles.BLUE, 30);
        });
        return true;
    }

    /** 2. Красный (Аку): зарядка шара, полёт и взрыв красной паутины. */
    public static boolean red(ServerLevel lvl, ServerPlayer p) {
        AbilityUtil.sound(lvl, p.position(), SoundEvents.FIRECHARGE_USE, 0.5F);
        for (int t = 0; t < 8; t++) {
            final int tt = t;
            Tasks.later(t, () -> {
                if (!p.isAlive()) return;
                Vec3 h = hand(p, 1.6);
                Fx.orb(lvl, h, 0.15 + tt * 0.04, Fx.RED);
                Fx.orbit(lvl, h, p.getLookAngle(), 0.5 + (8 - tt) * 0.1, tt * 0.8, 5, Fx.RED);
            });
        }
        Tasks.later(8, () -> {
            if (!p.isAlive()) return;
            Fx.shoot(lvl, p, hand(p, 1.6), p.getLookAngle(), 2.2, 45, Fx.RED, (pos, hit) -> redBurst(lvl, p, pos));
        });
        return true;
    }

    private static void redBurst(ServerLevel lvl, ServerPlayer p, Vec3 c) {
        AbilityUtil.sound(lvl, c, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.8F);
        Fx.flash(lvl, c);
        Fx.shake(lvl, c, 40, 1.3F, 14);
        Fx.web(lvl, c, 12, 5, 11, Fx.RED, 0.9, 2);
        Fx.pillar(lvl, c, 14, Fx.RED);
        Fx.ring(lvl, c, 2.5, ModParticles.ORANGE, 24);
        Fx.ring(lvl, c, 5, ModParticles.RED, 40);
        Tasks.later(3, () -> Fx.ring(lvl, c, 8, ModParticles.RED, 56));
        AbilityUtil.particles(lvl, ParticleTypes.EXPLOSION_EMITTER, c, 1, 0, 0);
        AbilityUtil.breakBlocks(lvl, c, 3.5, 3F, false, p);
        for (LivingEntity e : AbilityUtil.around(lvl, c, 8, p)) {
            Vec3 push = e.getBoundingBox().getCenter().subtract(c).normalize().scale(2.5);
            e.setDeltaMovement(push.x, 0.7, push.z);
            e.hurtMarked = true;
            AbilityUtil.damage(e, p, 14);
        }
    }

    /** 3. Фиолетовый (Мурасаки): синий и красный шары сливаются, затем луч-спираль. */
    public static boolean purple(ServerLevel lvl, ServerPlayer p) {
        AbilityUtil.sound(lvl, p.position(), SoundEvents.BEACON_POWER_SELECT, 1.2F);
        for (int t = 0; t < 24; t++) {
            final int tt = t;
            Tasks.later(t, () -> {
                if (!p.isAlive()) return;
                Vec3 look = p.getLookAngle();
                Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize();
                Vec3 h = hand(p, 2.4);
                double d = 1.7 * (1.0 - tt / 23.0);
                Vec3 bp = h.add(right.scale(d));
                Vec3 rp = h.subtract(right.scale(d));
                Fx.orb(lvl, bp, 0.3, Fx.BLUE);
                Fx.orb(lvl, rp, 0.3, Fx.RED);
                Fx.orbit(lvl, bp, look, 0.5, tt * 0.7, 4, Fx.BLUE);
                Fx.orbit(lvl, rp, look, 0.5, -tt * 0.7, 4, Fx.RED);
                if (tt >= 12) Fx.arc(lvl, bp, rp, Fx.PINK, 0.15, 0);
                if (tt >= 16) {
                    Fx.orb(lvl, h, 0.2 + (tt - 16) * 0.07, Fx.PINK);
                    Fx.orbit(lvl, h, look, 0.6 + (tt - 16) * 0.08, tt * 0.9, 6, Fx.PINK);
                }
                Fx.shake(lvl, h, 12, 0.12F + tt * 0.01F, 2);
            });
        }
        Tasks.later(24, () -> purpleBeam(lvl, p));
        return true;
    }

    private static void purpleBeam(ServerLevel lvl, ServerPlayer p) {
        if (!p.isAlive()) return;
        Vec3 eye = p.getEyePosition();
        Vec3 dir = p.getLookAngle();
        Vec3 origin = hand(p, 2.4);
        Vec3 end = eye.add(dir.scale(52));
        AbilityUtil.sound(lvl, eye, SoundEvents.WARDEN_SONIC_BOOM, 1F);
        Fx.flash(lvl, origin);
        Fx.ring(lvl, origin, 2, ModParticles.PINK, 24);
        Fx.shake(lvl, eye, 50, 1.6F, 18);
        Fx.arc(lvl, origin, end, Fx.WHITE, 0.0, 0);
        Fx.arc(lvl, origin, end, Fx.PINK, 0.5, 3);
        Fx.helix(lvl, origin, end, 1.3, 14, 0, Fx.PINK);
        Fx.helix(lvl, origin, end, 1.3, 14, Math.PI, Fx.BLUE);
        Fx.flash(lvl, end);
        Set<LivingEntity> hit = new HashSet<>();
        for (double d = 2; d <= 50; d += 1.5) {
            Vec3 pt = eye.add(dir.scale(d));
            AbilityUtil.breakBlocks(lvl, pt, 3, Float.MAX_VALUE, false, p);
            for (LivingEntity e : AbilityUtil.around(lvl, pt, 4, p)) {
                if (hit.add(e)) {
                    AbilityUtil.damage(e, p, 60);
                    e.setDeltaMovement(dir.x * 1.5, 0.5, dir.z * 1.5);
                    e.hurtMarked = true;
                }
            }
        }
    }

    /** 4. Бесконечность: переключатель (блок урона в Events). */
    public static boolean infinity(ServerLevel lvl, ServerPlayer p) {
        boolean on = !Techniques.isInfinity(p);
        Techniques.setInfinity(p, on);
        Vec3 body = p.position().add(0, 1, 0);
        if (on) {
            Fx.sphere(lvl, body, 1.4, 60, ModParticles.BLUE, ModParticles.BLUE_HALO);
            Fx.ring(lvl, p.position().add(0, 0.1, 0), 1.6, ModParticles.WHITE, 20);
            AbilityUtil.sound(lvl, p.position(), SoundEvents.BEACON_ACTIVATE, 1.8F);
        } else {
            Fx.ring(lvl, p.position().add(0, 0.1, 0), 1.2, ModParticles.BLUE, 16);
            AbilityUtil.sound(lvl, p.position(), SoundEvents.BEACON_DEACTIVATE, 1.8F);
        }
        p.displayClientMessage(Component.translatable(on ? "msg.jjk.infinity_on" : "msg.jjk.infinity_off"), true);
        return true;
    }

    /** 5. Рывок: молния от старта до финиша. */
    public static boolean blink(ServerLevel lvl, ServerPlayer p) {
        Vec3 from = p.position().add(0, 1, 0);
        Vec3 t = AbilityUtil.rayPoint(p, 25);
        Vec3 dest = t.subtract(p.getLookAngle().scale(1.0));
        Fx.arc(lvl, from, dest.add(0, 1, 0), Fx.BLUE, 0.3, 3);
        Fx.flash(lvl, from);
        p.connection.teleport(dest.x, dest.y, dest.z, p.getYRot(), p.getXRot());
        p.fallDistance = 0;
        Fx.flash(lvl, dest.add(0, 1, 0));
        Fx.web(lvl, dest.add(0, 1, 0), 5, 1.5, 3, Fx.BLUE, 0.3, 0);
        Fx.ring(lvl, dest.add(0, 0.1, 0), 1.5, ModParticles.BLUE, 20);
        AbilityUtil.sound(lvl, dest, SoundEvents.ENDERMAN_TELEPORT, 1.2F);
        return true;
    }

    /** 6. Бесконечная пустота: космос, звёзды, волны, враги замирают. */
    public static boolean unlimitedVoid(ServerLevel lvl, ServerPlayer p) {
        Vec3 c = p.position();
        Vec3 mid = c.add(0, 1.5, 0);
        AbilityUtil.sound(lvl, c, SoundEvents.END_PORTAL_SPAWN, 1F);
        Fx.flash(lvl, mid);
        Fx.shake(lvl, c, 40, 0.8F, 30);
        Fx.sphere(lvl, mid, 14, 220, ModParticles.BLUE, ModParticles.BLUE_HALO);
        Fx.sphere(lvl, mid, 14, 120, ModParticles.PINK, ModParticles.PINK_HALO);
        AbilityUtil.particles(lvl, ModParticles.WHITE, c.add(0, 3, 0), 250, 9, 0.01);
        for (int i = 1; i <= 8; i++) {
            final int rr = i * 2;
            Tasks.later(i * 2, () -> Fx.ring(lvl, c.add(0, 0.2, 0), rr, ModParticles.WHITE, rr * 8));
        }
        for (LivingEntity e : AbilityUtil.around(lvl, c, 16, p)) {
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 9));
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 4));
            e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 4));
            e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200, 0));
            if (e instanceof Mob m) m.setTarget(null);
        }
        return true;
    }

    /** 7. Шесть глаз. */
    public static boolean sixEyes(ServerLevel lvl, ServerPlayer p) {
        p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1200, 0));
        for (LivingEntity e : AbilityUtil.around(lvl, p.position(), 32, p)) {
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 600, 0));
        }
        Vec3 eyes = p.getEyePosition();
        Fx.orb(lvl, eyes, 0.3, Fx.BLUE);
        Fx.sphere(lvl, eyes, 0.9, 30, ModParticles.BLUE, ModParticles.BLUE_HALO);
        Fx.ring(lvl, p.position().add(0, 0.1, 0), 3, ModParticles.BLUE, 28);
        AbilityUtil.sound(lvl, p.position(), SoundEvents.ENCHANTMENT_TABLE_USE, 1.2F);
        return true;
    }

    // ============================ ОБЩЕЕ ============================

    /** Обратная проклятая техника: лечение с поднимающимися кольцами. */
    public static boolean reverse(ServerLevel lvl, ServerPlayer p) {
        p.heal(12F);
        p.clearFire();
        for (int i = 0; i < 8; i++) {
            final int ii = i;
            Tasks.later(i * 2, () -> {
                if (!p.isAlive()) return;
                Fx.ring(lvl, p.position().add(0, 0.2 + ii * 0.25, 0), 0.9, ModParticles.WHITE, 14);
            });
        }
        AbilityUtil.particles(lvl, ParticleTypes.HEART, p.position().add(0, 1.2, 0), 10, 0.5, 0.1);
        Fx.sphere(lvl, p.position().add(0, 1, 0), 0.9, 24, ModParticles.WHITE, ModParticles.WHITE_HALO);
        AbilityUtil.sound(lvl, p.position(), SoundEvents.PLAYER_LEVELUP, 1.5F);
        return true;
    }

    // ============================ СУКУНА ============================

    /** 1. Рассечение: веер красно-белых росчерков. */
    public static boolean dismantle(ServerLevel lvl, ServerPlayer p) {
        RandomSource r = lvl.random;
        Vec3 eye = p.getEyePosition();
        Vec3 dir = p.getLookAngle();
        Vec3 right = dir.cross(new Vec3(0, 1, 0)).normalize();
        AbilityUtil.sound(lvl, eye, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F);
        for (int i = 0; i < 6; i++) {
            Vec3 mid = eye.add(dir.scale(3 + i * 2.4));
            Vec3 tilt = right.scale(2.2 + r.nextDouble() * 1.2).add(0, (r.nextDouble() - 0.5) * 3, 0);
            Fx.arc(lvl, mid.subtract(tilt), mid.add(tilt), Fx.SLASH, 0.05, 0);
        }
        Fx.shake(lvl, eye, 20, 0.35F, 6);
        Set<LivingEntity> hit = new HashSet<>();
        for (double d = 1; d <= 16; d += 1.5) {
            Vec3 pt = eye.add(dir.scale(d));
            AbilityUtil.breakBlocks(lvl, pt, 1.6, 3F, true, p);
            for (LivingEntity e : AbilityUtil.around(lvl, pt, 2.5, p)) {
                if (hit.add(e)) AbilityUtil.damage(e, p, 16);
            }
        }
        return true;
    }

    /** 2. Разруб: крест по цели. */
    public static boolean cleave(ServerLevel lvl, ServerPlayer p) {
        LivingEntity t = AbilityUtil.targetEntity(p, 30);
        if (t == null) {
            p.displayClientMessage(Component.translatable("msg.jjk.no_target"), true);
            return false;
        }
        Vec3 c = t.getBoundingBox().getCenter();
        Fx.flash(lvl, c);
        Fx.arc(lvl, c.add(-1.8, 1.8, 0), c.add(1.8, -1.8, 0), Fx.SLASH, 0.05, 0);
        Fx.arc(lvl, c.add(1.8, 1.8, 0), c.add(-1.8, -1.8, 0), Fx.SLASH, 0.05, 0);
        Fx.arc(lvl, c.add(0, 2.2, 0), c.add(0, -2.2, 0), Fx.WHITE, 0.0, 0);
        Fx.ring(lvl, c, 1.5, ModParticles.RED, 20);
        AbilityUtil.sound(lvl, c, SoundEvents.PLAYER_ATTACK_CRIT, 0.6F);
        Fx.shake(lvl, c, 25, 0.7F, 8);
        AbilityUtil.damage(t, p, Math.max(16F, t.getMaxHealth() * 0.5F));
        return true;
    }

    private static void fireBurst(ServerLevel lvl, ServerPlayer p, Vec3 pos, double radius, float dmg, boolean big) {
        AbilityUtil.sound(lvl, pos, SoundEvents.LIGHTNING_BOLT_IMPACT, big ? 0.7F : 1.1F);
        Fx.flash(lvl, pos);
        Fx.ring(lvl, pos, radius, ModParticles.ORANGE, (int) (radius * 8));
        AbilityUtil.particles(lvl, ParticleTypes.FLAME, pos, big ? 150 : 50, radius * 0.5, 0.15);
        AbilityUtil.particles(lvl, ModParticles.ORANGE, pos, big ? 80 : 30, radius * 0.4, 0.1);
        if (big) {
            Fx.shake(lvl, pos, 40, 1.0F, 12);
            Fx.pillar(lvl, pos, 12, Fx.FIRE);
            Fx.web(lvl, pos, 8, 3, 7, Fx.FIRE, 0.7, 1);
            AbilityUtil.particles(lvl, ParticleTypes.EXPLOSION_EMITTER, pos, 1, 0, 0);
        }
        AbilityUtil.breakBlocks(lvl, pos, radius * 0.5, 3F, false, p);
        for (LivingEntity e : AbilityUtil.around(lvl, pos, radius, p)) {
            e.setRemainingFireTicks(100);
            AbilityUtil.damage(e, p, dmg);
        }
    }

    /** 3. Огненная стрела. */
    public static boolean fireArrow(ServerLevel lvl, ServerPlayer p) {
        AbilityUtil.sound(lvl, p.position(), SoundEvents.BLAZE_SHOOT, 0.6F);
        Vec3 start = hand(p, 1.4);
        Fx.flash(lvl, start);
        Fx.shoot(lvl, p, start, p.getLookAngle(), 2.5, 60, Fx.FIRE, (pos, hit) -> fireBurst(lvl, p, pos, 5, 25F, true));
        return true;
    }

    /** 4. Огненный дождь: серия огненных ударов с неба. */
    public static boolean fireRain(ServerLevel lvl, ServerPlayer p) {
        Vec3 c = AbilityUtil.aimPoint(p, 30);
        AbilityUtil.sound(lvl, p.position(), SoundEvents.BLAZE_SHOOT, 0.5F);
        Fx.shake(lvl, c, 40, 0.5F, 40);
        for (int i = 0; i < 14; i++) {
            Tasks.later(i * 3, () -> {
                RandomSource r = lvl.random;
                double x = c.x + (r.nextDouble() - 0.5) * 16;
                double z = c.z + (r.nextDouble() - 0.5) * 16;
                double y = lvl.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
                Vec3 pos = new Vec3(x, y + 0.2, z);
                Vec3 from = pos.add((r.nextDouble() - 0.5) * 6, 20, (r.nextDouble() - 0.5) * 6);
                Fx.arc(lvl, from, pos, Fx.FIRE, 0.4, 1);
                Tasks.later(2, () -> fireBurst(lvl, p, pos, 3.5, 12F, false));
            });
        }
        return true;
    }

    /** 5. Мировое рассечение: огромный разрез по линии взгляда. */
    public static boolean worldSlash(ServerLevel lvl, ServerPlayer p) {
        Vec3 eye = p.getEyePosition();
        Vec3 dir = p.getLookAngle();
        Vec3 right = dir.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 origin = hand(p, 1.2);
        Vec3 end = eye.add(dir.scale(72));
        AbilityUtil.sound(lvl, eye, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.5F);
        Fx.flash(lvl, origin);
        Fx.shake(lvl, eye, 60, 1.3F, 14);
        Fx.arc(lvl, origin, end, Fx.SLASH, 0.12, 0);
        Fx.arc(lvl, origin, end, Fx.WHITE, 0.0, 0);
        Fx.helix(lvl, origin, end, 0.7, 20, 0, Fx.SLASH);
        Fx.arc(lvl, origin.add(right.scale(-4)), origin.add(right.scale(4)), Fx.SLASH, 0.05, 0);
        Fx.flash(lvl, end);
        Set<LivingEntity> hit = new HashSet<>();
        for (double d = 1; d <= 70; d += 1.0) {
            Vec3 pt = eye.add(dir.scale(d));
            AbilityUtil.breakBlocks(lvl, pt, 1.3, 100F, false, p);
            for (LivingEntity e : AbilityUtil.around(lvl, pt, 2.2, p)) {
                if (hit.add(e)) AbilityUtil.damage(e, p, 50);
            }
        }
        return true;
    }

    /** 6. Злобная обитель (тикается в Events). */
    public static boolean malevolentShrine(ServerLevel lvl, ServerPlayer p) {
        Vec3 c = p.position();
        Events.addDomain(new Events.Domain(lvl, c, p.getUUID()));
        AbilityUtil.sound(lvl, c, SoundEvents.WITHER_SPAWN, 0.7F);
        Fx.flash(lvl, c.add(0, 1, 0));
        Fx.shake(lvl, c, 40, 0.8F, 30);
        Fx.web(lvl, c.add(0, 1, 0), 8, 4, 9, Fx.SLASH, 0.2, 0);
        for (int i = 1; i <= 6; i++) {
            final int rr = i * 3;
            Tasks.later(i * 3, () -> Fx.ring(lvl, c.add(0, 0.2, 0), rr, ModParticles.RED, rr * 7));
        }
        return true;
    }

    /** 7. Сила Короля проклятий: баффы и вращающаяся красная аура. */
    public static boolean cursedPower(ServerLevel lvl, ServerPlayer p) {
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1200, 1));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1200, 1));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1200, 1));
        Fx.flash(lvl, p.position().add(0, 1, 0));
        Fx.web(lvl, p.position().add(0, 1, 0), 8, 1.5, 3.5, Fx.RED, 0.4, 1);
        Fx.shake(lvl, p.position(), 20, 0.5F, 10);
        AbilityUtil.sound(lvl, p.position(), SoundEvents.RAVAGER_ROAR, 0.8F);
        for (int t = 0; t < 20; t++) {
            final int tt = t;
            Tasks.later(t, () -> {
                if (!p.isAlive()) return;
                Vec3 base = p.position();
                Fx.helix(lvl, base, base.add(0, 2.4, 0), 0.8, 2, tt * 0.5, Fx.RED);
                Fx.helix(lvl, base, base.add(0, 2.4, 0), 0.8, 2, tt * 0.5 + Math.PI, Fx.SLASH);
                AbilityUtil.particles(lvl, ParticleTypes.FLAME, base.add(0, 0.2, 0), 4, 0.5, 0.05);
            });
        }
        return true;
    }
}
