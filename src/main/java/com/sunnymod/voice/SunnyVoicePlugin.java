package com.sunnymod.voice;

import com.sunnymod.SunnyConfig;
import com.sunnymod.SunnyEntity;
import com.sunnymod.SunnyMod;
import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.audiochannel.AudioPlayer;
import de.maxhenkel.voicechat.api.audiochannel.EntityAudioChannel;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import de.maxhenkel.voicechat.api.opus.OpusEncoder;
import de.maxhenkel.voicechat.api.opus.OpusEncoderMode;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Ponte com o Simple Voice Chat. So e carregada pelo proprio Voice Chat (entrypoint "voicechat"),
 * entao o Sunny continua funcionando normalmente se o Voice Chat nao estiver instalado.
 */
public class SunnyVoicePlugin implements VoicechatPlugin, SunnyVoice.Backend {
    private static final String CATEGORY = "sunny";
    private static final int FRAME = 960;                 // 20 ms a 48 kHz
    private static final int MIN_SAMPLES = 48000 * 4 / 10; // ignora menos de 0,4 s
    private static final int MAX_SAMPLES = 48000 * 14;     // corta em 14 s
    private static final long END_SILENCE_MS = 700;

    private volatile VoicechatApi api;
    private volatile VoicechatServerApi serverApi;
    private final Map<UUID, Session> sessions = new ConcurrentHashMap<>();
    private final Map<UUID, AudioPlayer> players = new ConcurrentHashMap<>();
    private ScheduledExecutorService watcher;

    private static final class Session {
        final ServerPlayer player;
        final OpusDecoder decoder;
        short[] buf = new short[48000 * 2];
        int len;
        volatile long lastPacket = System.currentTimeMillis();

        Session(ServerPlayer p, OpusDecoder d) {
            player = p;
            decoder = d;
        }
    }

    @Override
    public String getPluginId() {
        return SunnyMod.MOD_ID;
    }

    @Override
    public void initialize(VoicechatApi api) {
        this.api = api;
        SunnyVoice.backend = this;
        watcher = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "sunny-voice-watch");
            t.setDaemon(true);
            return t;
        });
        watcher.scheduleWithFixedDelay(this::sweep, 200, 200, TimeUnit.MILLISECONDS);
        SunnyMod.LOGGER.info("Sunny: Simple Voice Chat encontrado, conversa por voz disponivel (/sunnyvoz ligar).");
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(VoicechatServerStartedEvent.class, e -> {
            serverApi = e.getVoicechat();
            try {
                serverApi.registerVolumeCategory(serverApi.volumeCategoryBuilder()
                        .setId(CATEGORY).setName("Sunny").setDescription("Volume da voz do Sunny").build());
            } catch (Throwable t) {
                SunnyMod.LOGGER.warn("Nao consegui registrar a categoria de volume do Sunny", t);
            }
        });
        registration.registerEvent(MicrophonePacketEvent.class, this::onMic);
    }

    // ------------------------------------------------------------ ouvir

    private void onMic(MicrophonePacketEvent e) {
        try {
            VoicechatConnection conn = e.getSenderConnection();
            if (conn == null || conn.getPlayer() == null) {
                return;
            }
            if (!(conn.getPlayer().getPlayer() instanceof ServerPlayer sp) || !SunnyVoice.isEnabled(sp.getUUID())) {
                return;
            }
            byte[] data = e.getPacket().getOpusEncodedData();
            if (data == null || data.length == 0) { // pacote vazio = fim da fala
                Session s = sessions.remove(sp.getUUID());
                if (s != null) {
                    finish(s);
                }
                return;
            }
            Session s = sessions.computeIfAbsent(sp.getUUID(), k -> new Session(sp, api.createDecoder()));
            synchronized (s) {
                short[] pcm = s.decoder.decode(data);
                if (pcm == null) {
                    return;
                }
                if (s.len + pcm.length > s.buf.length) {
                    if (s.len + pcm.length > MAX_SAMPLES) {
                        sessions.remove(sp.getUUID(), s);
                        finishLocked(s);
                        return;
                    }
                    s.buf = java.util.Arrays.copyOf(s.buf, Math.min(MAX_SAMPLES, s.buf.length * 2));
                }
                System.arraycopy(pcm, 0, s.buf, s.len, pcm.length);
                s.len += pcm.length;
                s.lastPacket = System.currentTimeMillis();
            }
        } catch (Throwable t) {
            SunnyMod.LOGGER.warn("Erro ao processar o microfone (Sunny)", t);
        }
    }

    /** Se o pacote de fim se perder, fecha a fala depois de um tempo de silencio. */
    private void sweep() {
        long now = System.currentTimeMillis();
        for (Map.Entry<UUID, Session> en : sessions.entrySet()) {
            Session s = en.getValue();
            if (now - s.lastPacket > END_SILENCE_MS && sessions.remove(en.getKey(), s)) {
                finish(s);
            }
        }
    }

    private void finish(Session s) {
        synchronized (s) {
            finishLocked(s);
        }
    }

    private void finishLocked(Session s) {
        try {
            s.decoder.close();
        } catch (Throwable ignored) {
        }
        if (s.len >= MIN_SAMPLES) {
            SunnyVoice.onUtterance(s.player, java.util.Arrays.copyOf(s.buf, s.len));
        }
        s.len = 0;
    }

    // ------------------------------------------------------------ falar

    @Override
    public void play(SunnyEntity sunny, short[] pcm) {
        VoicechatServerApi sa = serverApi;
        if (sa == null) {
            return;
        }
        try {
            AudioPlayer old = players.remove(sunny.getUUID());
            if (old != null) {
                old.stopPlaying();
            }
            SunnyConfig c = SunnyConfig.get();
            EntityAudioChannel ch = sa.createEntityAudioChannel(UUID.randomUUID(), sa.fromEntity(sunny));
            if (ch == null) {
                return;
            }
            ch.setCategory(CATEGORY);
            ch.setDistance((float) c.voiceHearDistance);
            OpusEncoder enc = sa.createEncoder(OpusEncoderMode.AUDIO);
            int[] pos = {0};
            AudioPlayer ap = sa.createAudioPlayer(ch, enc, () -> {
                if (pos[0] >= pcm.length) {
                    return null;
                }
                short[] f = new short[FRAME];
                int n = Math.min(FRAME, pcm.length - pos[0]);
                System.arraycopy(pcm, pos[0], f, 0, n);
                pos[0] += FRAME;
                return f;
            });
            ap.setOnStopped(() -> {
                try {
                    enc.close();
                } catch (Throwable ignored) {
                }
                players.remove(sunny.getUUID(), ap);
            });
            players.put(sunny.getUUID(), ap);
            ap.startPlaying();
        } catch (Throwable t) {
            SunnyMod.LOGGER.warn("Nao consegui tocar a voz do Sunny", t);
        }
    }
}
