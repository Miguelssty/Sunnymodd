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

    /** Fala reconhecida pelo microfone (Simple Voice Chat). Mesma logica do chat. Chamar na thread do jogo. */
    public static void handleVoice(ServerPlayer sender, String raw) {
        if (raw == null || raw.isBlank()) {
            return;
        }
        try {
            process(sender, raw, true);
        } catch (Throwable t) {
            SunnyMod.LOGGER.warn("Erro ao processar fala para o Sunny", t);
        }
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
        process(sender, raw, false);
    }

    /** O reconhecimento de voz escreve "Sunny" de varios jeitos; aceitamos as variantes mais comuns. */
    private static final String[] VOICE_NAMES = {"sunny", "suni", "sunni", "sani", "sanni", "sanny", "soni", "sonny", "sunnie", "suny"};

    private static void process(ServerPlayer sender, String raw, boolean voice) {
        SunnyConfig c = SunnyConfig.get();
        SunnyEntity sunny = SunnyEntity.findFor(sender);
        if (sunny == null) {
            return;
        }
        String norm = normalize(raw);
        boolean named = voice ? has(norm, VOICE_NAMES) : has(norm, "sunny", "suni", "sunni");
        if (c.chatOnlyWhenNamed) {
            if (!named) {
                return;
            }
        } else if (!named && (sunny.level() != sender.level() || sunny.distanceToSqr(sender) > c.chatRange * c.chatRange)) {
            return;
        }
        String text = " " + norm + " ";
        for (String n : voice ? VOICE_NAMES : new String[]{"sunny", "suni", "sunni"}) {
            text = text.replace(" " + n + " ", " ");
        }
        text = text.trim();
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
        // ---- devolver presentes guardados
        if (has(t, "devolve", "devolva", "devolver", "devolve tudo", "de volta", "dropa", "drope", "dropar", "solta", "solte", "largar", "larga")) {
            s.giveBackItems(p);
            return;
        }
        // ---- sentar / levantar
        if (has(t, "senta", "sentar", "sente", "senta ai", "senta aqui", "fica parado", "ficar parado", "fique parado")) {
            s.setSitting(true);
            if (s.isSitting()) {
                s.reply("Sentadinho aqui, {player}! Diga 'Sunny levanta' quando quiser.");
            } else {
                s.reply("Não consigo sentar com você em cima de mim!");
            }
            return;
        }
        if (has(t, "levanta", "levante", "levantar", "em pe")) {
            if (s.isSitting()) {
                s.setStay(false);
                s.reply("Em pé de novo! Vou te seguir, {player}.");
            } else {
                s.reply("Eu já estou em pé, {player}!");
            }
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
        if (has(t, "modo farol", "farol")) {
            s.farolMode();
            return;
        }
        if (has(t, "bateria", "minha bateria", "como estou", "minha vida")) {
            s.batteryReport(p);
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
        if (has(t, "bioma", "biomas", "biome")) {
            s.reply(biomeLine(sl, p));
            return;
        }
        if (has(t, "onde e minha casa", "onde fica minha casa", "minha casa", "minha cama", "onde durmo", "onde eu durmo", "onde e minha base")) {
            s.reply(bedLine(p));
            return;
        }
        if (has(t, "onde estou", "coordenadas", "coordenada", "posicao", "onde estamos", "localizacao")) {
            String dim = sl.dimension() == Level.NETHER ? "no Nether" : sl.dimension() == Level.END ? "no Fim" : "no Overworld";
            s.reply("Estamos " + dim + ", em X " + p.getBlockX() + ", Y " + p.getBlockY() + ", Z " + p.getBlockZ() + ".");
            return;
        }
        if (has(t, "historia", "historias", "conto", "contos", "estoria", "narra uma historia")) {
            s.tellStory();
            return;
        }
        if (has(t, "pega isso", "pega os itens", "pega item", "pega itens", "pega as coisas", "pega tudo", "pegar itens",
                "busca item", "busca itens", "buscar item", "buscar itens", "traz os itens", "traz isso", "recolhe", "recolher")) {
            s.fetchItems(p);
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

    private static final java.util.Map<String, String> BIOMES = new java.util.HashMap<>();

    static {
        String[][] b = {
                {"plains", "Planície"}, {"sunflower_plains", "Planície de Girassóis"}, {"forest", "Floresta"},
                {"flower_forest", "Floresta de Flores"}, {"birch_forest", "Floresta de Bétulas"},
                {"old_growth_birch_forest", "Floresta de Bétulas Antigas"}, {"dark_forest", "Floresta Sombria"},
                {"pale_garden", "Jardim Pálido"}, {"cherry_grove", "Bosque de Cerejeiras"},
                {"taiga", "Taiga"}, {"snowy_taiga", "Taiga Nevada"}, {"old_growth_pine_taiga", "Taiga de Pinheiros Antigos"},
                {"old_growth_spruce_taiga", "Taiga de Abetos Antigos"}, {"desert", "Deserto"}, {"savanna", "Savana"},
                {"savanna_plateau", "Platô da Savana"}, {"windswept_savanna", "Savana Ventosa"}, {"badlands", "Badlands"},
                {"eroded_badlands", "Badlands Erodido"}, {"wooded_badlands", "Badlands Arborizado"},
                {"jungle", "Selva"}, {"sparse_jungle", "Selva Esparsa"}, {"bamboo_jungle", "Selva de Bambu"},
                {"swamp", "Pântano"}, {"mangrove_swamp", "Pântano de Mangue"}, {"beach", "Praia"},
                {"snowy_beach", "Praia Nevada"}, {"stony_shore", "Costa Rochosa"}, {"river", "Rio"},
                {"frozen_river", "Rio Congelado"}, {"ocean", "Oceano"}, {"deep_ocean", "Oceano Profundo"},
                {"cold_ocean", "Oceano Frio"}, {"deep_cold_ocean", "Oceano Frio Profundo"},
                {"lukewarm_ocean", "Oceano Morno"}, {"deep_lukewarm_ocean", "Oceano Morno Profundo"},
                {"warm_ocean", "Oceano Quente"}, {"frozen_ocean", "Oceano Congelado"},
                {"deep_frozen_ocean", "Oceano Congelado Profundo"}, {"mushroom_fields", "Ilha de Cogumelos"},
                {"snowy_plains", "Planície Nevada"}, {"ice_spikes", "Picos de Gelo"}, {"meadow", "Campina"},
                {"grove", "Bosque Nevado"}, {"snowy_slopes", "Encostas Nevadas"}, {"frozen_peaks", "Picos Congelados"},
                {"jagged_peaks", "Picos Pontiagudos"}, {"stony_peaks", "Picos Rochosos"},
                {"windswept_hills", "Colinas Ventosas"}, {"windswept_gravelly_hills", "Colinas de Cascalho Ventosas"},
                {"windswept_forest", "Floresta Ventosa"}, {"dripstone_caves", "Cavernas de Espeleotemas"},
                {"lush_caves", "Cavernas Exuberantes"}, {"deep_dark", "Fundo Sombrio"},
                {"nether_wastes", "Ermos do Nether"}, {"soul_sand_valley", "Vale de Areia das Almas"},
                {"crimson_forest", "Floresta Carmesim"}, {"warped_forest", "Floresta Distorcida"},
                {"basalt_deltas", "Deltas de Basalto"}, {"the_end", "O Fim"}, {"end_highlands", "Terras Altas do Fim"},
                {"end_midlands", "Terras Médias do Fim"}, {"small_end_islands", "Pequenas Ilhas do Fim"},
                {"end_barrens", "Ermos do Fim"}, {"the_void", "O Vazio"}
        };
        for (String[] e : b) {
            BIOMES.put(e[0], e[1]);
        }
    }

    private static String biomeLine(ServerLevel sl, ServerPlayer p) {
        var holder = sl.getBiome(p.blockPosition());
        String id = holder.unwrapKey().map(Object::toString).orElse("");
        // ResourceKey.toString() = "ResourceKey[minecraft:worldgen/biome / minecraft:plains]"
        int i = id.lastIndexOf(" / ");
        if (i >= 0) {
            id = id.substring(i + 3).replace("]", "").trim();
        }
        String path = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
        if (path.isEmpty()) {
            return "Hmm, não consegui descobrir o bioma daqui.";
        }
        String name = BIOMES.get(path);
        if (name == null) {
            name = path.replace('_', ' ');
        }
        return "Estamos em: " + name + "!";
    }

    private static String bedLine(ServerPlayer p) {
        var cfg = p.getRespawnConfig();
        if (cfg == null) {
            return "Você ainda não tem uma cama! Durma numa para marcar sua casa, {player}.";
        }
        var data = cfg.respawnData();
        var pos = data.pos();
        var dim = data.dimension();
        String where = dim == Level.NETHER ? "no Nether" : dim == Level.END ? "no Fim" : "no Overworld";
        return "Sua casa fica " + where + ", em X " + pos.getX() + ", Y " + pos.getY() + ", Z " + pos.getZ() + ".";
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
                "• senta / levanta: sentar e ficar parado",
                "• ataca / pacífico: ligar ou desligar a luta",
                "• me cura / tô com fome: cura e comida (precisam de amizade)",
                "• acha minério: sonar de minérios escondidos",
                "• ilumina / apaga: liga ou desliga minha luz",
                "• modo farol: luz máxima por 1 minuto; bateria: mostra sua vida e fome",
                "• que horas são / clima / onde estou",
                "• que bioma é esse / onde é minha casa (cama)",
                "• dica / curiosidade / piada / dança / status",
                "• conta uma história / pega isso (traz itens do chão)",
                "• devolve: largo no chão os presentes que você dropou pra mim",
                "• ou converse comigo sobre qualquer coisa!"
        };
        for (String l : lines) {
            p.sendSystemMessage(Component.literal(l).withStyle(ChatFormatting.YELLOW));
        }
    }
}
