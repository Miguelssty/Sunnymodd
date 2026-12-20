package com.sunnymod;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;

import java.util.EnumSet;

/** Comportamentos do Sunny: seguir o dono e lutar. */
public final class SunnyGoals {
    private SunnyGoals() {
    }

    private static double sq(double v) {
        return v * v;
    }

    public static class FollowOwnerGoal extends Goal {
        private final SunnyEntity sunny;
        private int recalc;

        public FollowOwnerGoal(SunnyEntity sunny) {
            this.sunny = sunny;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            ServerPlayer o = sunny.getOwnerPlayer();
            if (o == null || o.isSpectator() || sunny.isVehicle() || sunny.isStay()) {
                return false;
            }
            double d = sunny.distanceToSqr(o);
            if (sunny.isBusyWithOre() && d < sq(12)) {
                return false;
            }
            return d > sq(SunnyConfig.get().followStartDistance);
        }

        @Override
        public boolean canContinueToUse() {
            ServerPlayer o = sunny.getOwnerPlayer();
            return o != null && !sunny.isVehicle() && !sunny.isStay()
                    && sunny.distanceToSqr(o) > sq(SunnyConfig.get().followStopDistance);
        }

        @Override
        public void start() {
            recalc = 0;
        }

        @Override
        public void stop() {
            sunny.getNavigation().stop();
        }

        @Override
        public void tick() {
            ServerPlayer o = sunny.getOwnerPlayer();
            if (o == null) {
                return;
            }
            sunny.getLookControl().setLookAt(o);
            if (--recalc <= 0) {
                recalc = 8;
                if (sunny.distanceToSqr(o) > sq(SunnyConfig.get().teleportDistance) && o.level() == sunny.level()) {
                    sunny.teleportNear(o);
                } else {
                    sunny.getNavigation().moveTo(o, 1.2);
                }
            }
        }
    }

    /** Voce dropa um item perto dele: ele vai ate la, pega e agradece. */
    public static class GiftPickupGoal extends Goal {
        private final SunnyEntity sunny;
        private ItemEntity target;
        private int scanCd;
        private int timeout;
        private int repath;

        public GiftPickupGoal(SunnyEntity sunny) {
            this.sunny = sunny;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--scanCd > 0) {
                return false;
            }
            scanCd = 5;
            ServerPlayer o = sunny.getOwnerPlayer();
            if (o == null) {
                return false;
            }
            target = sunny.findDroppedGift(o);
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return target != null && target.isAlive() && !target.getItem().isEmpty() && timeout > 0
                    && !sunny.isVehicle() && sunny.canAcceptGiftNow() && sunny.getOwnerPlayer() != null;
        }

        @Override
        public void start() {
            timeout = 200; // 10 segundos para chegar
            repath = 0;
            sunny.holdDrop(target);
        }

        @Override
        public void stop() {
            sunny.getNavigation().stop();
            if (target != null && target.isAlive() && timeout <= 0) {
                sunny.giveUpOnDrop(target);
            }
            target = null;
        }

        @Override
        public void tick() {
            if (target == null) {
                return;
            }
            timeout--;
            sunny.getLookControl().setLookAt(target);
            if (sunny.distanceToSqr(target) <= 2.25) {
                ServerPlayer o = sunny.getOwnerPlayer();
                if (o != null) {
                    sunny.collectDroppedGift(o, target);
                }
                target = null;
                return;
            }
            if (--repath <= 0) {
                repath = 8;
                sunny.getNavigation().moveTo(target, 1.2);
                sunny.holdDrop(target);
            }
        }
    }

    /** Modo sentinela: fica parado (mas ainda atira raios nos inimigos). */
    public static class StayGoal extends Goal {
        private final SunnyEntity sunny;

        public StayGoal(SunnyEntity sunny) {
            this.sunny = sunny;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return sunny.isStay() && !sunny.isVehicle();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void start() {
            sunny.getNavigation().stop();
        }
    }

    public static class CombatGoal extends Goal {
        private final SunnyEntity sunny;
        private int repath;

        public CombatGoal(SunnyEntity sunny) {
            this.sunny = sunny;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = sunny.getTarget();
            return SunnyConfig.get().combatEnabled && sunny.isCombatOn() && t != null && t.isAlive() && !sunny.isVehicle();
        }

        @Override
        public boolean canContinueToUse() {
            ServerPlayer o = sunny.getOwnerPlayer();
            return canUse() && (o == null || sunny.distanceToSqr(o) < sq(30));
        }

        @Override
        public void stop() {
            sunny.getNavigation().stop();
            LivingEntity t = sunny.getTarget();
            if (t == null || !t.isAlive()) {
                sunny.setTarget(null);
            }
        }

        @Override
        public void tick() {
            LivingEntity t = sunny.getTarget();
            if (t == null || !(sunny.level() instanceof ServerLevel sl)) {
                return;
            }
            SunnyConfig c = SunnyConfig.get();
            double d = Math.sqrt(sunny.distanceToSqr(t));
            boolean los = sunny.hasLineOfSight(t);
            sunny.getLookControl().setLookAt(t);

            if (d > 2.0 || !los) {
                if (--repath <= 0) {
                    repath = 6;
                    sunny.getNavigation().moveTo(t, 1.25);
                }
            } else {
                sunny.getNavigation().stop();
            }

            boolean surrounded = sunny.countEnemiesNear(c.burstRadius) >= 3;
            boolean hurt = sunny.getHealth() < sunny.getMaxHealth() * 0.4f && d < c.burstRadius;
            if (sunny.burstCooldown <= 0 && (surrounded || hurt)) {
                sunny.doBurst(sl);
            } else if (d <= 2.1 && sunny.meleeCooldown <= 0) {
                if (sunny.getRandom().nextBoolean()) {
                    sunny.doPunch(sl, t);
                } else {
                    sunny.doKick(sl, t);
                }
            } else if (d > 3.0 && d <= c.beamRange && los && sunny.beamCooldown <= 0) {
                sunny.doBeam(sl, t);
            }
        }
    }
}
