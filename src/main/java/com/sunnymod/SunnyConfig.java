package com.sunnymod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Todas as opcoes do mod. O arquivo e criado automaticamente em
 * <pasta do jogo>/config/sunny.json na primeira vez que o jogo abre.
 * Edite o arquivo, salve e reinicie o jogo para aplicar.
 */
public class SunnyConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static SunnyConfig instance = new SunnyConfig();

    // ===================== corpo =====================
    /** Tamanho do Sunny. 1.0 = tamanho de um jogador, 0.6 = pequeno e fofo (padrão agora: 1.0). */
    public double scale = 1.0;
    public double maxHealth = 40.0;
    public double moveSpeed = 0.33;
    /** Multiplicador de velocidade quando voce monta nele. */
    public double ridingSpeedMultiplier = 1.6;
    /** Sunny se cura sozinho quando esta ao ar livre. */
    public boolean healOutdoors = true;

    // ===================== luz =====================
    public boolean glowInDarkness = true;
    /** 1 a 15. */
    public int lightLevel = 13;

    // ===================== seguir =====================
    public double followStartDistance = 5.0;
    public double followStopDistance = 2.5;
    /** Se voce se afastar mais que isso, ele teleporta ate voce. */
    public double teleportDistance = 24.0;

    // ===================== combate =====================
    public boolean combatEnabled = true;
    public double enemyScanRadius = 14.0;
    public double beamDamage = 5.0;
    public double beamRange = 12.0;
    public int beamCooldownTicks = 50;
    public int beamFireSeconds = 4;
    public double punchDamage = 3.0;
    public double kickDamage = 4.5;
    /** "Calor forte": explosao de calor em volta dele. */
    public double burstDamage = 7.0;
    public double burstRadius = 4.5;
    public int burstCooldownTicks = 400;
    /** Inimigos muito perto dele pegam fogo. */
    public boolean heatAuraEnabled = true;
    public double heatAuraRadius = 3.0;
    /** Cada Coracao Solar da isso de bonus. */
    public double damagePerSunLevel = 0.25;
    public double healthPerSunLevel = 10.0;
    public int maxSunLevel = 3;
    /** Monstros que o Sunny NAO ataca (ids). */
    public List<String> ignoredEnemies = new ArrayList<>(
            List.of("minecraft:enderman", "minecraft:zombified_piglin", "minecraft:piglin"));

    // ===================== minerios =====================
    public boolean oreFinderEnabled = true;
    public int oreScanRadius = 10;
    public int oreScanIntervalSeconds = 6;
    public int oreReportCooldownSeconds = 20;
    /** Nomes: diamante, esmeralda, ouro, ferro, cobre, redstone, lápis-lazúli, carvão, detritos antigos */
    public List<String> oresToReport = new ArrayList<>(List.of(
            "diamante", "esmeralda", "ouro", "ferro", "cobre", "redstone", "lápis-lazúli", "detritos antigos"));

    // ===================== conversa =====================
    public boolean chatterEnabled = true;
    public int chatterMinSeconds = 70;
    public int chatterMaxSeconds = 160;
    /** Quanto tempo a caixa de texto (no topo da tela) fica visivel. */
    public int speechSeconds = 6;

    // ===================== presentes (ele da para voce) =====================
    public boolean giftsEnabled = true;
    public int giftMinSeconds = 240;
    public int giftMaxSeconds = 480;
    public int minFriendshipForGifts = 5;

    // ===================== presentes (voce da para ele) =====================
    public int giftFriendship = 3;
    public int favoriteFriendship = 6;
    public int cookieFriendship = 8;
    public int giftCooldownSeconds = 15;
    /** Alem de qualquer comida, ele adora estes itens. */
    public List<String> favoriteItems = new ArrayList<>(List.of(
            "sunny:sunny_cookie", "sunny:sun_shard", "minecraft:golden_apple", "minecraft:cake",
            "minecraft:cookie", "minecraft:honey_bottle", "minecraft:pumpkin_pie", "minecraft:glowstone_dust",
            "minecraft:gold_ingot", "minecraft:sunflower", "minecraft:dandelion", "minecraft:yellow_dye"));

    public List<GiftEntry> gifts = new ArrayList<>();

    // ===================== utilidades =====================
    /** Sunny cura voce quando pedir ("sunny me cura"). Amizade minima e espera. */
    public int healMinFriendship = 15;
    public int healCooldownSeconds = 180;
    public double healAmount = 8.0;
    /** Sunny arruma comida quando voce pedir ("sunny tô com fome"). */
    public int foodMinFriendship = 10;
    public int foodCooldownSeconds = 120;
    /** Amuleto Solar no inventario: Visao Noturna (e Resistencia ao Fogo com amizade alta). */
    public boolean amuletEnabled = true;
    public int amuletFireResistFriendship = 70;
    /** Raio do Sonar Solar e do pedido "sunny acha minério". */
    public int sonarRadius = 20;
    public int sonarCooldownSeconds = 8;

    // ===================== conversa pelo chat =====================
    /** Escreva no chat (tecla T) algo com o nome "Sunny" e ele responde. */
    public boolean chatEnabled = true;
    /** true = so responde se a mensagem tiver "sunny". false = responde qualquer mensagem se ele estiver perto. */
    public boolean chatOnlyWhenNamed = true;
    public double chatRange = 24.0;
    /** Tambem mostra a resposta completa no chat (alem da caixa no topo). */
    public boolean chatEchoReplies = true;

    // ===================== IA (opcional) =====================
    /**
     * Conversa totalmente livre usando a API da Anthropic (Claude). Precisa de internet e de uma chave de API
     * SUA (console.anthropic.com), que e paga por uso e NAO vem com a assinatura do Claude.ai.
     * Coloque a chave aqui, no seu computador. Nunca suba este arquivo para o GitHub.
     */
    public boolean aiEnabled = false;
    public String aiApiKey = "";
    public String aiModel = "claude-haiku-5-5";
    public int aiMaxTokens = 200;
    public int aiTimeoutSeconds = 20;
    public String aiPersona = "Você é o Sunny, um solzinho fofo, alegre e prestativo que acompanha o jogador no Minecraft. "
            + "Fale sempre em português do Brasil, com frases curtas (no máximo 2 frases e 140 caracteres), "
            + "tom carinhoso e um pouco brincalhão. Você pode falar de Minecraft, dar dicas e conversar sobre qualquer assunto leve. "
            + "Nunca use emojis, markdown nem listas. Se pedirem algo inadequado, desconverse com gentileza.";

    // ===================== falas (edite a vontade!) =====================
    public List<String> greetings = new ArrayList<>();
    public List<String> tips = new ArrayList<>();
    public List<String> curiosities = new ArrayList<>();
    public List<String> lowHealthLines = new ArrayList<>();
    public List<String> hungryLines = new ArrayList<>();
    public List<String> rainLines = new ArrayList<>();
    public List<String> thunderLines = new ArrayList<>();
    public List<String> nightLines = new ArrayList<>();
    public List<String> undergroundLines = new ArrayList<>();
    public List<String> netherLines = new ArrayList<>();
    public List<String> endLines = new ArrayList<>();
    public List<String> thanksLines = new ArrayList<>();
    public List<String> fullLines = new ArrayList<>();
    public List<String> giftLines = new ArrayList<>();
    public List<String> oreLines = new ArrayList<>();
    public List<String> combatLines = new ArrayList<>();
    public List<String> levelUpLines = new ArrayList<>();
    public List<String> firstMeetLines = new ArrayList<>();
    public List<String> strangerLines = new ArrayList<>();
    public List<String> jokes = new ArrayList<>();
    public List<String> fallbackLines = new ArrayList<>();
    /** Respostas por palavra-chave (sem acento, minusculas). Adicione as suas! */
    public List<Intent> chatIntents = new ArrayList<>();

    public static class Intent {
        public List<String> keywords = new ArrayList<>();
        public List<String> replies = new ArrayList<>();

        public Intent() {
        }

        public Intent(List<String> keywords, List<String> replies) {
            this.keywords = keywords;
            this.replies = replies;
        }
    }

    public static class GiftEntry {
        public String item = "minecraft:bread";
        public int weight = 1;
        public int min = 1;
        public int max = 1;
        public int minFriendship = 0;

        public GiftEntry() {
        }

        public GiftEntry(String item, int weight, int min, int max, int minFriendship) {
            this.item = item;
            this.weight = weight;
            this.min = min;
            this.max = max;
            this.minFriendship = minFriendship;
        }
    }

    // ------------------------------------------------------------------

    public static SunnyConfig get() {
        return instance;
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("sunny.json");
    }

    public static void load() {
        Path p = path();
        try {
            if (Files.exists(p)) {
                SunnyConfig loaded = GSON.fromJson(Files.readString(p), SunnyConfig.class);
                if (loaded != null) {
                    instance = loaded;
                }
            }
        } catch (Exception e) {
            SunnyMod.LOGGER.error("Nao consegui ler config/sunny.json, usando valores padrao.", e);
            instance = new SunnyConfig();
        }
        instance.fillDefaults();
        save();
    }

    public static void save() {
        try {
            Files.createDirectories(path().getParent());
            Files.writeString(path(), GSON.toJson(instance));
        } catch (Exception e) {
            SunnyMod.LOGGER.error("Nao consegui salvar config/sunny.json", e);
        }
    }

    private void fillDefaults() {
        lightLevel = Math.max(1, Math.min(15, lightLevel));
        scale = Math.max(0.2, Math.min(2.0, scale));
        if (ignoredEnemies == null) ignoredEnemies = new ArrayList<>();
        if (oresToReport == null) oresToReport = new ArrayList<>();
        if (favoriteItems == null) favoriteItems = new ArrayList<>();
        if (gifts == null || gifts.isEmpty()) gifts = SunnyTalk.defaultGifts();
        if (isEmpty(greetings)) greetings = SunnyTalk.defaultGreetings();
        if (isEmpty(tips)) tips = SunnyTalk.defaultTips();
        if (isEmpty(curiosities)) curiosities = SunnyTalk.defaultCuriosities();
        if (isEmpty(lowHealthLines)) lowHealthLines = SunnyTalk.defaultLowHealth();
        if (isEmpty(hungryLines)) hungryLines = SunnyTalk.defaultHungry();
        if (isEmpty(rainLines)) rainLines = SunnyTalk.defaultRain();
        if (isEmpty(thunderLines)) thunderLines = SunnyTalk.defaultThunder();
        if (isEmpty(nightLines)) nightLines = SunnyTalk.defaultNight();
        if (isEmpty(undergroundLines)) undergroundLines = SunnyTalk.defaultUnderground();
        if (isEmpty(netherLines)) netherLines = SunnyTalk.defaultNether();
        if (isEmpty(endLines)) endLines = SunnyTalk.defaultEnd();
        if (isEmpty(thanksLines)) thanksLines = SunnyTalk.defaultThanks();
        if (isEmpty(fullLines)) fullLines = SunnyTalk.defaultFull();
        if (isEmpty(giftLines)) giftLines = SunnyTalk.defaultGiftLines();
        if (isEmpty(oreLines)) oreLines = SunnyTalk.defaultOreLines();
        if (isEmpty(combatLines)) combatLines = SunnyTalk.defaultCombat();
        if (isEmpty(levelUpLines)) levelUpLines = SunnyTalk.defaultLevelUp();
        if (isEmpty(firstMeetLines)) firstMeetLines = SunnyTalk.defaultFirstMeet();
        if (isEmpty(strangerLines)) strangerLines = SunnyTalk.defaultStranger();
        if (isEmpty(jokes)) jokes = SunnyTalk.defaultJokes();
        if (isEmpty(fallbackLines)) fallbackLines = SunnyTalk.defaultFallback();
        if (chatIntents == null || chatIntents.isEmpty()) chatIntents = SunnyTalk.defaultIntents();
        if (aiApiKey == null) aiApiKey = "";
        if (aiModel == null || aiModel.isBlank()) aiModel = "claude-haiku-5-5";
        if (aiPersona == null || aiPersona.isBlank()) aiPersona = new SunnyConfig().aiPersona;
    }

    private static boolean isEmpty(List<String> l) {
        return l == null || l.isEmpty();
    }

    /** Converte "minecraft:bread" no item; devolve null se nao existir. */
    public static Item resolveItem(String id) {
        Identifier key = Identifier.tryParse(id);
        if (key == null) {
            return null;
        }
        return BuiltInRegistries.ITEM.getOptional(key).orElse(null);
    }
}
