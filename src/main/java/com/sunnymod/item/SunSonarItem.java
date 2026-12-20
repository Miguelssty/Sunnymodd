package com.sunnymod.item;

import com.sunnymod.SunnyConfig;
import com.sunnymod.SunnyEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Sonar Solar: pede ao Sunny para procurar minerios escondidos num raio grande. */
public class SunSonarItem extends Item {
    public SunSonarItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            if (player.getCooldowns().isOnCooldown(stack)) {
                return InteractionResult.PASS;
            }
            SunnyEntity sunny = SunnyEntity.findFor(sp);
            if (sunny == null || sunny.level() != sl) {
                player.displayClientMessage(net.minecraft.network.chat.Component.literal("O Sunny não está por perto. Chame ele com o Medalhão!"), true);
                return InteractionResult.FAIL;
            }
            sunny.sonar(sp, SunnyConfig.get().sonarRadius);
            player.getCooldowns().addCooldown(stack, 100);
            stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        }
        return InteractionResult.SUCCESS;
    }
}
