package com.sunnymod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SunnyMod implements ModInitializer {
    public static final String MOD_ID = "sunny";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static EntityType<SunnyEntity> SUNNY;

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        SunnyConfig.load();

        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id("sunny"));
        SUNNY = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
                EntityType.Builder.of(SunnyEntity::new, MobCategory.CREATURE)
                        .sized(0.6f, 1.8f)      // tamanho "normal"; o encolhimento vem do atributo scale
                        .fireImmune()
                        .clientTrackingRange(10)
                        .build(key));
        FabricDefaultAttributeRegistry.register(SUNNY, SunnyEntity.createAttributes());

        ModItems.register();
        SunnyChat.register();
        com.sunnymod.voice.SunnyVoice.register();
        LOGGER.info("Sunny carregado! Seu companheiro mais util do jogo.");
    }
}
