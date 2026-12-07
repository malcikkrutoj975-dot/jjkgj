package com.example.jjk;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

public final class ModItems {
    public static final Item GOJO_ITEM = register("gojo_technique",
            new TechniqueItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC), Techniques.Technique.GOJO));
    public static final Item SUKUNA_ITEM = register("sukuna_technique",
            new TechniqueItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC), Techniques.Technique.SUKUNA));

    private static Item register(String name, Item item) {
        return Registry.register(BuiltInRegistries.ITEM, Jjk.id(name), item);
    }

    public static void init() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Jjk.id("jjk"), FabricItemGroup.builder()
                .title(Component.translatable("itemGroup.jjk"))
                .icon(() -> new ItemStack(GOJO_ITEM))
                .displayItems((params, out) -> {
                    out.accept(GOJO_ITEM);
                    out.accept(SUKUNA_ITEM);
                })
                .build());
    }

    private ModItems() {}
}
