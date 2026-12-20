package com.sunnymod.item;

import com.sunnymod.SunnyConfig;
import com.sunnymod.SunnyEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/** Cajado Solar: dispara um raio de sol que machuca e queima o alvo. */
public class SunStaffItem extends Item {
    public SunStaffItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel sl)) {
            return InteractionResult.SUCCESS;
        }
        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.PASS;
        }
        SunnyConfig cfg = SunnyConfig.get();
        double range = 16.0;
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(range));

        // para no primeiro bloco no caminho
        var blockHit = sl.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (blockHit.getType() != HitResult.Type.MISS) {
            end = blockHit.getLocation();
        }

        // acha o bicho mais perto dentro da linha
        AABB box = new AABB(eye, end).inflate(1.0);
        List<LivingEntity> candidates = sl.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != player && e.isAlive() && !(e instanceof SunnyEntity));
        LivingEntity hit = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity e : candidates) {
            Optional<Vec3> clip = e.getBoundingBox().inflate(0.3).clip(eye, end);
            if (clip.isPresent()) {
                double d = eye.distanceToSqr(clip.get());
                if (d < best) {
                    best = d;
                    hit = e;
                }
            }
        }
        if (hit != null) {
            end = hit.getBoundingBox().getCenter();
            hit.hurtServer(sl, sl.damageSources().playerAttack(player), (float) cfg.beamDamage);
            hit.igniteForSeconds(cfg.beamFireSeconds);
        }

        // desenha o raio
        Vec3 from = eye.add(look.scale(0.6)).add(0, -0.25, 0);
        Vec3 diff = end.subtract(from);
        int steps = Math.max(3, (int) (diff.length() * 3));
        for (int i = 0; i <= steps; i++) {
            Vec3 p = from.add(diff.scale(i / (double) steps));
            sl.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 1, 0, 0, 0, 0.0);
            if (i % 3 == 0) {
                sl.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0.0);
            }
        }
        sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.8f, 1.7f);

        player.getCooldowns().addCooldown(stack, 30);
        stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        return InteractionResult.SUCCESS;
    }
}
