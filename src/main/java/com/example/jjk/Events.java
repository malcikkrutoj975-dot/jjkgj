package com.example.jjk;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

public final class Events {
    private Events() {}

    // ---------- Расширение территории Сукуны ----------
    public static class Domain {
        final ServerLevel level;
        final Vec3 center;
        final UUID owner;
        int ticks = 200;
        final double radius = 18;

        public Domain(ServerLevel level, Vec3 center, UUID owner) {
            this.level = level;
            this.center = center;
            this.owner = owner;
        }

        void tick() {
            RandomSource r = level.random;
            if (ticks % 2 == 0) {
                for (int i = 0; i < 3; i++) {
                    Vec3 mid = center.add((r.nextDouble() - 0.5) * 2 * radius, 1 + r.nextDouble() * 9,
                            (r.nextDouble() - 0.5) * 2 * radius);
                    if (mid.distanceTo(center) > radius) continue;
                    Vec3 half = Fx.randomUnit(r).scale(3);
                    Fx.arc(level, mid.subtract(half), mid.add(half), Fx.SLASH, 0.05, 0);
                }
            }
            for (int i = 0; i < 6; i++) {
                Vec3 pt = center.add((r.nextDouble() - 0.5) * 2 * radius, 1 + r.nextDouble() * 10,
                        (r.nextDouble() - 0.5) * 2 * radius);
                if (pt.distanceTo(center) > radius) continue;
                AbilityUtil.breakBlocks(level, pt, 1.2, 2.5F, false, null);
            }
            if (ticks % 4 == 0) {
                ServerPlayer op = level.getServer().getPlayerList().getPlayer(owner);
                DamageSource src = op != null ? level.damageSources().playerAttack(op) : level.damageSources().magic();
                for (LivingEntity e : AbilityUtil.around(level, center, radius, null)) {
                    if (e.getUUID().equals(owner)) continue;
                    e.invulnerableTime = 0;
                    e.hurt(src, 4F);
                    AbilityUtil.particles(level, ModParticles.RED, e.getBoundingBox().getCenter(), 6, 0.4, 0.05);
                    AbilityUtil.particles(level, ModParticles.RED_HALO, e.getBoundingBox().getCenter(), 1, 0.2, 0);
                }
            }
        }
    }

    private static final List<Domain> DOMAINS = new ArrayList<>();

    public static void addDomain(Domain d) {
        DOMAINS.add(d);
    }

    public static void register() {
        // клавиша способности нажата на клиенте
        ServerPlayNetworking.registerGlobalReceiver(AbilityPayload.TYPE,
                (payload, ctx) -> Techniques.useSlot(ctx.player(), payload.slot()));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Tasks.tick();
            Iterator<Domain> it = DOMAINS.iterator();
            while (it.hasNext()) {
                Domain d = it.next();
                if (--d.ticks <= 0) it.remove();
                else d.tick();
            }
            if (server.getTickCount() % 10 == 0) {
                for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                    if (Techniques.isInfinity(p)) {
                        Fx.sphere((ServerLevel) p.level(), p.position().add(0, 1, 0), 1.3, 6,
                                ModParticles.BLUE, ModParticles.BLUE_HALO);
                    }
                }
            }
        });

        // Бесконечность: блок любого урона
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayer p) || !Techniques.isInfinity(p)) return true;
            if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return true; // /kill, бездна
            if (source.getEntity() instanceof LivingEntity a && a != p) {
                Vec3 push = a.position().subtract(p.position()).normalize().scale(0.8);
                a.push(push.x, 0.2, push.z);
                a.hurtMarked = true;
            }
            ServerLevel lvl = (ServerLevel) p.level();
            Fx.sphere(lvl, p.position().add(0, 1, 0), 1.3, 14, ModParticles.WHITE, ModParticles.BLUE_HALO);
            return false;
        });

        ServerPlayerEvents.AFTER_RESPAWN.register((oldP, newP, alive) -> Techniques.onRespawn(newP));

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, env) ->
                dispatcher.register(Commands.literal("jjk")
                        .then(Commands.literal("gojo")
                                .executes(c -> give(c.getSource().getPlayerOrException(), ModItems.GOJO_ITEM)))
                        .then(Commands.literal("sukuna")
                                .executes(c -> give(c.getSource().getPlayerOrException(), ModItems.SUKUNA_ITEM)))));
    }

    private static int give(ServerPlayer p, Item item) {
        p.getInventory().add(new ItemStack(item));
        return 1;
    }
}
