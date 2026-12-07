package com.example.jjk;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.LocalPlayer;
import org.lwjgl.glfw.GLFW;

public class JjkClient implements ClientModInitializer {
    private static float amp;
    private static int left, total;
    private static float lastX, lastY;

    /** Клавиши способностей по умолчанию (меняются в Настройки -> Управление -> Магическая битва). */
    private static final int[] DEFAULT_KEYS = {
            GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_C, GLFW.GLFW_KEY_V,
            GLFW.GLFW_KEY_B, GLFW.GLFW_KEY_N, GLFW.GLFW_KEY_G, GLFW.GLFW_KEY_H
    };
    private static final KeyMapping[] KEYS = new KeyMapping[8];

    @Override
    public void onInitializeClient() {
        ParticleFactoryRegistry reg = ParticleFactoryRegistry.getInstance();
        reg.register(ModParticles.RED,         s -> new GlowParticle.Provider(s, 1.00F, 0.05F, 0.05F, 0.55F, 14, 1.00F));
        reg.register(ModParticles.ORANGE,      s -> new GlowParticle.Provider(s, 1.00F, 0.65F, 0.10F, 0.32F, 12, 1.00F));
        reg.register(ModParticles.PINK,        s -> new GlowParticle.Provider(s, 1.00F, 0.15F, 0.95F, 0.55F, 14, 1.00F));
        reg.register(ModParticles.BLUE,        s -> new GlowParticle.Provider(s, 0.20F, 0.50F, 1.00F, 0.50F, 14, 1.00F));
        reg.register(ModParticles.WHITE,       s -> new GlowParticle.Provider(s, 1.00F, 1.00F, 1.00F, 0.22F, 10, 1.00F));
        reg.register(ModParticles.RED_HALO,    s -> new GlowParticle.Provider(s, 1.00F, 0.10F, 0.10F, 1.60F, 12, 0.22F));
        reg.register(ModParticles.ORANGE_HALO, s -> new GlowParticle.Provider(s, 1.00F, 0.55F, 0.10F, 1.60F, 12, 0.22F));
        reg.register(ModParticles.PINK_HALO,   s -> new GlowParticle.Provider(s, 1.00F, 0.20F, 0.95F, 1.70F, 12, 0.22F));
        reg.register(ModParticles.BLUE_HALO,   s -> new GlowParticle.Provider(s, 0.25F, 0.55F, 1.00F, 1.70F, 12, 0.22F));
        reg.register(ModParticles.WHITE_HALO,  s -> new GlowParticle.Provider(s, 1.00F, 1.00F, 1.00F, 1.40F, 10, 0.20F));
        reg.register(ModParticles.FLASH,       s -> new GlowParticle.Provider(s, 1.00F, 1.00F, 1.00F, 6.00F, 6, 0.80F));

        for (int i = 0; i < 8; i++) {
            KEYS[i] = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                    "key.jjk.ability" + (i + 1), InputConstants.Type.KEYSYM, DEFAULT_KEYS[i], "key.categories.jjk"));
        }

        ClientPlayNetworking.registerGlobalReceiver(ShakePayload.TYPE, (payload, ctx) ->
                ctx.client().execute(() -> {
                    float current = total > 0 ? amp * left / total : 0;
                    if (payload.intensity() >= current) {
                        amp = payload.intensity();
                        total = Math.max(1, payload.ticks());
                        left = total;
                    }
                }));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            LocalPlayer pl = mc.player;
            if (pl == null) {
                left = 0; lastX = 0; lastY = 0;
                return;
            }
            // нажатия клавиш способностей -> на сервер
            for (int i = 0; i < 8; i++) {
                while (KEYS[i].consumeClick()) {
                    ClientPlayNetworking.send(new AbilityPayload(i));
                }
            }
            // тряска камеры
            pl.setXRot(pl.getXRot() - lastX);
            pl.setYRot(pl.getYRot() - lastY);
            lastX = 0; lastY = 0;
            if (left > 0) {
                float f = amp * left / total;
                lastX = (pl.getRandom().nextFloat() - 0.5F) * 4.0F * f;
                lastY = (pl.getRandom().nextFloat() - 0.5F) * 4.0F * f;
                pl.setXRot(pl.getXRot() + lastX);
                pl.setYRot(pl.getYRot() + lastY);
                left--;
            }
        });
    }
}
