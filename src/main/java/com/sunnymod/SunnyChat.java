package com.sunnymod;

import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Conversa pelo chat. Escreva (tecla T) algo com a palavra "Sunny":
 *   "Sunny, fica aqui"   "Sunny me cura"   "Sunny que horas são?"   "Sunny conta uma piada"
 * Pedidos de ajuda ("Sunny ajuda") listam tudo o que ele entende.
 * Se a IA estiver ligada na config, qualquer outra frase vai para ela (conversa livre).
 */
public final class SunnyChat {
    private SunnyChat() {
    }

    public static void register() {
        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) -> {
            try {
                onChat(sender, message.signedContent());
            } catch (Throwable t) {
                SunnyMod.LOGGER.warn("Erro ao processar mensagem para o Sunny", t);
            }
        });
    }

    private static void onChat(ServerPlayer sender, String raw) {
        SunnyConfig c = SunnyConfig.get();
        if (!c.chatEnabled || raw == null || raw.isBlank()) {
            return;
        }
        MinecraftServer server = sender.level().getServer();
        server.execute(() -> process(sender, raw));
    }

    static String normalize(String s) {
        String n = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return n.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9 ]", " ").replaceAll("\\s+", " ").trim();
    }

    private static boolean has(String text, String... keys) {
        String p = " " + text + " ";
        for (String k : keys) {
            if (p.contains(" " + k + " ")) {
                return true;
            }
        }
        return false;
    }

    private static void process(ServerPlayer sender, String raw) {
        SunnyConfig c = SunnyConfig.get();
        SunnyEntity sunny = SunnyEntity.findFor(sender);
        if (sunny == null) {
            return;
        }
        String norm = normalize(raw);
        boolean named = has(norm, "sunny", "suni", "sunni");
        if (c.chatOnlyWhenNamed) {
            if (!named) {
                return;
            }
        } else if (!named && (sunny.level() != sender.level() || sunny.distanceToSqr(sender) > c.chatRange * c.chatRange)) {
            return;
        }
        String text = (" " + norm + " ").replace(" sunny ", " ").replace(" suni ", " ").replace(" sunni ", " ").trim();
        respond(sunny, sender, raw, text);
    }

    private static void respond(SunnyEntity s, ServerPlayer p, String raw, String t) {
        SunnyConfig c = SunnyConfig.get();
        ServerLevel sl = (ServerLevel) s.level();
        var rnd = s.getRandom();

        if (t.isEmpty()) {
            s.reply(SunnyTalk.random(c.greetings, rnd));
            return;
        }
        // ---- modos
        if (has(t, "para de atacar", "nao ataca", "nao ataque", "pacifico", "sem luta", "nao lute")) {
            s.setCombatOn(false);
            s.reply("Tá bom! Vou ficar na paz e só iluminar. Diga 'Sunny ataca' para eu voltar a lutar.");
            return;
        }
        if (has(t, "ataca", "ataque", "atacar", "lute", "lutar", "luta", "protege", "proteger")) {
            s.setCombatOn(true);
            s.reply("Modo luta ligado! Ninguém mexe com o meu amigo!");
            return;
        }
        if (has(t, "fica", "fique", "ficar", "espera", "espere", "sentinela", "guarda", "guardar")) {
            s.setStay(true);
            s.reply("Combinado, {player}! Vou ficar aqui de sentinela. Diga 'Sunny vem' quando quiser.");
            return;
        }
        if (has(t, "vem", "venha", "me segue", "segue", "siga", "volta", "volte")) {
            s.setStay(false);
            if (s.distanceToSqr(p) > 36.0) {
                s.teleportNear(p);
            }
            s.reply("Já estou indo, {player}! Vou te seguir.");
            return;
        }
        // ---- utilidades
        if (has(t, "cura", "curar", "cure", "curativo", "machucado", "machucada", "ferido", "ferida")) {
            s.healOwner(p);
            return;
        }
        if (has(t, "fome", "comida", "comer", "lanche", "lanchinho", "faminto", "faminta")) {
            s.bringFood(p);
            return;
        }
        if (has(t, "hora", "horas", "horario")) {
            long dt = sl.getDayTime() % 24000L;
            int h = (int) ((dt / 1000L + 6L) % 24L);
            int m = (int) ((dt % 1000L) * 60L / 1000L);
            boolean night = dt >= 13000L && dt < 23000L;
            s.reply(String.format("Agora são %02d:%02d no mundo. %s", h, m, night ? "É noite, cuidado com os monstros!" : "Ainda é dia!"));
            return;
        }
        if (has(t, "clima", "chuva", "chover", "tempestade", "previsao")) {
            s.reply(sl.isThundering() ? "Tem tempestade com raios! Fique em lugar seguro."
                    : sl.isRaining() ? "Está chovendo agora." : "O céu está limpo, nada de chuva!");
            return;
        }
        if (has(t, "onde estou", "coordenadas", "coordenada", "posicao", "onde estamos", "localizacao")) {
            String dim = sl.dimension() == Level.NETHER ? "no Nether" : sl.dimension() == Level.END ? "no Fim" : "no Overworld";
            s.reply("Estamos " + dim + ", em X " + p.getBlockX() + ", Y " + p.getBlockY() + ", Z " + p.getBlockZ() + ".");
            return;
        }
        if (has(t, "minerio", "minerios", "diamante", "diamantes", "ouro", "ferro", "procura", "ache", "achar", "sonar", "escaneia", "escanear")) {
            s.sonar(p, c.sonarRadius);
            return;
        }
        if (has(t, "apaga", "apagar", "desliga", "sem luz")) {
            s.toggleLight(false);
            s.reply("Luz desligada. Diga 'Sunny ilumina' para eu brilhar de novo.");
            return;
        }
        if (has(t, "luz", "ilumina", "iluminar", "acende", "acender", "lanterna", "brilha")) {
            s.toggleLight(true);
            s.reply("Luz ligada! Eu ilumino sempre que estiver escuro.");
            return;
        }
        if (has(t, "danca", "dance", "dancar", "pula", "pule", "pular", "comemora")) {
            s.dance();
            s.reply("Lá lá lá! Dançar é comigo mesmo!");
            return;
        }
        if (has(t, "status", "amizade", "nivel")) {
            s.reply(s.statusLine());
            return;
        }
        if (has(t, "ajuda", "comandos", "comando", "help", "menu", "o que voce faz", "o que voce sabe")) {
            help(s, p);
            return;
        }
        if (has(t, "piada", "engracado", "me faz rir")) {
            s.reply(SunnyTalk.random(c.jokes, rnd));
            return;
        }
        if (has(t, "curiosidade", "curiosidades", "sabia")) {
            s.reply(SunnyTalk.random(c.curiosities, rnd));
            return;
        }
        if (has(t, "dica", "dicas", "ensina")) {
            s.reply(SunnyTalk.random(c.tips, rnd));
            return;
        }

        // ---- conversa livre: IA (se ligada) ou respostas por palavra-chave
        Runnable local = () -> s.reply(localAnswer(s, t));
        if (c.aiEnabled && c.aiApiKey != null && !c.aiApiKey.isBlank()) {
            SunnyAi.ask(sl.getServer(), s, p, raw, local);
        } else {
            local.run();
        }
    }

    static String localAnswer(SunnyEntity s, String t) {
        SunnyConfig c = SunnyConfig.get();
        for (SunnyConfig.Intent in : c.chatIntents) {
            if (in.keywords == null || in.replies == null || in.replies.isEmpty()) {
                continue;
            }
            for (String k : in.keywords) {
                if (k != null && has(t, normalize(k))) {
                    return SunnyTalk.random(in.replies, s.getRandom());
                }
            }
        }
        return SunnyTalk.random(c.fallbackLines, s.getRandom());
    }

    private static void help(SunnyEntity s, ServerPlayer p) {
        s.say("Escreva no chat 'Sunny, ...' e peça! Veja a lista no chat.");
        String[] lines = {
                "Fale 'Sunny' + um pedido (ex.: Sunny, fica aqui):",
                "• fica / vem: modo sentinela ou me seguir",
                "• ataca / pacífico: ligar ou desligar a luta",
                "• me cura / tô com fome: cura e comida (precisam de amizade)",
                "• acha minério: sonar de minérios escondidos",
                "• ilumina / apaga: liga ou desliga minha luz",
                "• que horas são / clima / onde estou",
                "• dica / curiosidade / piada / dança / status",
                "• ou converse comigo sobre qualquer coisa!"
        };
        for (String l : lines) {
            p.sendSystemMessage(Component.literal(l).withStyle(ChatFormatting.YELLOW));
        }
    }
}
