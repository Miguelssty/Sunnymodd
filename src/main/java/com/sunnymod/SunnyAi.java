package com.sunnymod;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Conversa livre via API da Anthropic (opcional, desligada por padrao).
 * A chamada roda em segundo plano para nao travar o jogo. Se falhar, o Sunny responde com as falas locais.
 */
public final class SunnyAi {
    private SunnyAi() {
    }

    private static final Gson GSON = new Gson();
    private static HttpClient client;
    /** Ultimas trocas por jogador (so mexe na thread do servidor). */
    private static final Map<UUID, Deque<String[]>> HISTORY = new HashMap<>();

    private static synchronized HttpClient http() {
        if (client == null) {
            client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
        }
        return client;
    }

    public static void ask(MinecraftServer server, SunnyEntity sunny, ServerPlayer player, String userText, Runnable fallback) {
        SunnyConfig c = SunnyConfig.get();
        try {
            String system = c.aiPersona + "\n\nContexto atual: jogador " + player.getName().getString()
                    + "; amizade " + sunny.getFriendship() + " de 100; seu nível solar " + sunny.getSunLevel()
                    + "; vida do jogador " + Math.round(player.getHealth()) + " de 20; dimensão "
                    + (player.level().dimension() == Level.NETHER ? "Nether" : player.level().dimension() == Level.END ? "Fim" : "Overworld") + ".";

            UUID id = player.getUUID();
            Deque<String[]> hist = HISTORY.computeIfAbsent(id, k -> new ArrayDeque<>());
            JsonArray messages = new JsonArray();
            for (String[] pair : hist) {
                messages.add(msg("user", pair[0]));
                messages.add(msg("assistant", pair[1]));
            }
            messages.add(msg("user", userText));

            JsonObject body = new JsonObject();
            body.addProperty("model", c.aiModel);
            body.addProperty("max_tokens", Math.max(50, c.aiMaxTokens));
            body.addProperty("system", system);
            body.add("messages", messages);

            HttpRequest req = HttpRequest.newBuilder(URI.create("https://api.anthropic.com/v1/messages"))
                    .timeout(Duration.ofSeconds(Math.max(5, c.aiTimeoutSeconds)))
                    .header("content-type", "application/json")
                    .header("x-api-key", c.aiApiKey.trim())
                    .header("anthropic-version", "2023-06-01")
                    .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(body)))
                    .build();

            http().sendAsync(req, HttpResponse.BodyHandlers.ofString()).whenComplete((resp, err) -> {
                String reply = null;
                if (err != null) {
                    SunnyMod.LOGGER.warn("IA do Sunny: falha de rede: {}", err.toString());
                } else if (resp.statusCode() != 200) {
                    String b = resp.body();
                    SunnyMod.LOGGER.warn("IA do Sunny: erro HTTP {} {}", resp.statusCode(), b.length() > 300 ? b.substring(0, 300) : b);
                } else {
                    try {
                        JsonObject o = JsonParser.parseString(resp.body()).getAsJsonObject();
                        reply = o.getAsJsonArray("content").get(0).getAsJsonObject().get("text").getAsString();
                    } catch (Exception e) {
                        SunnyMod.LOGGER.warn("IA do Sunny: resposta inesperada", e);
                    }
                }
                final String text = reply == null ? null : reply.replaceAll("\\s+", " ").trim();
                server.execute(() -> {
                    if (sunny.isRemoved()) {
                        return;
                    }
                    if (text == null || text.isEmpty()) {
                        fallback.run();
                        return;
                    }
                    String clipped = text.length() > 400 ? text.substring(0, 397) + "..." : text;
                    hist.addLast(new String[]{userText, clipped});
                    while (hist.size() > 6) {
                        hist.removeFirst();
                    }
                    sunny.reply(clipped);
                });
            });
        } catch (Throwable t) {
            SunnyMod.LOGGER.warn("IA do Sunny indisponivel: {}", t.toString());
            fallback.run();
        }
    }

    private static JsonObject msg(String role, String content) {
        JsonObject m = new JsonObject();
        m.addProperty("role", role);
        m.addProperty("content", content);
        return m;
    }
}
