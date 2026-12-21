package com.sunnymod;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class SunnyEntity extends PathfinderMob implements PlayerRideableJumping {
    public static final int MAX_FRIENDSHIP = 100;

    private UUID ownerUuid;
    private int friendship = 0;
    private int sunLevel = 0;

    private int tickCounter = 0;
    private boolean timersReady = false;
    private int giftTimer = 0;       // segundos
    private int chatterTimer = 0;    // segundos
    private int oreScanTimer = 5;    // segundos
    private int oreReportCooldown = 0;
    private int giftCooldown = 0;
    private int talkCooldown = 0;
    private int silenceTimer = 0;
    private int combatChatCooldown = 0; // ticks
    private int oreTargetTicks = 0;
    private BlockPos oreTarget = null;
    private final Deque<Long> reportedOres = new ArrayDeque<>();
    private final Map<String, Integer> ctxCooldowns = new HashMap<>();

    // combate (ticks)
    public int beamCooldown = 0;
    public int burstCooldown = 0;
    public int meleeCooldown = 0;

    // caixa de fala (boss bar no topo da tela)
    private ServerBossEvent speechBar;
    private int speechTicks = 0;
    private int speechTotal = 1;

    // luz
    private BlockPos lightPos = null;
    private boolean lightOn = false;
    private BlockPos staleLight = null;

    // modos e esperas (v1.1)
    private boolean stay = false;
    private boolean lightEnabled = true;
    private boolean combatOn = true;
    private int healCd = 0;
    private int foodCd = 0;
    private int sonarCd = 0;
    private int fetchCd = 0;
    private boolean sitting = false;
    private int farolLeft = 0;       // segundos de modo farol
    private int lightLevelNow = -1;
    private int batteryHealthCd = 0; // segundos
    private int batteryFoodCd = 0;

    // historia em andamento (v1.2)
    private final Deque<String> storyQueue = new ArrayDeque<>();
    private int storyTimer = 0; // segundos

    public SunnyEntity(EntityType<? extends SunnyEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        SunnyConfig c = SunnyConfig.get();
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, c.maxHealth)
                .add(Attributes.MOVEMENT_SPEED, c.moveSpeed)
                .add(Attributes.ATTACK_DAMAGE, c.punchDamage)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.SAFE_FALL_DISTANCE, 16.0)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.SCALE, c.scale);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new SunnyGoals.CombatGoal(this));
        this.goalSelector.addGoal(2, new SunnyGoals.GiftPickupGoal(this));
        this.goalSelector.addGoal(3, new SunnyGoals.StayGoal(this));
        this.goalSelector.addGoal(4, new SunnyGoals.FollowOwnerGoal(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0f));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ALLAY_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ALLAY_DEATH;
    }

    // ------------------------------------------------------------------ dono

    public void setOwner(Player p) {
        this.ownerUuid = p.getUUID();
    }

    public boolean isOwnedBy(Player p) {
        return ownerUuid != null && ownerUuid.equals(p.getUUID());
    }

    public ServerPlayer getOwnerPlayer() {
        if (ownerUuid == null || level().isClientSide()) {
            return null;
        }
        Player p = level().getPlayerByUUID(ownerUuid);
        return p instanceof ServerPlayer sp ? sp : null;
    }

    public boolean isBusyWithOre() {
        return oreTargetTicks > 0;
    }

    public int getFriendship() {
        return friendship;
    }

    public void copyStateFrom(SunnyEntity old) {
        this.ownerUuid = old.ownerUuid;
        this.friendship = old.friendship;
        this.sunLevel = old.sunLevel;
        this.stash.clear();
        this.stash.addAll(old.stash);
        applyLevelAttributes();
    }

    private void applyLevelAttributes() {
        SunnyConfig c = SunnyConfig.get();
        AttributeInstance hp = getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) {
            hp.setBaseValue(c.maxHealth + c.healthPerSunLevel * sunLevel);
        }
    }

    // ----------------------------------------------------------- salvar / ler

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (ownerUuid != null) {
            output.putString("SunnyOwner", ownerUuid.toString());
        }
        output.putInt("SunnyFriendship", friendship);
        output.putInt("SunnyLevel", sunLevel);
        output.putInt("SunnyStay", stay ? 1 : 0);
        output.putInt("SunnyLightOn", lightEnabled ? 1 : 0);
        output.putInt("SunnyCombat", combatOn ? 1 : 0);
        if (!stash.isEmpty()) {
            output.store("SunnyStash", ItemStack.CODEC.listOf(), new java.util.ArrayList<>(stash));
        }
        if (lightPos != null) {
            output.putInt("SunnyLightX", lightPos.getX());
            output.putInt("SunnyLightY", lightPos.getY());
            output.putInt("SunnyLightZ", lightPos.getZ());
            output.putInt("SunnyLightSet", 1);
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        String o = input.getStringOr("SunnyOwner", "");
        if (!o.isEmpty()) {
            try {
                ownerUuid = UUID.fromString(o);
            } catch (IllegalArgumentException ignored) {
                ownerUuid = null;
            }
        }
        friendship = input.getIntOr("SunnyFriendship", 0);
        sunLevel = input.getIntOr("SunnyLevel", 0);
        stay = input.getIntOr("SunnyStay", 0) == 1;
        lightEnabled = input.getIntOr("SunnyLightOn", 1) == 1;
        combatOn = input.getIntOr("SunnyCombat", 1) == 1;
        stash.clear();
        input.read("SunnyStash", ItemStack.CODEC.listOf()).ifPresent(stash::addAll);
        if (input.getIntOr("SunnyLightSet", 0) == 1) {
            staleLight = new BlockPos(input.getIntOr("SunnyLightX", 0),
                    input.getIntOr("SunnyLightY", 0), input.getIntOr("SunnyLightZ", 0));
        }
        applyLevelAttributes();
    }

    // ------------------------------------------------------------------ tick

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel sl) {
            serverTick(sl);
        } else if (tickCounter++ % 5 == 0) {
            // brilhinhos de sol (cliente)
            double x = getX() + (random.nextDouble() - 0.5) * 0.8;
            double y = getY() + random.nextDouble() * getBbHeight();
            double z = getZ() + (random.nextDouble() - 0.5) * 0.8;
            level().addParticle(ParticleTypes.WAX_ON, x, y, z, 0, 0.02, 0);
        }
    }

    private void serverTick(ServerLevel sl) {
        tickCounter++;
        if (!timersReady) {
            timersReady = true;
            SunnyConfig c = SunnyConfig.get();
            giftTimer = randRange(c.giftMinSeconds, c.giftMaxSeconds);
            chatterTimer = randRange(20, 40);
            if (staleLight != null) {
                clearLightAt(sl, staleLight);
                staleLight = null;
            }
        }
        if (beamCooldown > 0) beamCooldown--;
        if (burstCooldown > 0) burstCooldown--;
        if (meleeCooldown > 0) meleeCooldown--;
        if (combatChatCooldown > 0) combatChatCooldown--;

        ServerPlayer owner = getOwnerPlayer();
        tickSpeech();

        if (tickCounter % 4 == 0) {
            updateLight(sl);
        }
        if (tickCounter % 10 == 0) {
            updateTarget(sl, owner);
        }
        if (tickCounter % 20 == 0) {
            slowTick(sl, owner);
        }
    }

    private void slowTick(ServerLevel sl, ServerPlayer owner) {
        SunnyConfig c = SunnyConfig.get();
        ctxCooldowns.replaceAll((k, v) -> Math.max(0, v - 1));
        if (oreReportCooldown > 0) oreReportCooldown--;
        if (giftCooldown > 0) giftCooldown--;
        if (talkCooldown > 0) talkCooldown--;
        if (healCd > 0) healCd--;
        if (foodCd > 0) foodCd--;
        if (sonarCd > 0) sonarCd--;
        if (fetchCd > 0) fetchCd--;
        if (batteryHealthCd > 0) batteryHealthCd--;
        if (batteryFoodCd > 0) batteryFoodCd--;
        tickFarol(sl);
        if (silenceTimer > 0) silenceTimer--;
        tickStory();
        if (sitting) {
            if (isVehicle() || getTarget() != null) {
                setSitting(false);
            } else if (getPose() != Pose.SITTING) {
                setPose(Pose.SITTING);
            }
        }

        // cura ao ar livre
        if (c.healOutdoors && getHealth() < getMaxHealth() && sl.canSeeSky(blockPosition()) && tickCounter % 60 == 0) {
            heal(1.0f);
        }

        // aura de calor
        if (c.heatAuraEnabled) {
            for (Mob m : sl.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(c.heatAuraRadius))) {
                if (isHostileTarget(m)) {
                    m.igniteForSeconds(2.0f);
                }
            }
        }

        if (oreTargetTicks > 0) {
            oreTargetTicks -= 20;
            if (oreTarget != null && !isVehicle()) {
                getNavigation().moveTo(oreTarget.getX() + 0.5, oreTarget.getY(), oreTarget.getZ() + 0.5, 1.1);
                if (tickCounter % 40 == 0) {
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1.0, getZ(), 4, 0.3, 0.3, 0.3, 0.0);
                }
            }
        }

        if (owner == null) {
            return;
        }

        // Amuleto Solar no inventario do dono
        if (c.amuletEnabled && owner.level() == level() && distanceToSqr(owner) < 400.0 && ownerHasAmulet(owner)) {
            owner.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, true, false));
            if (friendship >= c.amuletFireResistFriendship) {
                owner.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100, 0, true, false));
            }
        }

        // muito longe? teleporta
        if (!stay && !isVehicle() && distanceToSqr(owner) > Math.pow(c.teleportDistance * 1.5, 2)
                && owner.level() == level()) {
            teleportNear(owner);
        }

        // aviso de bateria (vida / fome baixas), sem voce pedir
        if (c.batteryWarnEnabled) {
            batteryWarning(owner);
        }

        // falas
        if (c.chatterEnabled) {
            if (silenceTimer <= 0 && contextChat(sl, owner)) {
                silenceTimer = 10;
            } else if (--chatterTimer <= 0) {
                chatterTimer = randRange(c.chatterMinSeconds, c.chatterMaxSeconds);
                if (silenceTimer <= 0) {
                    say(random.nextInt(100) < 55
                            ? SunnyTalk.random(c.tips, random)
                            : SunnyTalk.random(c.curiosities, random));
                }
            }
        }

        // presentes
        if (c.giftsEnabled && friendship >= c.minFriendshipForGifts && --giftTimer <= 0) {
            if (distanceToSqr(owner) < 144.0) {
                giftTimer = randRange(c.giftMinSeconds, c.giftMaxSeconds);
                giveGift(sl, owner, false);
            } else {
                giftTimer = 15;
            }
        }

        // minerios
        if (c.oreFinderEnabled && --oreScanTimer <= 0) {
            oreScanTimer = Math.max(2, c.oreScanIntervalSeconds);
            if (oreReportCooldown <= 0 && !sl.canSeeSky(owner.blockPosition())) {
                scanOres(sl, owner, c.oreScanRadius, false);
            }
        }
    }

    private int randRange(int a, int b) {
        int lo = Math.min(a, b);
        int hi = Math.max(a, b);
        return lo + random.nextInt(hi - lo + 1);
    }

    // ------------------------------------------------------------------ fala

    /** Mostra uma fala na caixa de texto no topo da tela do dono. */
    public void say(String raw) {
        ServerPlayer owner = getOwnerPlayer();
        if (owner == null) {
            return;
        }
        SunnyConfig c = SunnyConfig.get();
        String text = raw.replace("{player}", owner.getName().getString());
        Component msg = Component.literal("Sunny  ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(text).withStyle(ChatFormatting.YELLOW));
        if (speechBar == null) {
            speechBar = new ServerBossEvent(msg, BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
        }
        speechBar.setName(msg);
        speechBar.setProgress(1.0f);
        speechBar.addPlayer(owner);
        speechTotal = Math.max(20, c.speechSeconds * 20);
        speechTicks = speechTotal;
        silenceTimer = Math.max(silenceTimer, c.speechSeconds + 2);
    }

    private void tickSpeech() {
        if (speechTicks > 0) {
            speechTicks--;
            if (speechBar != null) {
                speechBar.setProgress(Math.max(0f, speechTicks / (float) speechTotal));
                if (speechTicks == 0) {
                    speechBar.removeAllPlayers();
                }
            }
        }
    }

    private boolean ready(String key, int seconds) {
        if (ctxCooldowns.getOrDefault(key, 0) > 0) {
            return false;
        }
        ctxCooldowns.put(key, seconds);
        return true;
    }

    /** Falas que dependem da situacao. Devolve true se falou algo. */
    private boolean contextChat(ServerLevel sl, ServerPlayer o) {
        SunnyConfig c = SunnyConfig.get();
        if (!c.batteryWarnEnabled && o.getHealth() <= 6.0f && ready("low", 45)) {
            say(SunnyTalk.random(c.lowHealthLines, random));
            return true;
        }
        if (!c.batteryWarnEnabled && o.getFoodData().getFoodLevel() <= 6 && ready("hungry", 90)) {
            say(SunnyTalk.random(c.hungryLines, random));
            return true;
        }
        if (sl.dimension() == Level.NETHER && ready("nether", 300)) {
            say(SunnyTalk.random(c.netherLines, random));
            return true;
        }
        if (sl.dimension() == Level.END && ready("end", 300)) {
            say(SunnyTalk.random(c.endLines, random));
            return true;
        }
        if (sl.dimension() == Level.OVERWORLD) {
            if (sl.isThundering() && ready("thunder", 180)) {
                say(SunnyTalk.random(c.thunderLines, random));
                return true;
            }
            if (sl.isRaining() && ready("rain", 240)) {
                say(SunnyTalk.random(c.rainLines, random));
                return true;
            }
            if (o.getY() < 45 && !sl.canSeeSky(o.blockPosition()) && ready("underground", 240)) {
                say(SunnyTalk.random(c.undergroundLines, random));
                return true;
            }
            if (lightOn && sl.canSeeSky(blockPosition()) && ready("night", 200)) {
                say(SunnyTalk.random(c.nightLines, random));
                return true;
            }
        }
        return false;
    }

    private void combatChat() {
        if (combatChatCooldown <= 0 && random.nextInt(3) == 0) {
            combatChatCooldown = 300;
            say(SunnyTalk.random(SunnyConfig.get().combatLines, random));
        }
    }

    // ------------------------------------------------------------ interacao

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (level().isClientSide()) {
            boolean handles = stack.isEmpty() || stack.is(ModItems.SUN_HEART) || isGiftItem(stack);
            return handles ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (!(player instanceof ServerPlayer sp)) {
            return InteractionResult.PASS;
        }
        SunnyConfig c = SunnyConfig.get();
        if (ownerUuid == null) {
            ownerUuid = player.getUUID();
        }
        if (!isOwnedBy(player)) {
            sp.sendSystemMessage(Component.literal("Sunny  ").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(SunnyTalk.random(c.strangerLines, random)).withStyle(ChatFormatting.YELLOW)));
            return InteractionResult.SUCCESS;
        }

        if (stack.is(ModItems.SUN_HEART)) {
            useSunHeart(sp, stack);
            return InteractionResult.SUCCESS;
        }
        if (!stack.isEmpty()) {
            if (isGiftItem(stack)) {
                acceptGift(sp, stack);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        }
        // Mao vazia: agachado = montar; em pe = conversar.
        // O jogo nao deixa montar com o jogador agachado (Entity.canRide) e desmonta quem esta agachado
        // (rideTick). Como o cliente so reenvia o estado de agachar quando ele MUDA, limpar o flag no
        // servidor logo antes de montar deixa o jogador montado mesmo segurando o agachar; para descer,
        // basta soltar e agachar de novo.
        if (!player.isShiftKeyDown()) {
            talk(sp);
            return InteractionResult.SUCCESS;
        }
        if (getPassengers().isEmpty()) {
            player.setShiftKeyDown(false);
            player.startRiding(this);
        }
        return InteractionResult.SUCCESS;
    }

    private static String idOf(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    private boolean isGiftItem(ItemStack stack) {
        return stack.get(DataComponents.FOOD) != null
                || SunnyConfig.get().favoriteItems.contains(idOf(stack.getItem()));
    }

    private void talk(ServerPlayer p) {
        SunnyConfig c = SunnyConfig.get();
        if (talkCooldown <= 0) {
            talkCooldown = 30;
            friendship = Math.min(MAX_FRIENDSHIP, friendship + 1);
        }
        if (random.nextInt(100) < 15) {
            say("Nossa amizade está em " + friendship + " de " + MAX_FRIENDSHIP + "! Continue assim, {player}!");
        } else {
            int roll = random.nextInt(100);
            say(roll < 30 ? SunnyTalk.random(c.greetings, random)
                    : roll < 65 ? SunnyTalk.random(c.tips, random)
                    : SunnyTalk.random(c.curiosities, random));
        }
        play(SoundEvents.ALLAY_AMBIENT_WITH_ITEM, 1.0f, 1.3f);
        ((ServerLevel) level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1.0, getZ(), 3, 0.25, 0.25, 0.25, 0.0);
    }

    private void acceptGift(ServerPlayer p, ItemStack stack) {
        SunnyConfig c = SunnyConfig.get();
        ServerLevel sl = (ServerLevel) level();
        if (giftCooldown > 0) {
            say(SunnyTalk.random(c.fullLines, random));
            return;
        }
        boolean cookie = stack.is(ModItems.SUNNY_COOKIE);
        boolean favorite = c.favoriteItems.contains(idOf(stack.getItem()));
        int gain = cookie ? c.cookieFriendship : favorite ? c.favoriteFriendship : c.giftFriendship;
        if (!p.getAbilities().instabuild) {
            stack.shrink(1);
        }
        giftCooldown = c.giftCooldownSeconds;
        friendship = Math.min(MAX_FRIENDSHIP, friendship + gain);
        heal(favorite ? 6.0f : 3.0f);
        sl.sendParticles(ParticleTypes.HEART, getX(), getY() + 1.1, getZ(), 6, 0.3, 0.3, 0.3, 0.02);
        play(SoundEvents.ALLAY_ITEM_GIVEN, 1.0f, 1.2f);
        say(SunnyTalk.random(c.thanksLines, random));
    }

    // ------------------------------------------------ presentes dropados (v1.3)

    /** Itens dropados que ele desistiu de buscar (nao conseguiu chegar). */
    private final java.util.Set<UUID> gaveUpDrops = new java.util.HashSet<>();
    /** Presentes dropados que ele esta guardando e devolve quando voce pedir. */
    private final List<ItemStack> stash = new java.util.ArrayList<>();

    private boolean stashFull() {
        SunnyConfig c = SunnyConfig.get();
        return c.dropGiftKeepItems && stash.size() >= c.dropGiftStashMax;
    }

    /** Joga no chao tudo que ele guarda. Com {@code toward}, os itens voam na direcao do jogador. */
    private int dropStash(ServerLevel sl, ServerPlayer toward) {
        int total = 0;
        Vec3 n = Vec3.ZERO;
        if (toward != null) {
            Vec3 dir = toward.position().subtract(position());
            n = dir.lengthSqr() > 0.0001 ? dir.normalize() : Vec3.ZERO;
        }
        for (ItemStack st : stash) {
            if (st.isEmpty()) {
                continue;
            }
            total += st.getCount();
            // sem "thrower": nao conta como presente de novo
            ItemEntity drop = new ItemEntity(sl, getX(), getY() + 0.6, getZ(), st.copy());
            drop.setDeltaMovement(n.x * 0.25 + (random.nextDouble() - 0.5) * 0.1, 0.25,
                    n.z * 0.25 + (random.nextDouble() - 0.5) * 0.1);
            drop.setPickUpDelay(toward != null ? 30 : 10);
            sl.addFreshEntity(drop);
        }
        stash.clear();
        return total;
    }

    /** "Sunny, devolve": larga no chao os presentes que voce deu. */
    public void giveBackItems(ServerPlayer p) {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        if (stash.isEmpty()) {
            reply("Não estou guardando nenhum presente seu agora, {player}.");
            return;
        }
        int kinds = stash.size();
        int total = dropStash(sl, p);
        sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.0, getZ(), 12, 0.3, 0.4, 0.3, 0.03);
        play(SoundEvents.ALLAY_ITEM_GIVEN, 1.0f, 0.9f);
        reply("Aqui está tudo que você me deu, {player}: " + total + (total == 1 ? " item" : " itens")
                + " (" + kinds + (kinds == 1 ? " pilha" : " pilhas") + ")!");
    }

    public boolean canAcceptGiftNow() {
        return giftCooldown <= 0;
    }

    /** Procura o item dropado pelo dono, recente e perto, mais proximo primeiro. */
    public ItemEntity findDroppedGift(ServerPlayer owner) {
        SunnyConfig c = SunnyConfig.get();
        if (!c.dropGiftsEnabled || giftCooldown > 0 || isVehicle() || owner == null || stashFull()
                || !(level() instanceof ServerLevel sl) || owner.level() != sl) {
            return null;
        }
        int maxAge = c.dropGiftWindowSeconds * 20;
        AABB box = getBoundingBox().inflate(c.dropGiftRadius);
        List<ItemEntity> items = sl.getEntitiesOfClass(ItemEntity.class, box, e -> e.isAlive() && !e.getItem().isEmpty());
        ItemEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (ItemEntity it : items) {
            if (it.tickCount > maxAge || gaveUpDrops.contains(it.getUUID())) {
                continue;
            }
            Entity thrower = it.getOwner();
            if (thrower == null || !thrower.getUUID().equals(owner.getUUID())) {
                continue;
            }
            if (!c.dropGiftAcceptAny && !isGiftItem(it.getItem())) {
                continue;
            }
            double d = distanceToSqr(it);
            // em modo sentinela ele nao sai do lugar: so pega o que cair ao alcance
            if (isStay() && d > 2.25) {
                continue;
            }
            if (d < bestD) {
                bestD = d;
                best = it;
            }
        }
        return best;
    }

    /** Segura o item no chao um instante para voce nao pegar de volta antes dele chegar. */
    public void holdDrop(ItemEntity drop) {
        if (drop.isAlive()) {
            drop.setPickUpDelay(40);
        }
    }

    public void giveUpOnDrop(ItemEntity drop) {
        if (gaveUpDrops.size() > 50) {
            gaveUpDrops.clear();
        }
        gaveUpDrops.add(drop.getUUID());
    }

    /** Pega o item dropado como presente: some do chao, ganha amizade e agradece. */
    public void collectDroppedGift(ServerPlayer p, ItemEntity drop) {
        if (!(level() instanceof ServerLevel sl) || !drop.isAlive() || drop.getItem().isEmpty() || giftCooldown > 0) {
            return;
        }
        SunnyConfig c = SunnyConfig.get();
        ItemStack stack = drop.getItem();
        boolean cookie = stack.is(ModItems.SUNNY_COOKIE);
        boolean favorite = c.favoriteItems.contains(idOf(stack.getItem()));
        boolean food = stack.get(DataComponents.FOOD) != null;
        int gain = cookie ? c.cookieFriendship : favorite ? c.favoriteFriendship : food ? c.giftFriendship : c.dropGiftOtherFriendship;
        String what = stack.getCount() + "x " + stack.getHoverName().getString();

        sl.sendParticles(ParticleTypes.END_ROD, drop.getX(), drop.getY() + 0.3, drop.getZ(), 6, 0.15, 0.15, 0.15, 0.02);
        boolean keep = c.dropGiftKeepItems;
        if (keep) {
            stash.add(stack.copy());
        }
        drop.discard();

        giftCooldown = c.giftCooldownSeconds;
        friendship = Math.min(MAX_FRIENDSHIP, friendship + gain);
        heal(favorite ? 6.0f : 3.0f);
        sl.sendParticles(ParticleTypes.HEART, getX(), getY() + 1.1, getZ(), 6, 0.3, 0.3, 0.3, 0.02);
        play(SoundEvents.ALLAY_ITEM_GIVEN, 1.0f, 1.2f);
        if ((food || favorite || cookie) && !keep) {
            say(SunnyTalk.random(c.thanksLines, random));
        } else {
            say(keep ? "Um presente: " + what + "! Vou guardar para você. Diga 'Sunny devolve' quando quiser, {player}!"
                    : "Um presente: " + what + "! Obrigado, {player}!");
        }
    }

    private void useSunHeart(ServerPlayer p, ItemStack stack) {
        SunnyConfig c = SunnyConfig.get();
        if (sunLevel >= c.maxSunLevel) {
            say("Já estou brilhando no máximo, {player}! Guarde o Coração Solar.");
            return;
        }
        if (!p.getAbilities().instabuild) {
            stack.shrink(1);
        }
        sunLevel++;
        applyLevelAttributes();
        setHealth(getMaxHealth());
        ServerLevel sl = (ServerLevel) level();
        sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, getX(), getY() + 1.0, getZ(), 40, 0.4, 0.6, 0.4, 0.3);
        play(SoundEvents.PLAYER_LEVELUP, 1.0f, 1.0f);
        say(SunnyTalk.random(c.levelUpLines, random) + " (Nível " + sunLevel + ")");
    }

    // --------------------------------------------------------------- presentes

    private boolean eligible(SunnyConfig.GiftEntry g, boolean foodOnly) {
        if (friendship < g.minFriendship) return false;
        Item it = SunnyConfig.resolveItem(g.item);
        if (it == null) return false;
        return !foodOnly || it.components().get(DataComponents.FOOD) != null;
    }

    private void giveGift(ServerLevel sl, ServerPlayer owner, boolean foodOnly) {
        SunnyConfig c = SunnyConfig.get();
        int total = 0;
        for (SunnyConfig.GiftEntry g : c.gifts) {
            if (eligible(g, foodOnly)) {
                total += Math.max(0, g.weight);
            }
        }
        if (total <= 0) {
            return;
        }
        int roll = random.nextInt(total);
        SunnyConfig.GiftEntry chosen = null;
        for (SunnyConfig.GiftEntry g : c.gifts) {
            if (eligible(g, foodOnly)) {
                roll -= Math.max(0, g.weight);
                if (roll < 0) {
                    chosen = g;
                    break;
                }
            }
        }
        if (chosen == null) {
            return;
        }
        Item item = SunnyConfig.resolveItem(chosen.item);
        int count = randRange(chosen.min, chosen.max);
        ItemStack stack = new ItemStack(item, Math.max(1, count));
        ItemEntity drop = new ItemEntity(sl, getX(), getY() + 0.6, getZ(), stack);
        Vec3 dir = owner.position().subtract(position());
        Vec3 n = dir.lengthSqr() > 0.0001 ? dir.normalize() : Vec3.ZERO;
        drop.setDeltaMovement(n.x * 0.25, 0.25, n.z * 0.25);
        drop.setPickUpDelay(20);
        sl.addFreshEntity(drop);
        sl.sendParticles(ParticleTypes.HEART, getX(), getY() + 1.1, getZ(), 4, 0.3, 0.3, 0.3, 0.02);
        play(SoundEvents.ALLAY_ITEM_GIVEN, 1.0f, 1.0f);
        say(SunnyTalk.random(c.giftLines, random).replace("{item}", count + "x " + stack.getHoverName().getString()));
    }

    // ------------------------------------------------------------- minerios

    private static String oreName(BlockState s) {
        if (s.isAir()) return null;
        if (s.is(Blocks.DIAMOND_ORE) || s.is(Blocks.DEEPSLATE_DIAMOND_ORE)) return "diamante";
        if (s.is(Blocks.EMERALD_ORE) || s.is(Blocks.DEEPSLATE_EMERALD_ORE)) return "esmeralda";
        if (s.is(BlockTags.GOLD_ORES)) return "ouro";
        if (s.is(BlockTags.IRON_ORES)) return "ferro";
        if (s.is(BlockTags.COPPER_ORES)) return "cobre";
        if (s.is(Blocks.REDSTONE_ORE) || s.is(Blocks.DEEPSLATE_REDSTONE_ORE)) return "redstone";
        if (s.is(Blocks.LAPIS_ORE) || s.is(Blocks.DEEPSLATE_LAPIS_ORE)) return "lápis-lazúli";
        if (s.is(Blocks.COAL_ORE) || s.is(Blocks.DEEPSLATE_COAL_ORE)) return "carvão";
        if (s.is(Blocks.ANCIENT_DEBRIS)) return "detritos antigos";
        return null;
    }

    private boolean scanOres(ServerLevel sl, ServerPlayer o, int radius, boolean forced) {
        SunnyConfig c = SunnyConfig.get();
        int r = Math.max(3, Math.min(30, radius));
        BlockPos center = o.blockPosition();
        BlockPos best = null;
        String bestName = null;
        double bestDist = Double.MAX_VALUE;
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    mp.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (!sl.hasChunkAt(mp)) continue;
                    String name = oreName(sl.getBlockState(mp));
                    if (name == null || !c.oresToReport.contains(name)) continue;
                    if (!forced && reportedOres.contains(mp.asLong())) continue;
                    if (isExposed(sl, mp)) continue; // so avisa minerio escondido
                    double d = mp.distSqr(center);
                    if (d < bestDist) {
                        bestDist = d;
                        best = mp.immutable();
                        bestName = name;
                    }
                }
            }
        }
        if (best == null) {
            return false;
        }
        reportedOres.addLast(best.asLong());
        while (reportedOres.size() > 40) {
            reportedOres.removeFirst();
        }
        oreReportCooldown = c.oreReportCooldownSeconds;
        oreTarget = best;
        oreTargetTicks = 120;

        int dx = best.getX() - o.getBlockX();
        int dy = best.getY() - o.getBlockY();
        int dz = best.getZ() - o.getBlockZ();
        int dist = (int) Math.round(Math.sqrt((double) dx * dx + (double) dy * dy + (double) dz * dz));
        String vert = dy >= 3 ? ", " + dy + " acima" : dy <= -3 ? ", " + (-dy) + " abaixo" : "";
        String dir = (Math.abs(dx) + Math.abs(dz) < 2) ? "bem na sua vertical" : compass(dx, dz);
        say(SunnyTalk.random(c.oreLines, random)
                .replace("{ore}", bestName).replace("{dist}", String.valueOf(dist))
                .replace("{dir}", dir).replace("{vert}", vert));
        play(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 1.5f);
        sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.0, getZ(), 8, 0.3, 0.3, 0.3, 0.02);
        return true;
    }

    private static boolean isExposed(ServerLevel sl, BlockPos p) {
        for (Direction d : Direction.values()) {
            if (sl.getBlockState(p.relative(d)).isAir()) {
                return true;
            }
        }
        return false;
    }

    private static String compass(int dx, int dz) {
        String[] names = {"ao Norte", "ao Nordeste", "ao Leste", "ao Sudeste", "ao Sul", "ao Sudoeste", "ao Oeste", "ao Noroeste"};
        double angle = Math.toDegrees(Math.atan2(dx, -dz));
        if (angle < 0) angle += 360.0;
        return names[((int) Math.round(angle / 45.0)) % 8];
    }

    // ------------------------------------------------------------------- luz

    private boolean wantsLight(ServerLevel sl) {
        BlockPos p = blockPosition();
        int sky = sl.getBrightness(LightLayer.SKY, p);
        if (sl.isBrightOutside() && sky >= 12) {
            return false; // dia aberto
        }
        if (lightOn) {
            return true;
        }
        return sl.getBrightness(LightLayer.BLOCK, p) < 8; // ja tem tocha por perto? nao precisa
    }

    private boolean canHoldLight(ServerLevel sl, BlockPos p) {
        BlockState s = sl.getBlockState(p);
        return s.isAir() || (lightPos != null && lightPos.equals(p) && s.is(Blocks.LIGHT));
    }

    private void clearLightAt(ServerLevel sl, BlockPos p) {
        if (sl.getBlockState(p).is(Blocks.LIGHT)) {
            sl.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
        }
    }

    private void updateLight(ServerLevel sl) {
        SunnyConfig c = SunnyConfig.get();
        BlockPos target = null;
        boolean farol = farolLeft > 0 && isAlive();
        int level = farol ? c.farolLightLevel : c.lightLevel;
        if (farol || (c.glowInDarkness && lightEnabled && isAlive() && wantsLight(sl))) {
            BlockPos feet = blockPosition();
            if (canHoldLight(sl, feet)) {
                target = feet;
            } else if (canHoldLight(sl, feet.above())) {
                target = feet.above();
            }
        }
        if (lightPos != null && !lightPos.equals(target)) {
            clearLightAt(sl, lightPos);
            lightPos = null;
        }
        if (target != null && (lightPos == null || lightLevelNow != level)) {
            sl.setBlock(target, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, level), 3);
            lightPos = target;
            lightLevelNow = level;
        }
        lightOn = lightPos != null;
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (level() instanceof ServerLevel sl) {
            if (lightPos != null) {
                clearLightAt(sl, lightPos);
                lightPos = null;
            }
            if (speechBar != null) {
                speechBar.removeAllPlayers();
            }
        }
        super.remove(reason);
    }

    @Override
    public void die(DamageSource source) {
        if (level() instanceof ServerLevel sl && !stash.isEmpty()) {
            dropStash(sl, null); // nao perde os presentes guardados
        }
        ServerPlayer o = getOwnerPlayer();
        if (o != null) {
            o.sendSystemMessage(Component.literal("Sunny desmaiou... Use o Medalhão do Sunny para chamá-lo de volta.")
                    .withStyle(ChatFormatting.GOLD));
        }
        super.die(source);
    }

    // ---------------------------------------------------------------- combate

    private boolean isHostileTarget(Mob m) {
        if (!(m instanceof Enemy) || !m.isAlive() || m == this) {
            return false;
        }
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).toString();
        return !SunnyConfig.get().ignoredEnemies.contains(id);
    }

    private void updateTarget(ServerLevel sl, ServerPlayer owner) {
        SunnyConfig c = SunnyConfig.get();
        LivingEntity cur = getTarget();
        if (cur != null && (!cur.isAlive() || cur.isRemoved())) {
            setTarget(null);
            cur = null;
        }
        if (!c.combatEnabled || !combatOn || cur != null) {
            return;
        }
        AABB box = getBoundingBox().inflate(c.enemyScanRadius, 6.0, c.enemyScanRadius);
        Mob best = null;
        double bd = Double.MAX_VALUE;
        for (Mob m : sl.getEntitiesOfClass(Mob.class, box)) {
            if (!isHostileTarget(m)) continue;
            if (owner != null && m.distanceToSqr(owner) > Math.pow(c.enemyScanRadius + 4, 2)) continue;
            double d = distanceToSqr(m);
            if (d < bd) {
                bd = d;
                best = m;
            }
        }
        if (best != null) {
            setTarget(best);
        }
    }

    public int countEnemiesNear(double radius) {
        int n = 0;
        for (Mob m : level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(radius))) {
            if (isHostileTarget(m)) n++;
        }
        return n;
    }

    private void hit(ServerLevel sl, LivingEntity t, double base) {
        SunnyConfig c = SunnyConfig.get();
        float dmg = (float) (base * (1.0 + c.damagePerSunLevel * sunLevel));
        t.hurtServer(sl, damageSources().mobAttack(this), dmg);
    }

    private void play(SoundEvent e, float vol, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), e, SoundSource.NEUTRAL, vol, pitch);
    }

    private void play(Holder<SoundEvent> e, float vol, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), e, SoundSource.NEUTRAL, vol, pitch);
    }

    /** Empurra o alvo para longe do Sunny. */
    private void shove(LivingEntity t, double strength) {
        Vec3 d = new Vec3(t.getX() - getX(), 0.0, t.getZ() - getZ());
        if (d.lengthSqr() < 0.0001) {
            return;
        }
        d = d.normalize().scale(strength);
        t.push(d.x, 0.25, d.z);
    }

    public void doPunch(ServerLevel sl, LivingEntity t) {
        meleeCooldown = 14;
        hit(sl, t, SunnyConfig.get().punchDamage);
        shove(t, 0.4);
        sl.sendParticles(ParticleTypes.CRIT, t.getX(), t.getY(0.6), t.getZ(), 6, 0.2, 0.2, 0.2, 0.2);
        play(SoundEvents.PLAYER_ATTACK_STRONG, 1.0f, 1.4f);
        combatChat();
    }

    public void doKick(ServerLevel sl, LivingEntity t) {
        meleeCooldown = 20;
        if (onGround()) {
            getJumpControl().jump();
        }
        hit(sl, t, SunnyConfig.get().kickDamage);
        shove(t, 1.1);
        sl.sendParticles(ParticleTypes.POOF, t.getX(), t.getY(0.4), t.getZ(), 8, 0.2, 0.2, 0.2, 0.05);
        play(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.0f, 1.3f);
        combatChat();
    }

    public void doBeam(ServerLevel sl, LivingEntity t) {
        SunnyConfig c = SunnyConfig.get();
        beamCooldown = c.beamCooldownTicks;
        Vec3 from = getEyePosition().add(0, -0.1, 0);
        Vec3 to = t.getBoundingBox().getCenter();
        Vec3 diff = to.subtract(from);
        int steps = Math.max(3, (int) (diff.length() * 3));
        for (int i = 0; i <= steps; i++) {
            Vec3 p = from.add(diff.scale(i / (double) steps));
            sl.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 1, 0, 0, 0, 0.0);
            if (i % 3 == 0) {
                sl.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0.0);
            }
        }
        hit(sl, t, c.beamDamage);
        t.igniteForSeconds(c.beamFireSeconds);
        play(SoundEvents.BLAZE_SHOOT, 0.8f, 1.7f);
        combatChat();
    }

    public void doBurst(ServerLevel sl) {
        SunnyConfig c = SunnyConfig.get();
        burstCooldown = c.burstCooldownTicks;
        for (Mob m : sl.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(c.burstRadius))) {
            if (isHostileTarget(m)) {
                hit(sl, m, c.burstDamage);
                m.igniteForSeconds(5.0f);
                shove(m, 1.2);
            }
        }
        for (int i = 0; i < 48; i++) {
            double a = i * (Math.PI * 2.0 / 48.0);
            sl.sendParticles(ParticleTypes.FLAME, getX() + Math.cos(a) * c.burstRadius * 0.9, getY() + 0.3,
                    getZ() + Math.sin(a) * c.burstRadius * 0.9, 1, 0.0, 0.05, 0.0, 0.02);
        }
        sl.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.5, getZ(), 2, 0.5, 0.3, 0.5, 0.0);
        play(SoundEvents.BLAZE_SHOOT, 1.2f, 0.6f);
        say("Calor forte!");
    }

    // ============================================================ utilidades v1.1

    public boolean isStay() {
        return stay;
    }

    public boolean isCombatOn() {
        return combatOn;
    }

    public int getSunLevel() {
        return sunLevel;
    }

    public void setStay(boolean v) {
        stay = v;
        if (v) {
            getNavigation().stop();
        } else if (sitting) {
            setSitting(false);
        }
    }

    public boolean isSitting() {
        return sitting;
    }

    /** Senta (pose de sentado, fica parado) ou levanta. */
    public void setSitting(boolean v) {
        if (v && !getPassengers().isEmpty()) {
            return;
        }
        sitting = v;
        setPose(v ? Pose.SITTING : Pose.STANDING);
        if (v) {
            stay = true;
            getNavigation().stop();
            setTarget(null);
        }
    }

    public void setCombatOn(boolean v) {
        combatOn = v;
        if (!v) {
            setTarget(null);
        }
    }

    public boolean toggleLight(boolean on) {
        lightEnabled = on;
        return lightEnabled;
    }

    /** Mostra a fala na caixa do topo e tambem no chat (resposta completa). */
    public void reply(String raw) {
        ServerPlayer owner = getOwnerPlayer();
        if (owner == null) {
            return;
        }
        String full = raw.replace("{player}", owner.getName().getString());
        String shortLine = full.length() > 110 ? full.substring(0, 107) + "..." : full;
        say(shortLine);
        if (SunnyConfig.get().chatEchoReplies) {
            owner.sendSystemMessage(Component.literal("Sunny » ").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(full).withStyle(ChatFormatting.YELLOW)));
        }
        com.sunnymod.voice.SunnyVoice.speak(this, owner, full);
    }

    public String statusLine() {
        return "Amizade " + friendship + " de " + MAX_FRIENDSHIP + ", nível solar " + sunLevel + " de "
                + SunnyConfig.get().maxSunLevel + ", vida " + Math.round(getHealth()) + " de " + Math.round(getMaxHealth()) + ".";
    }

    public void healOwner(ServerPlayer o) {
        SunnyConfig c = SunnyConfig.get();
        if (friendship < c.healMinFriendship) {
            reply("Ainda não tenho energia para curar. Precisamos de amizade " + c.healMinFriendship
                    + " (agora é " + friendship + "). Dê presentes!");
            return;
        }
        if (healCd > 0) {
            reply("Estou recarregando o sol! Faltam " + healCd + " segundos.");
            return;
        }
        healCd = c.healCooldownSeconds;
        o.heal((float) c.healAmount);
        ServerLevel sl = (ServerLevel) level();
        sl.sendParticles(ParticleTypes.HEART, o.getX(), o.getY() + 1.2, o.getZ(), 8, 0.4, 0.5, 0.4, 0.02);
        sl.sendParticles(ParticleTypes.END_ROD, o.getX(), o.getY() + 1.0, o.getZ(), 12, 0.4, 0.6, 0.4, 0.03);
        play(SoundEvents.PLAYER_LEVELUP, 0.8f, 1.6f);
        reply("Raio de cura enviado, {player}! Melhor agora?");
    }

    public void bringFood(ServerPlayer o) {
        SunnyConfig c = SunnyConfig.get();
        if (friendship < c.foodMinFriendship) {
            reply("Ainda não sei onde achar comida boa. Amizade " + c.foodMinFriendship + " e eu arrumo um lanche!");
            return;
        }
        if (foodCd > 0) {
            reply("Acabei de dar comida! Espere mais " + foodCd + " segundos.");
            return;
        }
        foodCd = c.foodCooldownSeconds;
        giveGift((ServerLevel) level(), o, true);
    }

    public void sonar(ServerPlayer o, int radius) {
        if (sonarCd > 0) {
            reply("Estou recarregando o sonar... " + sonarCd + " segundos.");
            return;
        }
        sonarCd = SunnyConfig.get().sonarCooldownSeconds;
        if (!scanOres((ServerLevel) level(), o, radius, true)) {
            reply("Não achei nenhum minério escondido por perto, {player}. Vamos cavar mais fundo!");
        }
    }

    /** Conta uma historia da config, uma fala de cada vez. */
    public void tellStory() {
        SunnyConfig c = SunnyConfig.get();
        if (!storyQueue.isEmpty()) {
            reply("Calma, ainda estou contando a história! Já já eu termino.");
            return;
        }
        SunnyConfig.Story st = c.stories.get(random.nextInt(c.stories.size()));
        storyQueue.clear();
        storyQueue.addAll(st.lines);
        String title = st.title == null ? "" : st.title.trim();
        say(title.isEmpty() ? "Ouça com atenção, {player}!" : "Vou contar: " + title + ". Ouça com atenção, {player}!");
        storyTimer = c.storyLineSeconds;
    }

    private void tickStory() {
        if (storyQueue.isEmpty()) {
            return;
        }
        if (storyTimer > 0) {
            storyTimer--;
            return;
        }
        String line = storyQueue.poll();
        if (line != null) {
            say(line);
            ServerLevel sl = (ServerLevel) level();
            sl.sendParticles(ParticleTypes.NOTE, getX(), getY() + 1.6, getZ(), 2, 0.3, 0.2, 0.3, 1.0);
        }
        storyTimer = SunnyConfig.get().storyLineSeconds;
    }

    /** Traz para perto do dono os itens soltos no chao num raio em volta dele. */
    public void fetchItems(ServerPlayer o) {
        SunnyConfig c = SunnyConfig.get();
        if (fetchCd > 0) {
            reply("Estou de volta já! Espere mais " + fetchCd + " segundos para eu buscar de novo.");
            return;
        }
        ServerLevel sl = (ServerLevel) level();
        if (o.level() != sl) {
            reply("Não consigo buscar itens agora, {player}, estamos em lugares diferentes.");
            return;
        }
        AABB box = o.getBoundingBox().inflate(c.fetchRadius);
        List<ItemEntity> items = sl.getEntitiesOfClass(ItemEntity.class, box, e -> e.isAlive() && !e.getItem().isEmpty());
        if (items.isEmpty()) {
            reply("Não vi nenhum item solto por perto, {player}.");
            return;
        }
        fetchCd = c.fetchCooldownSeconds;
        int moved = 0;
        for (ItemEntity it : items) {
            if (moved >= c.fetchMaxItems) {
                break;
            }
            sl.sendParticles(ParticleTypes.END_ROD, it.getX(), it.getY() + 0.3, it.getZ(), 4, 0.15, 0.15, 0.15, 0.02);
            it.setPos(o.getX() + (random.nextDouble() - 0.5) * 1.5, o.getY() + 0.5, o.getZ() + (random.nextDouble() - 0.5) * 1.5);
            it.setDeltaMovement(0.0, 0.15, 0.0);
            it.setPickUpDelay(10);
            moved++;
        }
        sl.sendParticles(ParticleTypes.HEART, getX(), getY() + 1.1, getZ(), 4, 0.3, 0.3, 0.3, 0.02);
        play(SoundEvents.ALLAY_ITEM_GIVEN, 1.0f, 1.2f);
        reply(moved == 1 ? "Peguei 1 item e trouxe para você, {player}!"
                : "Peguei " + moved + " itens e trouxe tudo para você, {player}!");
    }

    /** Modo farol: luz maxima por um tempo, mesmo de dia. */
    public void farolMode() {
        SunnyConfig c = SunnyConfig.get();
        if (farolLeft > 0) {
            farolLeft = c.farolSeconds;
            reply("Farol renovado! Mais " + c.farolSeconds + " segundos de luz máxima!");
            return;
        }
        farolLeft = c.farolSeconds;
        ServerLevel sl = (ServerLevel) level();
        sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.0, getZ(), 30, 0.5, 0.6, 0.5, 0.05);
        play(SoundEvents.BEACON_ACTIVATE, 1.0f, 1.8f);
        updateLight(sl);
        reply("Modo farol ligado! Luz máxima por " + c.farolSeconds + " segundos!");
    }

    private void tickFarol(ServerLevel sl) {
        if (farolLeft <= 0) {
            return;
        }
        farolLeft--;
        sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.9, getZ(), 3, 0.3, 0.2, 0.3, 0.02);
        if (farolLeft == 0) {
            play(SoundEvents.BEACON_DEACTIVATE, 0.8f, 1.8f);
            say("O modo farol acabou. Voltei ao brilho normal!");
        } else if (farolLeft == 10) {
            say("Mais 10 segundos de farol!");
        }
    }

    /** Aviso de bateria: avisa sozinho quando a vida ou a fome do dono esta baixa. */
    private void batteryWarning(ServerPlayer o) {
        SunnyConfig c = SunnyConfig.get();
        if (o.isCreative() || o.isSpectator() || !o.isAlive()) {
            return;
        }
        int hp = Math.round(o.getHealth());
        int food = o.getFoodData().getFoodLevel();
        if (hp <= c.batteryHealthLimit && batteryHealthCd <= 0) {
            batteryHealthCd = c.batteryWarnCooldownSeconds;
            batteryAlert(o, SunnyTalk.random(c.lowHealthLines, random) + " (Vida: " + halves(hp) + " de 10 corações)");
            return;
        }
        if (food <= c.batteryFoodLimit && batteryFoodCd <= 0) {
            batteryFoodCd = c.batteryWarnCooldownSeconds * 2;
            batteryAlert(o, SunnyTalk.random(c.hungryLines, random) + " (Fome: " + halves(food) + " de 10)");
        }
    }

    private static String halves(int points) {
        return points % 2 == 0 ? String.valueOf(points / 2) : (points / 2) + ",5";
    }

    private void batteryAlert(ServerPlayer o, String text) {
        say(text);
        play(SoundEvents.NOTE_BLOCK_PLING.value(), 1.0f, 0.7f);
        o.sendSystemMessage(Component.literal("Sunny  ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(text.replace("{player}", o.getName().getString())).withStyle(ChatFormatting.RED)));
    }

    /** Resposta ao "Sunny, bateria": mostra a vida e a fome do dono. */
    public void batteryReport(ServerPlayer o) {
        reply("Sua bateria, {player}: vida " + halves(Math.round(o.getHealth())) + " de 10 corações e fome "
                + halves(o.getFoodData().getFoodLevel()) + " de 10.");
    }

    public void dance() {
        ServerLevel sl = (ServerLevel) level();
        if (onGround()) {
            getJumpControl().jump();
        }
        sl.sendParticles(ParticleTypes.NOTE, getX(), getY() + 1.6, getZ(), 6, 0.4, 0.3, 0.4, 1.0);
        play(SoundEvents.ALLAY_AMBIENT_WITH_ITEM, 1.0f, 1.6f);
    }

    private boolean ownerHasAmulet(ServerPlayer o) {
        var inv = o.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(ModItems.SUN_AMULET)) {
                return true;
            }
        }
        return false;
    }

    /** Acha o Sunny vivo de um jogador em qualquer dimensao. */
    public static SunnyEntity findFor(ServerPlayer owner) {
        MinecraftServer server = owner.level().getServer();
        for (ServerLevel l : server.getAllLevels()) {
            List<? extends SunnyEntity> found = l.getEntities(EntityTypeTest.forClass(SunnyEntity.class),
                    s -> s.isOwnedBy(owner) && s.isAlive());
            if (!found.isEmpty()) {
                return found.get(0);
            }
        }
        return null;
    }

    // ----------------------------------------------------------- movimento

    public void teleportNear(Player o) {
        double ox = getX();
        double oy = getY();
        double oz = getZ();
        for (int i = 0; i < 12; i++) {
            setPos(o.getX() + (random.nextDouble() - 0.5) * 4.0, o.getY(), o.getZ() + (random.nextDouble() - 0.5) * 4.0);
            if (level().noCollision(this)) {
                getNavigation().stop();
                resetFallDistance();
                return;
            }
        }
        setPos(ox, oy, oz);
        setPos(o.getX(), o.getY(), o.getZ());
        getNavigation().stop();
        resetFallDistance();
    }

    // ---- pulo montado (barra de espaco, como nos cavalos)

    @Override
    public void onPlayerJump(int power) {
    }

    @Override
    public boolean canJump() {
        return true;
    }

    @Override
    public void handleStartJump(int power) {
        if (!onGround() || power <= 0) {
            return;
        }
        float scale = power >= 90 ? 1.0f : 0.4f + 0.4f * power / 90.0f;
        jumpFromGround(); // pulo normal do jogo (ja marca o impulso sozinho)
        Vec3 dm = getDeltaMovement();
        setDeltaMovement(dm.x, SunnyConfig.get().rideJumpPower * scale, dm.z);
        play(SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, 0.8f, 1.8f);
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.1, getZ(), 6, 0.3, 0.05, 0.3, 0.02);
        }
    }

    @Override
    public void handleStopJump() {
    }

    public int getJumpCooldown() {
        return 0;
    }

    // ---- montaria (os nomes/assinaturas abaixo seguem o sistema de montaria do jogo)

    @Override
    public LivingEntity getControllingPassenger() {
        Entity first = getFirstPassenger();
        return first instanceof Player p ? p : null;
    }

    protected void tickRidden(Player player, Vec3 travelVector) {
        this.setRot(player.getYRot(), player.getXRot() * 0.5f);
        this.yRotO = this.yBodyRot = this.yHeadRot = this.getYRot();
    }

    protected Vec3 getRiddenInput(Player player, Vec3 travelVector) {
        float sideways = player.xxa * 0.5f;
        float forward = player.zza;
        if (forward <= 0.0f) {
            forward *= 0.25f;
        }
        return new Vec3(sideways, 0.0, forward);
    }

    protected float getRiddenSpeed(Player player) {
        return (float) (getAttributeValue(Attributes.MOVEMENT_SPEED) * SunnyConfig.get().ridingSpeedMultiplier);
    }

    // ------------------------------------------------------------ invocar

    public static void summonFor(ServerPlayer owner, ServerLevel level) {
        MinecraftServer server = level.getServer();
        SunnyEntity existing = null;
        for (ServerLevel l : server.getAllLevels()) {
            List<? extends SunnyEntity> found = l.getEntities(EntityTypeTest.forClass(SunnyEntity.class),
                    s -> s.isOwnedBy(owner) && s.isAlive());
            if (!found.isEmpty()) {
                existing = found.get(0);
                break;
            }
        }

        SunnyEntity sunny;
        boolean first = false;
        if (existing != null && existing.level() == level) {
            sunny = existing;
            sunny.stopRiding();
            sunny.teleportNear(owner);
        } else {
            sunny = new SunnyEntity(SunnyMod.SUNNY, level);
            if (existing != null) {
                sunny.copyStateFrom(existing);
                existing.discard();
            } else {
                first = true;
            }
            sunny.setOwner(owner);
            sunny.setCustomName(Component.literal("Sunny"));
            sunny.setCustomNameVisible(true);
            sunny.setPos(owner.getX(), owner.getY(), owner.getZ());
            sunny.teleportNear(owner);
            sunny.setHealth(sunny.getMaxHealth());
            level.addFreshEntity(sunny);
        }
        level.sendParticles(ParticleTypes.FLAME, sunny.getX(), sunny.getY() + 0.8, sunny.getZ(), 25, 0.4, 0.5, 0.4, 0.03);
        level.sendParticles(ParticleTypes.END_ROD, sunny.getX(), sunny.getY() + 0.8, sunny.getZ(), 15, 0.4, 0.5, 0.4, 0.05);
        level.playSound(null, sunny.getX(), sunny.getY(), sunny.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.NEUTRAL, 0.8f, 1.6f);
        SunnyConfig c = SunnyConfig.get();
        sunny.say(first ? SunnyTalk.random(c.firstMeetLines, sunny.random) : "Cheguei, {player}! Vamos nessa!");
    }
}
