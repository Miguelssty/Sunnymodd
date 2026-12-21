package com.sunnymod.voice;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Random;

/**
 * Voz propria do Sunny, gerada no proprio mod (sem internet e sem arquivos de audio):
 * um "balbucio" doce e agudinho, no estilo dos bichinhos de jogos fofos. Cada vogal vira uma notinha
 * suave (com formantes para soar como a, e, i, o, u), numa melodia pentatonica alegre, com um brilho
 * de sininho por cima e um eco leve. Saida: 48 kHz, mono, 16 bits.
 */
public final class CuteVoice {
    public static final int RATE = 48000;

    private CuteVoice() {
    }

    // formantes aproximados de voz feminina/infantil (F1, F2) para a e i o u
    private static final double[][] FORMANTS = {
            {880, 1300}, // a
            {620, 2100}, // e
            {360, 2800}, // i
            {520, 1000}, // o
            {380, 950}   // u
    };
    // escala pentatonica maior (semitons)
    private static final int[] SCALE = {0, 2, 4, 7, 9, 12, 14, 16};

    public static short[] synth(String text, double pitchMul, double volume) {
        String t = Normalizer.normalize(text == null ? "" : text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
        Random rnd = new Random(t.hashCode());
        double base = 400.0 * pitchMul; // agudinho e doce
        int maxSyl = 120;

        // conta silabas (vogais) para ajustar o ritmo e nao ficar longo demais
        int vowels = 0;
        for (int i = 0; i < t.length(); i++) {
            if (vowelIndex(t.charAt(i)) >= 0) {
                vowels++;
            }
        }
        double sylSec = vowels > 70 ? 0.075 : vowels > 40 ? 0.088 : 0.10;

        int cap = RATE * 14;
        float[] out = new float[cap];
        int pos = 0;
        double phase = 0.0;
        double freq = base;
        int idx = 2;
        int syl = 0;
        boolean wordStart = true;
        int pendingConsonant = 0; // 0 nada, 1 sopro (s f x z j), 2 clique (p t k b d g c q)

        for (int i = 0; i < t.length() && syl < maxSyl && pos < cap - RATE; i++) {
            char ch = t.charAt(i);
            int v = vowelIndex(ch);
            if (v >= 0) {
                // melodia: passeia pela escala, com um empurrãozinho para cima no comeco das palavras
                int step = rnd.nextInt(5) - 2;
                if (wordStart) {
                    step += 1;
                }
                idx = Math.max(0, Math.min(SCALE.length - 1, idx + step));
                double target = base * Math.pow(2.0, SCALE[idx] / 12.0);
                // final da frase: ? sobe, . desce
                int next = nextPunct(t, i);
                boolean last = next >= 0 && isLastVowelBefore(t, i, next);
                if (last) {
                    char p = t.charAt(next);
                    if (p == '?') {
                        target *= Math.pow(2.0, 4 / 12.0);
                    } else if (p == '!') {
                        target *= Math.pow(2.0, 2 / 12.0);
                    } else {
                        target *= Math.pow(2.0, -2 / 12.0);
                    }
                }
                int n = (int) (sylSec * RATE * (last ? 1.5 : 1.0));
                pos = consonant(out, pos, pendingConsonant, rnd);
                pendingConsonant = 0;
                phase = note(out, pos, n, phase, freq, target, FORMANTS[v]);
                freq = target;
                pos += n;
                syl++;
                wordStart = false;
            } else if (ch == ' ') {
                pos += (int) (0.045 * RATE);
                wordStart = true;
            } else if (ch == ',' || ch == ';' || ch == ':') {
                pos += (int) (0.14 * RATE);
                wordStart = true;
            } else if (ch == '.' || ch == '!' || ch == '?') {
                pos += (int) (0.26 * RATE);
                wordStart = true;
                idx = 2;
            } else if ("sfxzj".indexOf(ch) >= 0) {
                pendingConsonant = 1;
            } else if ("ptkbdgcq".indexOf(ch) >= 0) {
                pendingConsonant = 2;
            }
        }
        int len = Math.min(cap, pos + (int) (0.15 * RATE));
        return finish(out, len, volume);
    }

    private static int vowelIndex(char c) {
        switch (c) {
            case 'a': return 0;
            case 'e': return 1;
            case 'i': case 'y': return 2;
            case 'o': return 3;
            case 'u': return 4;
            default: return -1;
        }
    }

    private static int nextPunct(String t, int from) {
        for (int i = from + 1; i < t.length(); i++) {
            char c = t.charAt(i);
            if (c == '.' || c == '!' || c == '?') {
                return i;
            }
        }
        return -1;
    }

    private static boolean isLastVowelBefore(String t, int vowelPos, int punctPos) {
        for (int i = vowelPos + 1; i < punctPos; i++) {
            if (vowelIndex(t.charAt(i)) >= 0) {
                return false;
            }
        }
        return true;
    }

    /** Sopro ou cliquezinho curto antes da vogal. Devolve a nova posicao. */
    private static int consonant(float[] out, int pos, int kind, Random rnd) {
        if (kind == 0) {
            return pos;
        }
        int n = (int) ((kind == 1 ? 0.035 : 0.012) * RATE);
        float amp = kind == 1 ? 0.10f : 0.14f;
        float prev = 0f;
        for (int i = 0; i < n && pos + i < out.length; i++) {
            float env = (float) Math.sin(Math.PI * i / n);
            float noise = rnd.nextFloat() * 2f - 1f;
            float hp = noise - prev; // passa-altas simples = "ssss" suave
            prev = noise;
            out[pos + i] += hp * env * amp;
        }
        return pos + n;
    }

    /** Uma notinha: fonte harmonica filtrada por 2 formantes + brilho de sino + vibrato. */
    private static double note(float[] out, int pos, int n, double phase, double f0, double f1, double[] fm) {
        int harmonics = 24;
        double glide = Math.min(n, 0.03 * RATE);
        for (int i = 0; i < n && pos + i < out.length; i++) {
            double f = i < glide ? f0 + (f1 - f0) * (i / glide) : f1;
            double vib = 1.0 + 0.007 * Math.sin(2 * Math.PI * 5.6 * (pos + i) / RATE);
            phase += 2 * Math.PI * f * vib / RATE;
            double s = 0;
            for (int k = 1; k <= harmonics; k++) {
                double hf = k * f;
                if (hf > 6500) {
                    break;
                }
                double g1 = Math.exp(-Math.pow((hf - fm[0]) / 170.0, 2));
                double g2 = 0.55 * Math.exp(-Math.pow((hf - fm[1]) / 300.0, 2));
                double amp = (0.08 + g1 + g2) / Math.pow(k, 0.9);
                s += amp * Math.sin(k * phase);
            }
            s += 0.22 * Math.sin(2 * phase) + 0.10 * Math.sin(3 * phase + 0.7); // sininho
            double a = Math.min(1.0, i / (0.012 * RATE));
            double r = Math.min(1.0, (n - i) / (0.035 * RATE));
            double env = a * r * (0.85 + 0.15 * Math.cos(Math.PI * i / n));
            out[pos + i] += (float) (s * env * 0.16);
        }
        return phase;
    }

    private static short[] finish(float[] x, int len, double volume) {
        // eco suave (2 reflexoes) para dar um ar de "sonho"
        int d1 = (int) (0.083 * RATE);
        int d2 = (int) (0.137 * RATE);
        float[] y = new float[len];
        for (int i = 0; i < len; i++) {
            float v = x[i];
            if (i >= d1) {
                v += 0.22f * y[i - d1];
            }
            if (i >= d2) {
                v += 0.14f * y[i - d2];
            }
            y[i] = v;
        }
        float peak = 0.0001f;
        for (float v : y) {
            peak = Math.max(peak, Math.abs(v));
        }
        float gain = (float) (0.7 * Math.max(0.1, Math.min(1.5, volume)) / peak);
        short[] pcm = new short[len];
        for (int i = 0; i < len; i++) {
            float fade = Math.min(1f, (len - i) / (0.02f * RATE));
            float s = y[i] * gain * fade;
            pcm[i] = (short) Math.max(-32768, Math.min(32767, Math.round(s * 32767f)));
        }
        return pcm;
    }
}
