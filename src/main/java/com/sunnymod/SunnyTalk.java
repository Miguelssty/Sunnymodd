package com.sunnymod;

import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;

/** Falas padrao do Sunny. Tudo pode ser trocado em config/sunny.json. Use {player} para o nome do jogador. */
public final class SunnyTalk {
    private SunnyTalk() {
    }

    public static String random(List<String> list, RandomSource rnd) {
        if (list == null || list.isEmpty()) {
            return "...";
        }
        return list.get(rnd.nextInt(list.size()));
    }

    private static List<String> l(String... s) {
        return new ArrayList<>(List.of(s));
    }

    public static List<String> defaultFirstMeet() {
        return l("Oi! Eu sou o Sunny, seu companheiro mais útil do jogo!",
                "Cheguei! Sou o Sunny e vou brilhar no seu caminho!");
    }

    public static List<String> defaultStranger() {
        return l("Oi! Eu já tenho um amigo, mas posso conversar com você também!",
                "Eu sou o Sunny! Só o meu dono pode me dar presentes, tá?");
    }

    public static List<String> defaultGreetings() {
        return l("Oi, {player}! Pronto para mais uma aventura?",
                "Eu sou o Sunny, seu companheiro mais útil do jogo!",
                "Brilhando por aqui! Precisa de alguma coisa?",
                "Que bom te ver, {player}! Eu ilumino qualquer escuridão!",
                "Vamos minerar? Eu sinto cheiro de minério!",
                "Quer uma carona? Agache e clique em mim com a mão vazia!",
                "Gosto de biscoitos. Só comentando...",
                "Hoje é um ótimo dia para construir algo incrível!");
    }

    public static List<String> defaultTips() {
        return l("Dica: cave em escada, nunca direto para baixo. Lava adora surpresas.",
                "Dica: um balde de água na mão salva você de quedas perigosas.",
                "Dica: dormir numa cama pula a noite e marca seu ponto de renascimento.",
                "Dica: leve blocos para tapar buracos de lava.",
                "Dica: tochas perto de você impedem monstros de nascer.",
                "Dica: um escudo bloqueia flechas e ataques corpo a corpo.",
                "Dica: comida cozida enche muito mais a barrinha de fome que a crua.",
                "Dica: Eficiência e Fortuna fazem a mineração render muito mais.",
                "Dica: troque com aldeões! Uma esmeralda vai longe.",
                "Dica: use pelo menos uma peça de ouro no Nether e os piglins não te atacam.",
                "Dica: pérolas do Ender te teleportam, mas causam um pouco de dano.",
                "Dica: diamantes são mais comuns bem fundo, perto da camada -59.",
                "Dica: ferro é comum em montanhas e cavernas.",
                "Dica: antes de explorar cavernas, leve comida e uma picareta reserva.",
                "Dica: madeira, bancada, machado. O começo de toda grande aventura!");
    }

    public static List<String> defaultCuriosities() {
        return l("Curiosidade: Creepers têm medo de gatos e jaguatiricas.",
                "Curiosidade: Endermen tomam dano da água. A chuva também os incomoda!",
                "Curiosidade: abelhas morrem depois de ferroar.",
                "Curiosidade: um dia no Minecraft dura 20 minutos de verdade.",
                "Curiosidade: se um raio cair num porco, ele vira um piglin zumbificado!",
                "Curiosidade: lobos são domados com ossos.",
                "Curiosidade: lhamas cospem em quem as incomoda!",
                "Curiosidade: gatos domesticados às vezes deixam presentes na sua cama.",
                "Curiosidade: golens de ferro dão flores para as crianças aldeãs.",
                "Curiosidade: axolotes ajudam a atacar monstros aquáticos e fingem de mortos.",
                "Curiosidade: o Ender Dragon e o Wither são os chefões do jogo.",
                "Curiosidade: Steve e Alex são os personagens padrão do Minecraft.",
                "Curiosidade: eu sou um sol, mas prometo não derreter sua neve!",
                "Curiosidade: mooshrooms só vivem em ilhas de cogumelo.",
                "Curiosidade: papagaios domados imitam sons de monstros!",
                "Curiosidade: golens de neve jogam bolas de neve nos monstros.");
    }

    public static List<String> defaultLowHealth() {
        return l("Cuidado, {player}! Sua vida está baixa. Coma algo ou fuja um pouquinho!",
                "Ei, você está machucado! Deixa eu ficar mais perto.",
                "Sua vida está baixinha! Vou te proteger!");
    }

    public static List<String> defaultHungry() {
        return l("Barriguinha roncando? Coma algo, {player}!",
                "Sua fome está baixa. Que tal um lanchinho?");
    }

    public static List<String> defaultRain() {
        return l("Eita, está chovendo. Eu nem apago, juro!",
                "Chuva... fico com um pouco de preguiça, mas continuo brilhando!");
    }

    public static List<String> defaultThunder() {
        return l("Tempestade com raios! Fique longe de lugares abertos e altos.",
                "Trovoada! Cuidado com os raios, {player}!");
    }

