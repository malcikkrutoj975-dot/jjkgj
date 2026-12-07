package com.example.jjk;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.resources.ResourceLocation;

public class Jjk implements ModInitializer {
    public static final String MODID = "jjk";

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    @Override
    public void onInitialize() {
        ModParticles.init();
        ModItems.init();
        PayloadTypeRegistry.playS2C().register(ShakePayload.TYPE, ShakePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(AbilityPayload.TYPE, AbilityPayload.CODEC);
        Events.register();
    }
}
