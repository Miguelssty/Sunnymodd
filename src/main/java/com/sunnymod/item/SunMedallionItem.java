package com.sunnymod.item;

import com.sunnymod.SunnyEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Clique com o botao direito: invoca o Sunny, ou chama ele de volta ate voce. */
public class SunMedallionItem extends Item {
    public SunMedallionItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            SunnyEntity.summonFor(serverPlayer, serverLevel);
        }
        return InteractionResult.SUCCESS;
    }
}
