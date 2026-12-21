package com.sunnymod.voice;

import com.google.gson.Gson;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.sunnymod.SunnyChat;
import com.sunnymod.SunnyConfig;
import com.sunnymod.SunnyEntity;
import com.sunnymod.SunnyMod;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Conversa por voz com o Sunny (precisa do mod Simple Voice Chat). So funciona para quem LIGOU com o comando
 * /sunnyvoz ligar. Fluxo: microfone -> reconhecimento de fala -> mesma logica do chat -> Sunny responde falando.
 * Esta classe nao usa a API do Voice Chat (so o plugin usa), entao o mod funciona normalmente sem ele.
 */
public final class SunnyVoice {
    private SunnyVoice() {
    }

    /** Implementado pelo plugin do Simple Voice Chat. */
    public interface Backend {
        void play(SunnyEntity sunny, short[] pcm48k);
    }

    public static volatile Backend backend;
    private static volatile MinecraftServer server;
    private static final Set<UUID> ENABLED = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Long> LAST_REQUEST = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> MUTED_UNTIL = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_WARN = new ConcurrentHashMap<>();
    private static final Gson GSON = new Gson();
    private static final ExecutorService POOL = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "sunny-voice");
        t.setDaemon(true);
        return t;
    });

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("sunny_voice_players.json");
    }

    public static void register() {
        try {
            Path p = file();
            if (Files.exists(p)) {
                String[] ids = GSON.fromJson(Files.readString(p), String[].class);
                if (ids != null) {
                    for (String s : ids) {
                        ENABLED.add(UUID.fromString(s));
                    }
                }
            }
        } catch (Exception e) {
            SunnyMod.LOGGER.warn("Nao consegui ler sunny_voice_players.json", e);
        }
        ServerLifecycleEvents.SERVER_STARTED.register(s -> server = s);
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> server = null);
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            registerCommand(dispatcher, "sunnyvoz");
            registerCommand(dispatcher, "sunnyvoice");
        });
    }

    private static void save() {
        try {
            List<String> ids = ENABLED.stream().map(UUID::toString).toList();
            Files.writeString(file(), GSON.toJson(ids));
        } catch (Exception e) {
            SunnyMod.LOGGER.warn("Nao consegui salvar sunny_voice_players.json", e);
        }
    }

    public static boolean isEnabled(UUID id) {
        return ENABLED.contains(id);
    }

    // ------------------------------------------------------------ comandos

    private static void registerCommand(CommandDispatcher<CommandSourceStack> d, String name) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal(name);
        root.then(Commands.literal("ligar").executes(c -> turn(c, true)));
        root.then(Commands.literal("on").executes(c -> turn(c, true)));
        root.then(Commands.literal("desligar").executes(c -> turn(c, false)));
        root.then(Commands.literal("off").executes(c -> turn(c, false)));
        root.then(Commands.literal("status").executes(SunnyVoice::status));
        root.then(Commands.literal("testar").executes(SunnyVoice::test));
        root.executes(SunnyVoice::status);
        d.register(root);
    }

    private static int turn(CommandContext<CommandSourceStack> c, boolean on) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        if (on) {
            if (!SunnyConfig.get().voiceEnabled) {
                c.getSource().sendFailure(Component.literal("A conversa por voz está desligada na config do servidor (voiceEnabled)."));
                return 0;
            }
            if (backend == null) {
                c.getSource().sendFailure(Component.literal(
                        "O mod Simple Voice Chat não está instalado (ou não carregou). Instale o Voice Chat no servidor e no seu jogo."));
                return 0;
            }
            ENABLED.add(p.getUUID());
            save();
            c.getSource().sendSuccess(() -> Component.literal(
                    "Voz do Sunny LIGADA! Fale perto dele começando com \"Sunny, ...\" (ex.: Sunny, fica aqui). "
                            + "Teste a voz dele com /sunnyvoz testar.").withStyle(ChatFormatting.GOLD), false);
        } else {
            ENABLED.remove(p.getUUID());
            save();
            c.getSource().sendSuccess(() -> Component.literal("Voz do Sunny desligada.").withStyle(ChatFormatting.YELLOW), false);
        }
        return 1;
    }

    private static int status(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        SunnyConfig cfg = SunnyConfig.get();
        String s = "Voz do Sunny: " + (isEnabled(p.getUUID()) ? "LIGADA" : "desligada")
                + " | Simple Voice Chat: " + (backend != null ? "ok" : "não encontrado")
                + " | reconhecimento: " + (cfg.voiceSttUrl.isBlank() ? "não configurado" : (cfg.voiceSttApiKey.isBlank() && cfg.voiceSttUrl.contains("openai.com") ? "falta a chave" : "ok"))
                + " | voz dele: " + ("api".equalsIgnoreCase(cfg.voiceTtsMode) ? "serviço online" : "própria (fofinha)")
                + ". Use /sunnyvoz ligar ou /sunnyvoz desligar.";
        c.getSource().sendSuccess(() -> Component.literal(s).withStyle(ChatFormatting.YELLOW), false);
        return 1;
    }

    private static int test(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        SunnyEntity s = SunnyEntity.findFor(p);
        if (s == null) {
            c.getSource().sendFailure(Component.literal("Invoque o Sunny primeiro (Medalhão)."));
            return 0;
        }
        if (backend == null) {
            c.getSource().sendFailure(Component.literal("Simple Voice Chat não encontrado."));
            return 0;
        }
        speakNow(s, p, "Oi, " + p.getName().getString() + "! Eu sou o Sunny. Que bom conversar com você!");
        return 1;
    }

    // ------------------------------------------------------------ ouvir

    /** Chamado pelo plugin (thread do Voice Chat) quando o jogador terminou de falar. */
    public static void onUtterance(ServerPlayer sp, short[] pcm48k) {
        SunnyConfig c = SunnyConfig.get();
        MinecraftServer srv = server;
        UUID id = sp.getUUID();
        if (!c.voiceEnabled || srv == null || !ENABLED.contains(id)) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now < MUTED_UNTIL.getOrDefault(id, 0L)) {
            return; // o Sunny esta falando: nao deixa ele ouvir a propria voz
        }
        Long last = LAST_REQUEST.get(id);
        if (last != null && now - last < c.voiceCooldownMs) {
            return;
        }
        LAST_REQUEST.put(id, now);
        srv.execute(() -> {
            SunnyEntity s = SunnyEntity.findFor(sp);
            double r = c.voiceHearRange;
            if (s == null || s.level() != sp.level() || s.distanceToSqr(sp) > r * r) {
                return;
            }
            POOL.execute(() -> recognize(srv, sp, pcm48k));
        });
    }

    private static void recognize(MinecraftServer srv, ServerPlayer sp, short[] pcm) {
        SunnyConfig c = SunnyConfig.get();
        try {
            if (c.voiceSttUrl.isBlank()) {
                warn(srv, sp, "Voz: configure voiceSttUrl e voiceSttApiKey em config/sunny.json para ele entender sua fala.");
                return;
            }
            if (c.voiceSttApiKey.isBlank() && c.voiceSttUrl.contains("openai.com")) {
                warn(srv, sp, "Voz: falta a chave (voiceSttApiKey) em config/sunny.json para o reconhecimento de fala.");
                return;
            }
            String text = VoiceApi.transcribe(c.voiceSttUrl, c.voiceSttApiKey, c.voiceSttModel, c.voiceLanguage, pcm, c.voiceTimeoutSeconds);
            if (text == null || text.isBlank()) {
                return;
            }
            srv.execute(() -> {
                if (c.voiceShowTranscript) {
                    sp.sendSystemMessage(Component.literal("🎤 " + text).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
                }
                SunnyChat.handleVoice(sp, text);
            });
        } catch (Exception e) {
            SunnyMod.LOGGER.warn("Falha no reconhecimento de voz: {}", e.toString());
            warn(srv, sp, "Voz: não consegui entender o áudio (erro no reconhecimento). Veja o log do jogo.");
        }
    }

    private static void warn(MinecraftServer srv, ServerPlayer sp, String msg) {
        long now = System.currentTimeMillis();
        Long last = LAST_WARN.get(sp.getUUID());
        if (last != null && now - last < 30000) {
            return;
        }
        LAST_WARN.put(sp.getUUID(), now);
        srv.execute(() -> sp.sendSystemMessage(Component.literal(msg).withStyle(ChatFormatting.RED)));
    }

    // ------------------------------------------------------------ falar

    /** Chamado pelo Sunny quando responde: so fala para quem ligou a voz. */
    public static void speak(SunnyEntity sunny, ServerPlayer owner, String text) {
        if (backend == null || !SunnyConfig.get().voiceEnabled || !ENABLED.contains(owner.getUUID())) {
            return;
        }
        speakNow(sunny, owner, text);
    }

    private static void speakNow(SunnyEntity sunny, ServerPlayer owner, String text) {
        MinecraftServer srv = server;
        if (srv == null || text == null || text.isBlank()) {
            return;
        }
        SunnyConfig c = SunnyConfig.get();
        String clean = text.replaceAll("[\\p{So}\\p{Cs}•»«*_#]", "").trim();
        if (clean.length() > c.voiceMaxChars) {
            clean = clean.substring(0, c.voiceMaxChars);
        }
        final String say = clean;
        POOL.execute(() -> {
            short[] pcm = null;
            if ("api".equalsIgnoreCase(c.voiceTtsMode) && !c.voiceTtsUrl.isBlank()) {
                try {
                    String key = c.voiceTtsApiKey.isBlank() ? c.voiceSttApiKey : c.voiceTtsApiKey;
                    pcm = VoiceApi.synthesize(c.voiceTtsUrl, key, c.voiceTtsModel, c.voiceTtsVoice,
                            c.voiceTtsInstructions, say, c.voiceTimeoutSeconds);
                } catch (Exception e) {
                    SunnyMod.LOGGER.warn("Falha na voz online do Sunny, usando a voz propria: {}", e.toString());
                }
            }
            if (pcm == null) {
                pcm = CuteVoice.synth(say, c.voicePitch, c.voiceVolume);
            }
            if (pcm.length == 0) {
                return;
            }
            final short[] out = pcm;
            MUTED_UNTIL.put(owner.getUUID(), System.currentTimeMillis() + out.length * 1000L / CuteVoice.RATE + 700L);
            srv.execute(() -> {
                Backend b = backend;
                if (b != null && sunny.isAlive()) {
                    b.play(sunny, out);
                }
            });
        });
    }
}
