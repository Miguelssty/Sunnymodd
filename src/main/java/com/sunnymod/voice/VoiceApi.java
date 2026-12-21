package com.sunnymod.voice;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Cliente HTTP para servicos de voz compativeis com a API da OpenAI:
 *  - reconhecimento de fala (POST /v1/audio/transcriptions, tipo Whisper)
 *  - fala sintetizada (POST /v1/audio/speech, saida PCM 24 kHz)
 * Serve tambem para servidores locais gratuitos que copiam essa API (ex.: faster-whisper-server/speaches).
 * Sempre chamado fora da thread do jogo.
 */
public final class VoiceApi {
    private VoiceApi() {
    }

    private static HttpClient client;

    private static synchronized HttpClient http() {
        if (client == null) {
            client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
        }
        return client;
    }

    /** pcm48k: 48 kHz mono. Devolve o texto reconhecido (pode ser vazio). */
    public static String transcribe(String url, String key, String model, String language, short[] pcm48k, int timeoutSec) throws Exception {
        byte[] wav = wav16k(pcm48k);
        String boundary = "----sunny" + System.nanoTime();
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        field(body, boundary, "model", model);
        if (language != null && !language.isBlank()) {
            field(body, boundary, "language", language);
        }
        field(body, boundary, "response_format", "json");
        field(body, boundary, "prompt", "Sunny");
        body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"voz.wav\"\r\n"
                + "Content-Type: audio/wav\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        body.write(wav);
        body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));

        HttpRequest.Builder rb = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(timeoutSec))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()));
        if (key != null && !key.isBlank()) {
            rb.header("Authorization", "Bearer " + key.trim());
        }
        HttpResponse<String> res = http().send(rb.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (res.statusCode() / 100 != 2) {
            throw new IllegalStateException("reconhecimento de voz: HTTP " + res.statusCode() + " " + cut(res.body()));
        }
        JsonObject o = JsonParser.parseString(res.body()).getAsJsonObject();
        return o.has("text") ? o.get("text").getAsString().trim() : "";
    }

    /** Devolve a fala em 48 kHz mono. */
    public static short[] synthesize(String url, String key, String model, String voice, String instructions,
                                     String text, int timeoutSec) throws Exception {
        JsonObject b = new JsonObject();
        b.addProperty("model", model);
        b.addProperty("input", text);
        b.addProperty("voice", voice);
        b.addProperty("response_format", "pcm");
        if (instructions != null && !instructions.isBlank()) {
            b.addProperty("instructions", instructions);
        }
        HttpRequest.Builder rb = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(timeoutSec))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(b.toString(), StandardCharsets.UTF_8));
        if (key != null && !key.isBlank()) {
            rb.header("Authorization", "Bearer " + key.trim());
        }
        HttpResponse<byte[]> res = http().send(rb.build(), HttpResponse.BodyHandlers.ofByteArray());
        if (res.statusCode() / 100 != 2) {
            throw new IllegalStateException("voz sintetizada: HTTP " + res.statusCode() + " "
                    + cut(new String(res.body(), StandardCharsets.UTF_8)));
        }
        byte[] raw = res.body();
        int n = raw.length / 2;
        short[] in = new short[n];
        ByteBuffer.wrap(raw, 0, n * 2).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(in);
        // PCM da API = 24 kHz; o Voice Chat usa 48 kHz -> interpola
        short[] out = new short[n * 2];
        for (int i = 0; i < n; i++) {
            int a = in[i];
            int c = i + 1 < n ? in[i + 1] : a;
            out[2 * i] = (short) a;
            out[2 * i + 1] = (short) ((a + c) / 2);
        }
        return out;
    }

    private static void field(ByteArrayOutputStream o, String boundary, String name, String value) throws Exception {
        o.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + name + "\"\r\n\r\n"
                + value + "\r\n").getBytes(StandardCharsets.UTF_8));
    }

    private static String cut(String s) {
        return s == null ? "" : s.length() > 200 ? s.substring(0, 200) : s;
    }

    /** 48 kHz -> 16 kHz (media de 3 amostras) e cabecalho WAV. */
    static byte[] wav16k(short[] pcm48k) {
        int n = pcm48k.length / 3;
        ByteBuffer bb = ByteBuffer.allocate(44 + n * 2).order(ByteOrder.LITTLE_ENDIAN);
        bb.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + n * 2).put("WAVE".getBytes(StandardCharsets.US_ASCII));
        bb.put("fmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16).putShort((short) 1).putShort((short) 1)
                .putInt(16000).putInt(32000).putShort((short) 2).putShort((short) 16);
        bb.put("data".getBytes(StandardCharsets.US_ASCII)).putInt(n * 2);
        for (int i = 0; i < n; i++) {
            bb.putShort((short) ((pcm48k[3 * i] + pcm48k[3 * i + 1] + pcm48k[3 * i + 2]) / 3));
        }
        return bb.array();
    }
}
