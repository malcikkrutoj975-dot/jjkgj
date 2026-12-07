package com.example.jjk;

import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

/** Одна текстура свечения, разные цвета/размеры задаются на клиенте (JjkClient). */
public final class ModParticles {
    // яркие частицы
    public static final SimpleParticleType RED = reg("glow_red");
    public static final SimpleParticleType ORANGE = reg("glow_orange");
    public static final SimpleParticleType PINK = reg("glow_pink");
    public static final SimpleParticleType BLUE = reg("glow_blue");
    public static final SimpleParticleType WHITE = reg("glow_white");
    // большие полупрозрачные ореолы (bloom)
    public static final SimpleParticleType RED_HALO = reg("halo_red");
    public static final SimpleParticleType ORANGE_HALO = reg("halo_orange");
    public static final SimpleParticleType PINK_HALO = reg("halo_pink");
    public static final SimpleParticleType BLUE_HALO = reg("halo_blue");
    public static final SimpleParticleType WHITE_HALO = reg("halo_white");
    // огромная короткая вспышка
    public static final SimpleParticleType FLASH = reg("flash");

    private static SimpleParticleType reg(String name) {
        return Registry.register(BuiltInRegistries.PARTICLE_TYPE, Jjk.id(name), FabricParticleTypes.simple());
    }

    public static void init() {}

    private ModParticles() {}
}
