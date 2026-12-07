package com.example.jjk;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class AbilityUtil {
    /** false = способности не ломают блоки. */
    public static final boolean BREAK_BLOCKS = true;

    private AbilityUtil() {}

    public static Vec3 rayPoint(ServerPlayer p, double range) {
        return p.pick(range, 1.0F, false).getLocation();
    }

    public static LivingEntity targetEntity(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        AABB box = p.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0);
        EntityHitResult r = ProjectileUtil.getEntityHitResult(p, eye, end, box,
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && e.isPickable(),
                range * range);
        return r == null ? null : (LivingEntity) r.getEntity();
    }

    public static Vec3 aimPoint(ServerPlayer p, double range) {
        LivingEntity t = targetEntity(p, range);
        return t != null ? t.getBoundingBox().getCenter() : rayPoint(p, range);
    }

    public static List<LivingEntity> around(ServerLevel lvl, Vec3 c, double r, Entity exclude) {
        return lvl.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r),
                e -> e != exclude && e.isAlive() && e.distanceToSqr(c) <= r * r);
    }

    public static void damage(LivingEntity target, ServerPlayer src, float amount) {
        target.invulnerableTime = 0;
        target.hurt(src.damageSources().playerAttack(src), amount);
    }

    public static void particles(ServerLevel lvl, ParticleOptions type, Vec3 pos, int count, double spread, double speed) {
        lvl.sendParticles(type, pos.x, pos.y, pos.z, count, spread, spread, spread, speed);
    }

    public static void sound(ServerLevel lvl, Vec3 pos, SoundEvent s, float pitch) {
        lvl.playSound(null, pos.x, pos.y, pos.z, s, SoundSource.PLAYERS, 1.0F, pitch);
    }

    /** maxHardness: 3 ~ руды, 50 ~ обсидиан, MAX ~ всё кроме бедрока. */
    public static void breakBlocks(ServerLevel lvl, Vec3 c, double r, float maxHardness, boolean drop, Entity who) {
        if (!BREAK_BLOCKS) return;
        int ri = (int) Math.ceil(r);
        BlockPos base = BlockPos.containing(c);
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-ri, -ri, -ri), base.offset(ri, ri, ri))) {
            if (pos.distToCenterSqr(c.x, c.y, c.z) > r * r) continue;
            BlockState s = lvl.getBlockState(pos);
            if (s.isAir()) continue;
            float h = s.getDestroySpeed(lvl, pos);
            if (h < 0 || h > maxHardness) continue;
            lvl.destroyBlock(pos.immutable(), drop, who);
        }
    }
}
