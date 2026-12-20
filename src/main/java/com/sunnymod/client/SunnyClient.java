package com.sunnymod.client;

import com.sunnymod.SunnyMod;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import com.sunnymod.SunnyEntity;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

public class SunnyClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        registerRenderer();
    }

    /**
     * No Minecraft 26.4 o render e registrado em EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ...).
     * Como o pacote exato de BuiltInClientRegistries nao pode ser conferido na hora de escrever, a classe e
     * localizada em tempo de execucao. Se um dia der erro aqui, o log diz exatamente o que faltou.
     */
    private static void registerRenderer() {
        try {
            Object registry = findClientRegistry("ENTITY_RENDERER");
            EntityRendererProvider<SunnyEntity> provider = SunnyRenderer::new;
            Method target = null;
            for (Method m : EntityRenderers.class.getDeclaredMethods()) {
                if (m.getName().equals("register") && Modifier.isStatic(m.getModifiers()) && m.getParameterCount() == 3) {
                    target = m;
                    break;
                }
            }
            if (target == null) {
                throw new IllegalStateException("EntityRenderers.register(registro, tipo, provider) nao encontrado");
            }
            target.setAccessible(true);
            target.invoke(null, registry, SunnyMod.SUNNY, provider);
        } catch (Throwable t) {
            SunnyMod.LOGGER.error("Falha ao registrar o renderer do Sunny. Veja o README (secao 'Se der erro').", t);
            throw new RuntimeException(t);
        }
    }

    private static Object findClientRegistry(String field) throws Exception {
        List<String> bases = new ArrayList<>();
        String p = EntityRenderers.class.getPackageName();
        while (true) {
            bases.add(p);
            int i = p.lastIndexOf('.');
            if (i < 0) break;
            p = p.substring(0, i);
        }
        String[] suffixes = {"", ".registries", ".registry", ".core.registries", ".core", ".resources", ".renderer.registries"};
        List<String> tried = new ArrayList<>();
        tried.add("net.minecraft.core.registries.BuiltInClientRegistries");
        for (String b : bases) {
            for (String s : suffixes) {
                tried.add(b + s + ".BuiltInClientRegistries");
            }
        }
        for (String name : tried) {
            try {
                Class<?> c = Class.forName(name);
                return c.getField(field).get(null);
            } catch (ClassNotFoundException ignored) {
                // tenta o proximo candidato
            }
        }
        throw new ClassNotFoundException("BuiltInClientRegistries nao encontrada. Tentei: " + tried);
    }
}
