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
    private static final int MAX_GIFT_FRIENDSHIP = 100;
    private static SunnyConfig instance = new SunnyConfig();

    // ===================== corpo =====================
    /** Tamanho do Sunny. 1.0 = tamanho de um jogador. Padrão: 1.25 (um pouquinho maior que o jogador). */
    public double scale = 1.25;
    /** Uso interno: permite atualizar configs antigas (ex.: tamanho). */
    public int configVersion = 0;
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

    // ===================== presentes dropados (voce joga no chao e ele pega) =====================
    /** Se ligado, qualquer item que VOCE dropar (tecla Q) perto do Sunny vira presente: ele vai la e pega. */
    public boolean dropGiftsEnabled = true;
    /** Distancia maxima (blocos) entre o Sunny e o item dropado para ele reagir. Perto demais de outro lugar? Dropa longe dele que ele ignora. */
    public double dropGiftRadius = 8.0;
    /** Por quanto tempo (segundos) depois do drop o item ainda conta como presente. */
    public int dropGiftWindowSeconds = 12;
    /** true = pega QUALQUER item dropado (e o item some). false = so comida e itens favoritos. */
    public boolean dropGiftAcceptAny = true;
    /** Amizade ganha com itens que nao sao comida nem favoritos. */
    public int dropGiftOtherFriendship = 1;
    /** true = ele GUARDA o que voce dropa e devolve quando voce pedir ("Sunny, devolve"). false = o item some. */
    public boolean dropGiftKeepItems = true;
    /** Quantas pilhas ele guarda no maximo. Cheio, ele para de pegar presentes. */
    public int dropGiftStashMax = 36;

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

    // ===================== buscar itens e contar historia =====================
    /** Raio (blocos) em volta de voce onde ele procura itens soltos no chao. */
    public int fetchRadius = 16;
    public int fetchMaxItems = 30;
    public int fetchCooldownSeconds = 5;
    /** Segundos entre uma fala e outra ao contar uma historia. */
    public int storyLineSeconds = 5;

    // ===================== pulo montado =====================
    /** Forca do pulo quando voce monta nele e aperta espaco (0.42 = pulo normal, 0.7 = pulo alto). */
    public double rideJumpPower = 0.7;

    // ===================== modo farol e aviso de bateria =====================
    /** "Sunny, modo farol": luz maxima por esse tempo. */
    public int farolSeconds = 60;
    public int farolLightLevel = 15;
    /** Aviso de bateria: ele avisa sozinho quando sua vida ou fome estiver baixa. */
    public boolean batteryWarnEnabled = true;
    /** Vida em pontos (2 pontos = 1 coracao). 6 = 3 coracoes. */
    public int batteryHealthLimit = 6;
    /** Fome em pontos (2 pontos = 1 drumstick). 6 = 3 drumsticks. */
    public int batteryFoodLimit = 6;
    public int batteryWarnCooldownSeconds = 45;

    // ===================== conversa pelo chat =====================
    /** Escreva no chat (tecla T) algo com o nome "Sunny" e ele responde. */
    public boolean chatEnabled = true;
    /** true = so responde se a mensagem tiver "sunny". false = responde qualquer mensagem se ele estiver perto. */
    public boolean chatOnlyWhenNamed = true;
    public double chatRange = 24.0;
    /** Tambem mostra a resposta completa no chat (alem da caixa no topo). */
    public boolean chatEchoReplies = true;

    // ===================== voz (Simple Voice Chat) =====================
    /**
     * Conversa por voz via mod Simple Voice Chat. Chave geral: precisa estar true, e cada jogador ainda precisa
     * ligar com o comando /sunnyvoz ligar (nada fica ligado sozinho).
     */
    public boolean voiceEnabled = true;
    /** Distancia maxima (blocos) entre voce e o Sunny para ele te ouvir. */
    public double voiceHearRange = 16.0;
    /** Ate onde (blocos) se escuta a voz dele. */
    public double voiceHearDistance = 24.0;
    public int voiceCooldownMs = 1500;
    public int voiceMaxChars = 220;
    public int voiceTimeoutSeconds = 20;
    public boolean voiceShowTranscript = true;
    /**
     * RECONHECIMENTO DA SUA FALA. Qualquer servico compativel com a API da OpenAI (/v1/audio/transcriptions):
     * OpenAI (whisper-1, paga por uso) ou um servidor local gratuito (faster-whisper-server/speaches, whisper.cpp).
     */
    public String voiceSttUrl = "https://api.openai.com/v1/audio/transcriptions";
    public String voiceSttApiKey = "";
    public String voiceSttModel = "whisper-1";
    public String voiceLanguage = "pt";
    /**
     * VOZ DO SUNNY. "builtin" = voz propria do mod (fofinha, agudinha, sem internet, de graca).
     * "api" = fala de verdade em portugues por um servico compativel com /v1/audio/speech (ex.: OpenAI).
     */
    public String voiceTtsMode = "builtin";
    public double voicePitch = 1.0;
    public double voiceVolume = 1.0;
    public String voiceTtsUrl = "https://api.openai.com/v1/audio/speech";
    /** Se vazio, usa a mesma chave do reconhecimento. */
    public String voiceTtsApiKey = "";
    public String voiceTtsModel = "gpt-4o-mini-tts";
    public String voiceTtsVoice = "nova";
    public String voiceTtsInstructions = "Fale em português do Brasil com uma voz doce, suave, delicada e carinhosa, "
            + "de menina simpática, num tom alegre e acolhedor, sem pressa.";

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
    /** Historias que o Sunny conta ("Sunny, conta uma historia"). Cada uma tem titulo e falas, uma por vez. Adicione as suas! */
    public List<Story> stories = new ArrayList<>();

    public static class Story {
        public String title = "";
        public List<String> lines = new ArrayList<>();

        public Story() {
        }

        public Story(String title, List<String> lines) {
            this.title = title;
            this.lines = lines;
        }
    }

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
        if (configVersion < 2) {
            // v2: Sunny maior. Configs antigas (0.6, 1.0...) sobem para pelo menos 1.25.
            scale = Math.max(scale, 1.25);
            configVersion = 2;
        }
        scale = Math.max(0.2, Math.min(3.0, scale));
        if (voiceSttUrl == null) voiceSttUrl = "";
        if (voiceSttApiKey == null) voiceSttApiKey = "";
        if (voiceSttModel == null || voiceSttModel.isBlank()) voiceSttModel = "whisper-1";
        if (voiceLanguage == null) voiceLanguage = "pt";
        if (voiceTtsMode == null) voiceTtsMode = "builtin";
        if (voiceTtsUrl == null) voiceTtsUrl = "";
        if (voiceTtsApiKey == null) voiceTtsApiKey = "";
        if (voiceTtsModel == null || voiceTtsModel.isBlank()) voiceTtsModel = "gpt-4o-mini-tts";
        if (voiceTtsVoice == null || voiceTtsVoice.isBlank()) voiceTtsVoice = "nova";
        if (voiceTtsInstructions == null) voiceTtsInstructions = "";
        voiceHearRange = Math.max(2.0, Math.min(64.0, voiceHearRange));
        voiceHearDistance = Math.max(4.0, Math.min(96.0, voiceHearDistance));
        voicePitch = Math.max(0.6, Math.min(1.8, voicePitch));
        voiceVolume = Math.max(0.1, Math.min(1.5, voiceVolume));
        voiceCooldownMs = Math.max(0, Math.min(10000, voiceCooldownMs));
        voiceMaxChars = Math.max(20, Math.min(1000, voiceMaxChars));
        voiceTimeoutSeconds = Math.max(5, Math.min(120, voiceTimeoutSeconds));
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
        if (stories == null || stories.isEmpty()) stories = SunnyTalk.defaultStories();
        stories.removeIf(st -> st == null || st.lines == null || st.lines.isEmpty());
        if (stories.isEmpty()) stories = SunnyTalk.defaultStories();
        farolSeconds = Math.max(5, Math.min(600, farolSeconds));
        farolLightLevel = Math.max(1, Math.min(15, farolLightLevel));
        batteryHealthLimit = Math.max(1, Math.min(19, batteryHealthLimit));
        batteryFoodLimit = Math.max(1, Math.min(19, batteryFoodLimit));
        batteryWarnCooldownSeconds = Math.max(5, Math.min(600, batteryWarnCooldownSeconds));
        rideJumpPower = Math.max(0.3, Math.min(1.5, rideJumpPower));
        fetchRadius = Math.max(2, Math.min(48, fetchRadius));
        fetchMaxItems = Math.max(1, Math.min(200, fetchMaxItems));
        storyLineSeconds = Math.max(2, Math.min(30, storyLineSeconds));
        dropGiftRadius = Math.max(2.0, Math.min(32.0, dropGiftRadius));
        dropGiftWindowSeconds = Math.max(2, Math.min(120, dropGiftWindowSeconds));
        dropGiftStashMax = Math.max(1, Math.min(200, dropGiftStashMax));
        dropGiftOtherFriendship = Math.max(0, Math.min(MAX_GIFT_FRIENDSHIP, dropGiftOtherFriendship));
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
