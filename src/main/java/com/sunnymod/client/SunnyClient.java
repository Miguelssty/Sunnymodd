package com.sunnymod.client;

import com.sunnymod.SunnyMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class SunnyClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(SunnyMod.SUNNY, SunnyRenderer::new);
    }
}
