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
                "Quer uma carona? Agache e clique em mim com a mão vazia! Para descer, agache de novo.",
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

    public static List<String> defaultJokes() {
        return l("Por que o Creeper não tem amigos? Porque ele sempre explode de emoção!",
                "Por que o esqueleto não foi à festa? Porque ele não tinha corpo para isso!",
                "O que o Enderman falou para o bloco? Pare de me olhar assim!",
                "Qual é o esporte favorito do Steve? Cavar... eu quis dizer, minerar!",
                "Por que o zumbi é bom de conversa? Porque ele sempre dá um braço para ajudar!");
    }

    public static List<String> defaultFallback() {
        return l("Hmm, interessante! Me conta mais, {player}.",
                "Eu não entendi tudo, mas adoro conversar com você!",
                "Boa! Quer que eu conte uma dica? É só falar 'Sunny, dica'.",
                "Ainda estou aprendendo a conversar. Fale 'Sunny, ajuda' para ver o que eu sei fazer!",
                "Estou ouvindo, {player}! Pode falar.");
    }

    public static List<SunnyConfig.Story> defaultStories() {
        List<SunnyConfig.Story> st = new ArrayList<>();
        st.add(new SunnyConfig.Story("O sol que queria dormir", l(
                "Era uma vez um solzinho que morava no céu e nunca conseguia dormir.",
                "Toda vez que ele fechava os olhos, o mundo ficava escuro e os monstros apareciam.",
                "Então ele decidiu descer para a terra e virar companheiro de um aventureiro.",
                "Agora ele brilha ao lado do amigo, e os dois dormem em turnos: um vigia, o outro descansa.",
                "E assim o solzinho aprendeu que brilhar junto é melhor do que brilhar sozinho. Fim!")));
        st.add(new SunnyConfig.Story("O Creeper que queria abraçar", l(
                "Havia um Creeper muito tímido, que só queria um abraço.",
                "Mas toda vez que ele chegava perto de alguém, todo mundo corria.",
                "Um dia ele encontrou um gatinho, que não fugiu nem um pouquinho.",
                "O Creeper ficou tão feliz que esqueceu de explodir. Os dois viraram amigos inseparáveis!",
                "Moral da história: às vezes só falta alguém que não tenha medo. Fim!")));
        st.add(new SunnyConfig.Story("A caverna dos diamantes", l(
                "Um mineiro cavou, cavou e cavou, até que a tocha dele acabou.",
                "No escuro, ele ouviu um barulhinho: tec, tec, tec... era um monstro!",
                "De repente, uma luz dourada iluminou tudo. Era o solzinho chegando para ajudar!",
                "Com a luz, o mineiro viu uma parede cheia de diamantes brilhando.",
                "Ele levou só o que precisava e deixou o resto para a próxima aventura. Fim!")));
        return st;
    }

    private static SunnyConfig.Intent in(List<String> k, List<String> r) {
        return new SunnyConfig.Intent(k, r);
    }

    public static List<SunnyConfig.Intent> defaultIntents() {
        List<SunnyConfig.Intent> a = new ArrayList<>();
        a.add(in(l("oi", "ola", "eai", "e ai", "opa", "fala", "salve", "bom dia", "boa tarde", "boa noite"),
                l("Oi, {player}! Que bom te ver!", "Olá! O sol chegou para animar seu dia!", "E aí, {player}! Pronto para a aventura?")));
        a.add(in(l("tchau", "ate logo", "ate mais", "flw", "vou dormir", "vou sair"),
                l("Tchau, {player}! Eu fico brilhando por aqui!", "Até logo! Volte logo, tá?")));
        a.add(in(l("obrigado", "obrigada", "valeu", "vlw", "brigado"),
                l("De nada, {player}! É para isso que eu existo!", "Imagina! Amigo é pra essas coisas.")));
        a.add(in(l("te amo", "gosto de voce", "voce e legal", "voce e demais", "voce e fofo", "amo voce"),
                l("Aaaah, eu também gosto muito de você, {player}! Meu coração brilha!", "Você é o melhor amigo que um sol poderia ter!")));
        a.add(in(l("quem e voce", "qual seu nome", "seu nome", "quem e vc"),
                l("Eu sou o Sunny, seu companheiro mais útil do jogo!", "Sunny, o solzinho! Eu ilumino, luto, acho minério e converso com você.")));
        a.add(in(l("tudo bem", "como voce esta", "como vai", "td bem"),
                l("Tudo ótimo! Brilhando como sempre. E você?", "Estou radiante! Ainda mais com você por perto.")));
        a.add(in(l("triste", "chateado", "chateada", "cansado", "cansada", "desanimado"),
                l("Ei, {player}, não fica assim. Eu estou aqui com você e o sol sempre volta!", "Que tal um lanchinho e uma pausa? Eu fico de guarda.")));
        a.add(in(l("medo", "assustado", "assustada", "socorro"),
                l("Calma, {player}! Eu estou aqui e vou te proteger!", "Fica perto de mim. Eu ilumino tudo e espanto os monstros!")));
        a.add(in(l("legal", "show", "massa", "daora", "incrivel", "top"),
                l("Também achei! Vamos continuar essa aventura!", "Sempre que você se anima, eu brilho mais!")));
        a.add(in(l("construir", "casa", "base", "construcao"),
                l("Boa ideia! Use a Lâmpada Solar para iluminar a casa toda. Ela nunca apaga!", "Construir é demais! Se precisar de luz, eu fico ali de lanterna.")));
        a.add(in(l("creeper"),
                l("Creepers têm medo de gatos! Com um gatinho por perto, eles não chegam.", "Cuidado com o chiado do Creeper! Eu cuido dele com um raio de sol.")));
        return a;
    }
}