    public static List<String> defaultNight() {
        return l("A noite chegou! Fique perto de mim, eu ilumino o caminho.",
                "Está escuro, mas eu trouxe o sol comigo!");
    }

    public static List<String> defaultUnderground() {
        return l("Estamos fundo na terra. Fique de olho em lava e cavernas!",
                "Cavernas escuras? Comigo aqui, nunca mais!");
    }

    public static List<String> defaultNether() {
        return l("O Nether é quente até para um sol! Cuidado com os Ghasts.",
                "Cuidado com a lava, {player}! Eu aguento o fogo, mas você não.");
    }

    public static List<String> defaultEnd() {
        return l("O Fim... parece calmo. Mas o Dragão não é nada calmo!",
                "Cuidado com o vazio, {player}! Não caia!");
    }

    public static List<String> defaultThanks() {
        return l("Obrigado, {player}! Você é demais!",
                "Nhac! Isso estava uma delícia!",
                "Aaaah, que gentil! Meu coração brilha mais forte!");
    }

    public static List<String> defaultFull() {
        return l("Estou cheinho agora, obrigado!",
                "Calma, calma! Vou digerir esse presente primeiro.");
    }

    public static List<String> defaultGiftLines() {
        return l("Trouxe um presentinho pra você: {item}!",
                "Olha o que eu achei: {item}! É seu!",
                "Surpresa! {item} para o meu amigo favorito!");
    }

    public static List<String> defaultOreLines() {
        return l("Achei minério de {ore}! A uns {dist} blocos, {dir}{vert}.",
                "Sinto cheiro de {ore}! Fica {dir}{vert}, a uns {dist} blocos.");
    }

    public static List<String> defaultCombat() {
        return l("Toma esse raio de sol!", "Calor forte neles!", "Chute solar!", "Soco brilhante!",
                "Ninguém mexe com o meu amigo!");
    }

    public static List<String> defaultLevelUp() {
        return l("Eu estou brilhando MAIS! Obrigado pelo Coração Solar!",
                "Que energia! Me sinto mais forte!");
    }

    public static List<SunnyConfig.GiftEntry> defaultGifts() {
        List<SunnyConfig.GiftEntry> g = new ArrayList<>();
        g.add(new SunnyConfig.GiftEntry("minecraft:cooked_beef", 10, 1, 2, 0));
        g.add(new SunnyConfig.GiftEntry("minecraft:cooked_porkchop", 10, 1, 2, 0));
        g.add(new SunnyConfig.GiftEntry("minecraft:cooked_chicken", 8, 1, 2, 0));
        g.add(new SunnyConfig.GiftEntry("minecraft:cooked_mutton", 8, 1, 2, 0));
        g.add(new SunnyConfig.GiftEntry("minecraft:cooked_cod", 6, 1, 3, 0));
        g.add(new SunnyConfig.GiftEntry("minecraft:cooked_salmon", 6, 1, 3, 0));
        g.add(new SunnyConfig.GiftEntry("minecraft:bread", 10, 1, 3, 0));
        g.add(new SunnyConfig.GiftEntry("minecraft:baked_potato", 8, 1, 3, 0));
        g.add(new SunnyConfig.GiftEntry("minecraft:apple", 8, 1, 2, 0));
        g.add(new SunnyConfig.GiftEntry("minecraft:carrot", 6, 2, 4, 0));
        g.add(new SunnyConfig.GiftEntry("minecraft:cookie", 8, 2, 4, 0));
        g.add(new SunnyConfig.GiftEntry("minecraft:sweet_berries", 5, 2, 4, 0));
        g.add(new SunnyConfig.GiftEntry("minecraft:melon_slice", 5, 2, 5, 0));
        g.add(new SunnyConfig.GiftEntry("minecraft:coal", 6, 2, 4, 0));
        g.add(new SunnyConfig.GiftEntry("minecraft:torch", 6, 3, 6, 0));
        g.add(new SunnyConfig.GiftEntry("minecraft:iron_nugget", 4, 2, 5, 10));
        g.add(new SunnyConfig.GiftEntry("minecraft:gold_nugget", 3, 2, 5, 10));
        g.add(new SunnyConfig.GiftEntry("minecraft:pumpkin_pie", 4, 1, 1, 10));
        g.add(new SunnyConfig.GiftEntry("minecraft:glowstone_dust", 3, 1, 3, 15));
        g.add(new SunnyConfig.GiftEntry("sunny:sunny_cookie", 3, 1, 2, 20));
        g.add(new SunnyConfig.GiftEntry("minecraft:golden_carrot", 2, 1, 1, 30));
        g.add(new SunnyConfig.GiftEntry("sunny:sun_shard", 2, 1, 1, 30));
        g.add(new SunnyConfig.GiftEntry("minecraft:emerald", 1, 1, 1, 50));
        g.add(new SunnyConfig.GiftEntry("minecraft:diamond", 1, 1, 1, 80));
        g.add(new SunnyConfig.GiftEntry("minecraft:golden_apple", 1, 1, 1, 90));
        return g;
    }
}
