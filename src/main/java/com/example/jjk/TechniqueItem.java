package com.example.jjk;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Предмет-техника: ПКМ включает/выключает способности персонажа (дальше они на клавишах). */
public class TechniqueItem extends Item {
    private final Techniques.Technique tech;

    public TechniqueItem(Properties props, Techniques.Technique tech) {
        super(props);
        this.tech = tech;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        if (level.isClientSide) return InteractionResultHolder.success(stack);

        ServerPlayer sp = (ServerPlayer) player;
        ServerLevel lvl = (ServerLevel) level;
        Vec3 body = sp.position().add(0, 1, 0);
        boolean turnOff = Techniques.get(sp) == tech;

        if (turnOff) {
            Techniques.set(sp, Techniques.Technique.NONE);
            Fx.ring(lvl, sp.position().add(0, 0.1, 0), 1.5, ModParticles.WHITE, 20);
            sp.displayClientMessage(Component.translatable("msg.jjk.unequip"), true);
        } else {
            Techniques.set(sp, tech);
            Fx.flash(lvl, body);
            Fx.ring(lvl, sp.position().add(0, 0.1, 0), 2.0, tech == Techniques.Technique.GOJO ? ModParticles.BLUE : ModParticles.RED, 28);
            if (tech == Techniques.Technique.GOJO) {
                Fx.sphere(lvl, body, 1.5, 50, ModParticles.BLUE, ModParticles.BLUE_HALO);
                AbilityUtil.sound(lvl, sp.position(), SoundEvents.BEACON_ACTIVATE, 1.4F);
                sp.displayClientMessage(Component.translatable("msg.jjk.equip.gojo"), true);
            } else {
                Fx.web(lvl, body, 8, 2, 4, Fx.RED, 0.4, 1);
                AbilityUtil.sound(lvl, sp.position(), SoundEvents.RAVAGER_ROAR, 0.9F);
                sp.displayClientMessage(Component.translatable("msg.jjk.equip.sukuna"), true);
            }
            Fx.shake(lvl, body, 12, 0.4F, 8);
        }
        player.getCooldowns().addCooldown(this, 20);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.jjk.toggle").withStyle(ChatFormatting.GRAY));
        Techniques.Slot[] slots = Techniques.slotsOf(tech);
        if (slots == null) return;
        for (int i = 0; i < slots.length; i++) {
            tooltip.add(Component.literal((i + 1) + ". ").withStyle(ChatFormatting.AQUA)
                    .append(Component.translatable(slots[i].key()).withStyle(ChatFormatting.WHITE)));
        }
        tooltip.add(Component.translatable("tooltip.jjk.keys").withStyle(ChatFormatting.DARK_GRAY));
    }
}
