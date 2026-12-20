package com.sunnymod;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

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
            if (o == null || o.isSpectator() || sunny.isVehicle()) {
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
            return o != null && !sunny.isVehicle()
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
            return SunnyConfig.get().combatEnabled && t != null && t.isAlive() && !sunny.isVehicle();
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
