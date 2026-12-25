package com.play.geradormidia;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URLEncoder;
import java.net.URL;
import java.nio.ByteBuffer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.Random;

/**
 * Geracao local REAL no aparelho:
 * imagem = PNG desenhado por codigo; musica = WAV sintetizado; video = MP4 (MediaCodec).
 * Imagem por IA e opcional e so acontece se um adulto colar a propria chave dentro do app.
 */
public final class MediaGen {
    private MediaGen() {}

    // ---------------- IMAGEM LOCAL (PNG) ----------------
    public static File createImage(File out, String prompt, String style, long seed) throws Exception {
        Bitmap bmp = drawScene(1024, 1024, prompt, style, seed, 0.35f);
        FileOutputStream fos = new FileOutputStream(out);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        bmp.recycle();
        return out;
    }

    // ---------------- MUSICA LOCAL (WAV) ----------------
    public static File createMusic(File out, String prompt, String style, long seed) throws Exception {
        String all = (prompt + " " + style).toLowerCase(Locale.ROOT);
        int bpm = 104;
        if (all.contains("festa") || all.contains("animad")) bpm = 128;
        else if (all.contains("calm") || all.contains("relax") || all.contains("dormir")) bpm = 76;
        else if (all.contains("espaco") || all.contains("space")) bpm = 92;
        else if (all.contains("rock")) bpm = 132;

        boolean minor = ((seed & 1L) == 0L);
        int[] scale = minor ? new int[]{0, 2, 3, 5, 7, 8, 10}
                            : new int[]{0, 2, 4, 5, 7, 9, 11};
        double root = 196.0; // G3
        double seconds = 8.0;
        int sampleRate = 22050;
        int total = (int) (sampleRate * seconds);
        double beat = 60.0 / bpm;

        Random rnd = new Random(seed);
        int steps = (int) (seconds / (beat / 2)); // colcheias
        int[] melody = new int[steps];
        int idx = 2;
        for (int i = 0; i < steps; i++) {
            idx += rnd.nextInt(5) - 2;
            if (idx < 0) idx = 0;
            if (idx >= scale.length) idx = scale.length - 1;
            melody[i] = scale[idx] + 12;
        }

        byte[] pcm = new byte[total * 2];
        for (int i = 0; i < total; i++) {
            double t = i / (double) sampleRate;
            int step = (int) (t / (beat / 2));
            if (step >= steps) step = steps - 1;
            double stepT = t - step * (beat / 2);
            double env = Math.exp(-3.0 * stepT / (beat / 2));

            double freq = root * Math.pow(2.0, melody[step] / 12.0);
            double note = Math.sin(2 * Math.PI * freq * t) + 0.4 * Math.sin(2 * Math.PI * freq * 2 * t);

            int chordStep = (int) (t / beat) % 4;
            int[] bassDegrees = minor ? new int[]{0, -4, 3, 5} : new int[]{0, 5, 7, 4};
            double bassFreq = root / 2 * Math.pow(2.0, bassDegrees[chordStep] / 12.0);
            double bassEnv = Math.exp(-1.5 * ((t % beat) / beat));
            double bass = 0.6 * Math.sin(2 * Math.PI * bassFreq * t) * bassEnv;

            double hatPhase = t * (step % 2 == 0 ? 6000 : 5200);
            double hat = ((stepT / (beat / 2)) < 0.12) ? 0.08 * Math.sin(2 * Math.PI * hatPhase * t / Math.max(1.0, sampleRate / 22050.0)) : 0.0;

            double v = (note * env * 0.55 + bass + hat);
            if (v > 0.95) v = 0.95;
            if (v < -0.95) v = -0.95;
            int s = (int) (v * 32767);
            pcm[i * 2] = (byte) (s & 0xFF);
            pcm[i * 2 + 1] = (byte) ((s >> 8) & 0xFF);
        }

        FileOutputStream fos = new FileOutputStream(out);
        writeWavHeader(fos, sampleRate, total);
        fos.write(pcm);
        fos.close();
        return out;
    }

    private static void writeWavHeader(OutputStream out, int sampleRate, int samples) throws Exception {
        int dataSize = samples * 2;
        byte[] h = new byte[44];
        putStr(h, 0, "RIFF"); putIntLE(h, 4, 36 + dataSize); putStr(h, 8, "WAVE");
        putStr(h, 12, "fmt "); putIntLE(h, 16, 16); putShortLE(h, 20, 1); putShortLE(h, 22, 1);
        putIntLE(h, 24, sampleRate); putIntLE(h, 28, sampleRate * 2); putShortLE(h, 32, 2); putShortLE(h, 34, 16);
        putStr(h, 36, "data"); putIntLE(h, 40, dataSize);
        out.write(h);
    }
    private static void putStr(byte[] b, int off, String s) { for (int i = 0; i < s.length(); i++) b[off + i] = (byte) s.charAt(i); }
    private static void putIntLE(byte[] b, int off, int v) { b[off] = (byte) v; b[off+1] = (byte)(v>>8); b[off+2] = (byte)(v>>16); b[off+3] = (byte)(v>>24); }
    private static void putShortLE(byte[] b, int off, int v) { b[off] = (byte) v; b[off+1] = (byte)(v>>8); }

    // ---------------- VIDEO LOCAL (MP4) ----------------
    public static File createVideo(File out, String prompt, String style, long seed) throws Exception {
        final int W = 640, H = 640, FPS = 24, FRAMES = 72;
        MediaFormat format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, W, H);
        format.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar);
        format.setInteger(MediaFormat.KEY_BIT_RATE, 2500000);
        format.setInteger(MediaFormat.KEY_FRAME_RATE, FPS);
        format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);

        MediaCodec encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC);
        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
        encoder.start();

        int stride = W, sliceHeight = H;
        try {
            MediaFormat inFmt = encoder.getInputFormat();
            if (inFmt.containsKey(MediaFormat.KEY_STRIDE)) stride = inFmt.getInteger(MediaFormat.KEY_STRIDE);
            if (inFmt.containsKey(MediaFormat.KEY_SLICE_HEIGHT)) sliceHeight = inFmt.getInteger(MediaFormat.KEY_SLICE_HEIGHT);
        } catch (Exception ignored) {}
        if (stride < W) stride = W;
        if (sliceHeight < H) sliceHeight = H;
        final int ySize = stride * sliceHeight;
        final int frameBytes = ySize * 3 / 2;

        MediaMuxer muxer = new MediaMuxer(out.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
        boolean muxerStarted = false;
        int trackIndex = -1;
        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        int[] pixels = new int[W * H];

        try {
            for (int frame = 0; frame < FRAMES; frame++) {
                float t = frame / (float) FRAMES;
                Bitmap bmp = drawScene(W, H, prompt, style, seed, t);
                bmp.getPixels(pixels, 0, W, 0, 0, W, H);
                bmp.recycle();

                int inputIndex = encoder.dequeueInputBuffer(10000);
                if (inputIndex < 0) throw new Exception("O codificador de video nao liberou buffer");
                ByteBuffer inBuf = encoder.getInputBuffer(inputIndex);
                inBuf.clear();
                fillYuv420(inBuf, pixels, W, H, stride, sliceHeight, ySize);
                long ptsUs = (long) frame * 1000000L / FPS;
                inBuf.position(0);
                inBuf.limit(frameBytes);
                encoder.queueInputBuffer(inputIndex, 0, frameBytes, ptsUs, 0);

                int idx;
                while ((idx = encoder.dequeueOutputBuffer(info, 0)) != MediaCodec.INFO_TRY_AGAIN_LATER) {
                    if (idx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        trackIndex = muxer.addTrack(encoder.getOutputFormat());
                        muxer.start(); muxerStarted = true;
                    } else if (idx >= 0) {
                        ByteBuffer ob = encoder.getOutputBuffer(idx);
                        if (ob != null && info.size > 0 && muxerStarted) {
                            ob.position(info.offset); ob.limit(info.offset + info.size);
                            muxer.writeSampleData(trackIndex, ob, info);
                        }
                        encoder.releaseOutputBuffer(idx, false);
                    }
                }
            }

            int eosIndex = encoder.dequeueInputBuffer(10000);
            if (eosIndex >= 0) {
                encoder.queueInputBuffer(eosIndex, 0, 0, (long) FRAMES * 1000000L / FPS,
                    MediaCodec.BUFFER_FLAG_END_OF_STREAM);
            }
            boolean done = false;
            while (!done) {
                int idx = encoder.dequeueOutputBuffer(info, 10000);
                if (idx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (!muxerStarted) { trackIndex = muxer.addTrack(encoder.getOutputFormat()); muxer.start(); muxerStarted = true; }
                } else if (idx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    // continua esperando o fim
                } else if (idx >= 0) {
                    ByteBuffer ob = encoder.getOutputBuffer(idx);
                    if (ob != null && info.size > 0 && muxerStarted) {
                        ob.position(info.offset); ob.limit(info.offset + info.size);
                        muxer.writeSampleData(trackIndex, ob, info);
                    }
                    encoder.releaseOutputBuffer(idx, false);
                    if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) done = true;
                }
            }
        } finally {
            try { encoder.stop(); } catch (Exception ignored) {}
            try { encoder.release(); } catch (Exception ignored) {}
            try { if (muxerStarted) muxer.stop(); } catch (Exception ignored) {}
            try { muxer.release(); } catch (Exception ignored) {}
        }
        return out;
    }

    private static int clamp8(int v) { return v < 0 ? 0 : (v > 255 ? 255 : v); }

    private static void fillYuv420(ByteBuffer out, int[] px, int w, int h, int stride, int sliceHeight, int ySize) {
        for (int y = 0; y < h; y++) {
            int rowOff = y * stride;
            int srcOff = y * w;
            for (int x = 0; x < w; x++) {
                int rgb = px[srcOff + x];
                int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
                int yy = ((66 * r + 129 * g + 25 * b + 128) >> 8) + 16;
                out.put(rowOff + x, (byte) clamp8(yy));
            }
        }
        int uOff = ySize;
        int vOff = ySize + stride * (sliceHeight / 2);
        int cw = stride / 2;
        for (int cy = 0; cy < h / 2; cy++) {
            for (int cx = 0; cx < w / 2; cx++) {
                int rgb = px[(cy * 2) * w + cx * 2];
                int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
                int uu = ((-38 * r - 74 * g + 112 * b + 128) >> 8) + 128;
                int vv = ((112 * r - 94 * g - 18 * b + 128) >> 8) + 128;
                out.put(uOff + cy * cw + cx, (byte) clamp8(uu));
                out.put(vOff + cy * cw + cx, (byte) clamp8(vv));
            }
        }
    }

    // ---------------- CENA (imagem e quadros do video) ----------------
    static Bitmap drawScene(int w, int h, String prompt, String style, long seed, float t) {
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        String s = (style == null ? "" : style).toLowerCase(Locale.ROOT);
        String p = (prompt == null ? "" : prompt).toLowerCase(Locale.ROOT);
        String all = p + " " + s;

        int top, bottom;
        boolean space = all.contains("espaco") || all.contains("space") || all.contains("estrela") || all.contains("planeta");
        boolean city = all.contains("cidade") || all.contains("city") || all.contains("predio");
        boolean party = all.contains("festa") || all.contains("aniversario");
        if (space) { top = Color.rgb(10, 8, 44); bottom = Color.rgb(64, 32, 120); }
        else if (city) { top = Color.rgb(36, 64, 120); bottom = Color.rgb(240, 166, 80); }
        else if (party) { top = Color.rgb(120, 40, 160); bottom = Color.rgb(255, 120, 90); }
        else { top = Color.rgb(60, 140, 255); bottom = Color.rgb(170, 230, 255); }

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setShader(new LinearGradient(0, 0, 0, h, top, bottom, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, paint);
        paint.setShader(null);

        Random rnd = new Random(seed);
        if (space) {
            paint.setColor(Color.WHITE);
            for (int i = 0; i < 90; i++) {
                c.drawCircle(rnd.nextFloat() * w, rnd.nextFloat() * h * 0.7f, 2 + rnd.nextInt(3), paint);
            }
            // planeta
            paint.setColor(Color.rgb(255, 190, 80));
            c.drawCircle(w * 0.72f, h * 0.26f, w * 0.12f, paint);
            paint.setColor(Color.rgb(255, 220, 140));
            c.drawCircle(w * 0.68f, h * 0.22f, w * 0.05f, paint);
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(w * 0.03f);
            paint.setColor(Color.argb(200, 255, 255, 255));
            canvas_save_rotate(c, w * 0.72f, h * 0.26f, -18f);
            c.drawOval(w * 0.52f, h * 0.22f, w * 0.92f, h * 0.30f, paint);
            c.restore();
            paint.setStyle(Paint.Style.FILL);
        } else {
            // sol / lua
            paint.setColor(city ? Color.rgb(255, 210, 110) : Color.rgb(255, 230, 130));
            c.drawCircle(w * 0.80f, h * 0.16f, w * 0.07f, paint);
        }

        if (city) {
            Random br = new Random(seed + 7);
            int x = 0;
            while (x < w) {
                int bw = w / 10 + br.nextInt(w / 14);
                int bh = (int) (h * (0.25f + br.nextFloat() * 0.35f));
                paint.setColor(Color.rgb(40 + br.nextInt(50), 44 + br.nextInt(50), 70 + br.nextInt(60)));
                c.drawRect(x, h - bh, x + bw, h, paint);
                paint.setColor(Color.rgb(255, 230, 150));
                for (int wy = (int) (h - bh + 8); wy < h - 12; wy += 18) {
                    for (int wx = x + 6; wx < x + bw - 8; wx += 14) {
                        if (br.nextBoolean()) c.drawRect(wx, wy, wx + 7, wy + 9, paint);
                    }
                }
                x += bw + 4;
            }
        } else {
            // montanhas e colinas animadas
            paint.setColor(Color.argb(255, 90, 150, 110));
            android.graphics.Path hill = new android.graphics.Path();
            hill.moveTo(0, h);
            hill.lineTo(0, h * 0.68f);
            hill.cubicTo(w * 0.25f, h * (0.52f + t * 0.04f), w * 0.45f, h * 0.80f, w * 0.65f, h * 0.66f);
            hill.cubicTo(w * 0.82f, h * 0.55f, w * 0.95f, h * 0.72f, w, h * 0.70f);
            hill.lineTo(w, h); hill.close();
            c.drawPath(hill, paint);

            paint.setColor(Color.rgb(70, 130, 90));
            android.graphics.Path hill2 = new android.graphics.Path();
            hill2.moveTo(0, h);
            hill2.lineTo(0, h * 0.82f);
            hill2.cubicTo(w * 0.3f, h * 0.74f, w * 0.6f, h * 0.88f, w, h * 0.80f);
            hill2.lineTo(w, h); hill2.close();
            c.drawPath(hill2, paint);
        }

        if (party) {
            Random cr = new Random(seed + 3);
            int[] cols = {Color.RED, Color.YELLOW, Color.CYAN, Color.GREEN, Color.rgb(255, 140, 220)};
            for (int i = 0; i < 40; i++) {
                paint.setColor(cols[i % cols.length]);
                float cx = cr.nextFloat() * w;
                float cy = (cr.nextFloat() * 0.7f + t * 0.10f) * h;
                c.drawRect(cx, cy, cx + 8, cy + 12, paint);
            }
        }

        // bolinha animada (da movimento ao video e enfeita a imagem)
        float bx = w * (0.15f + 0.70f * Math.abs(((t * 2 + (seed % 10) / 40f) % 1.0f) - 0.5f) * 2);
        float by = h * (0.45f - 0.20f * Math.abs((float) Math.sin(t * Math.PI * 4)));
        paint.setColor(Color.WHITE);
        c.drawCircle(bx, by, w * 0.045f, paint);
        paint.setColor(Color.rgb(255, 90, 90));
        c.drawCircle(bx, by, w * 0.030f, paint);

        // faixa com o pedido
        String label = (prompt == null || prompt.trim().isEmpty()) ? "Minha criacao" : prompt.trim();
        if (label.length() > 96) label = label.substring(0, 96) + "...";
        paint.setColor(Color.argb(190, 0, 0, 0));
        float bandH = h * 0.16f;
        c.drawRoundRect(new RectF(w * 0.04f, h - bandH - h * 0.03f, w * 0.96f, h - h * 0.03f), 24, 24, paint);
        paint.setColor(Color.WHITE);
        paint.setTextSize(Math.max(20f, w / 26f));
        paint.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        int charsPerLine = Math.max(18, (int) (w * 0.86f / (paint.getTextSize() * 0.55f)));
        float ly = h - bandH + paint.getTextSize();
        int start = 0, lines = 0;
        while (start < label.length() && lines < 3) {
            int end = Math.min(label.length(), start + charsPerLine);
            if (end < label.length()) {
                int sp = label.lastIndexOf(' ', end);
                if (sp > start) end = sp;
            }
            c.drawText(label.substring(start, end), w * 0.08f, ly, paint);
            ly += paint.getTextSize() * 1.25f;
            start = end + 1;
            lines++;
        }
        return bmp;
    }

    private static void canvas_save_rotate(Canvas c, float cx, float cy, float deg) {
        c.save();
        c.rotate(deg, cx, cy);
    }


    // ---------------- IMAGEM POR IA REAL (Pollinations, sem chave embutida) ----------------
    // Endpoint publico text-to-image testado ao vivo da construcao em 25 dez 2026:
    // GET https://image.pollinations.ai/prompt/{prompt}?width=1024&height=1024&seed={seed}&model=flux&nologo=true
    // Respondeu HTTP 200 image/jpeg com imagem valida a partir de um prompt seguro.
    // O endpoint novo gen.pollinations.ai exige chave (HTTP 401 sem chave) e NAO e usado aqui.
    // Nenhuma chave, token ou conta vai embutido no APK ou na fonte. Sem chave o provedor limita
    // (teste ao vivo: HTTP 402 FREE_LIMIT, 1 imagem a cada 45 segundos por rede; o app espera
    // o tempo pedido e tenta 1 vez de novo). Ele pode falhar ou mudar; nesse caso quem chama
    // mostra o erro e rotula qualquer fallback como local.
    public static File createPollinationsImage(File dir, String prompt, String style, long seed) throws Exception {
        String cleanPrompt = (prompt == null ? "" : prompt.trim());
        String cleanStyle = (style == null ? "" : style.trim());
        String fullPrompt = cleanPrompt + ", estilo " + cleanStyle
            + ", imagem segura para criancas de 12 anos, sem violencia, sem conteudo adulto";
        String encPrompt = URLEncoder.encode(fullPrompt, "UTF-8").replace("+", "%20");
        int seedInt = (int) (seed & 0x7fffffffL);
        if (seedInt == 0) seedInt = 42;
        String urlStr = "https://image.pollinations.ai/prompt/" + encPrompt
            + "?width=1024&height=1024&seed=" + seedInt + "&model=flux&nologo=true";
        Exception lastErr = null;
        for (int attempt = 0; attempt < 2; attempt++) {
            HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(30000);
            conn.setReadTimeout(120000);
            conn.setRequestProperty("User-Agent", "GeradorMidia/1.1.0 Android");
            conn.setRequestProperty("Accept", "image/jpeg,image/png,image/webp,*/*");
            int code = conn.getResponseCode();
            String ctype = conn.getContentType();
            if (code >= 200 && code < 300) {
                if (ctype != null && !ctype.toLowerCase(Locale.ROOT).contains("image/")) {
                    throw new Exception("A IA nao retornou imagem (tipo " + ctype + ")");
                }
                byte[] bytes = readAllBytes(conn.getInputStream(), 20 * 1024 * 1024);
                if (bytes.length < 4096) {
                    throw new Exception("A IA retornou arquivo pequeno demais (" + bytes.length + " bytes, tipo " + ctype + ")");
                }
                String ext = "jpg";
                if (bytes.length >= 8 && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50) ext = "png";
                else if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8) ext = "jpg";
                else if (bytes.length >= 12 && bytes[8] == 0x57) ext = "webp";
                else throw new Exception("A IA retornou algo que nao e imagem valida (tipo " + ctype + ", " + bytes.length + " bytes)");
                BitmapFactory.Options bounds = new BitmapFactory.Options();
                bounds.inJustDecodeBounds = true;
                BitmapFactory.decodeByteArray(bytes, 0, bytes.length, bounds);
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    throw new Exception("A IA retornou imagem invalida para abrir (" + bytes.length + " bytes)");
                }
                File out = new File(dir, "ia_poll_" + System.currentTimeMillis() + "." + ext);
                FileOutputStream fos = new FileOutputStream(out);
                fos.write(bytes);
                fos.close();
                return out;
            }
            String errBody = "";
            try { errBody = abbrev(readAll(conn.getErrorStream())); } catch (Exception ignored) {}
            Exception thisErr = new Exception("A IA (Pollinations) respondeu erro " + code + " tipo " + ctype + ": " + errBody);
            if ((code == 402 || code == 429) && attempt == 0) {
                int waitSec = parseRetryAfter(errBody, conn.getHeaderField("Retry-After"));
                if (waitSec >= 1 && waitSec <= 55) {
                    lastErr = thisErr;
                    try { Thread.sleep((waitSec + 2L) * 1000L); } catch (Exception ignored) {}
                    continue;
                }
            }
            throw thisErr;
        }
        if (lastErr != null) throw lastErr;
        throw new Exception("A IA nao retornou imagem");
    }

    private static int parseRetryAfter(String body, String header) {
        try {
            if (header != null && !header.trim().isEmpty()) {
                return Integer.parseInt(header.trim());
            }
        } catch (Exception ignored) {}
        if (body != null) {
            Matcher m = Pattern.compile("Retry after (\\d+)s").matcher(body);
            if (m.find()) {
                try { return Integer.parseInt(m.group(1)); } catch (Exception ignored) {}
            }
        }
        return 47;
    }

    private static byte[] readAllBytes(InputStream is, int maxBytes) throws Exception {
        if (is == null) return new byte[0];
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int total = 0;
        int n;
        while ((n = is.read(buf)) > 0) {
            total += n;
            if (total > maxBytes) throw new Exception("A IA retornou imagem grande demais");
            baos.write(buf, 0, n);
        }
        is.close();
        return baos.toByteArray();
    }

    // ---------------- IMAGEM POR IA (opcional, chave do adulto no aparelho) ----------------
    public static File createAiImage(File dir, String prompt, String style, String apiKey, String model) throws Exception {
        String useModel = (model == null || model.trim().isEmpty())
            ? "gemini-2.0-flash-preview-image-generation" : model.trim();
        String urlStr = "https://generativelanguage.googleapis.com/v1beta/models/"
            + useModel.replace(" ", "%20") + ":generateContent";
        JSONObject part = new JSONObject();
        part.put("text", prompt + "\nEstilo: " + style + ". Imagem segura para criancas de 12 anos, sem violencia e sem texto adulto.");
        JSONArray parts = new JSONArray(); parts.put(part);
        JSONObject content = new JSONObject(); content.put("parts", parts); content.put("role", "user");
        JSONArray contents = new JSONArray(); contents.put(content);
        JSONObject gen = new JSONObject(); gen.put("responseModalities", new JSONArray().put("IMAGE"));
        JSONObject root = new JSONObject(); root.put("contents", contents); root.put("generationConfig", gen);

        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(30000); conn.setReadTimeout(60000);
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("x-goog-api-key", apiKey);
        conn.setDoOutput(true);
        OutputStream os = conn.getOutputStream();
        os.write(root.toString().getBytes("UTF-8")); os.close();

        int code = conn.getResponseCode();
        InputStream is = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
        String body = readAll(is);
        if (code < 200 || code >= 300) {
            String shortBody = body.length() > 400 ? body.substring(0, 400) : body;
            throw new Exception("A IA respondeu erro " + code + ": " + shortBody);
        }
        JSONObject resp = new JSONObject(body);
        JSONArray candidates = resp.optJSONArray("candidates");
        if (candidates == null || candidates.length() == 0) throw new Exception("A IA nao retornou imagem. Resposta: " + abbrev(body));
        JSONObject cand = candidates.optJSONObject(0);
        JSONObject cont = cand == null ? null : cand.optJSONObject("content");
        JSONArray rparts = cont == null ? null : cont.optJSONArray("parts");
        if (rparts == null) throw new Exception("A IA nao retornou imagem. Resposta: " + abbrev(body));
        String b64 = null; String mime = "image/png";
        for (int i = 0; i < rparts.length(); i++) {
            JSONObject pp = rparts.optJSONObject(i);
            if (pp == null) continue;
            JSONObject inline = pp.optJSONObject("inlineData");
            if (inline == null) inline = pp.optJSONObject("inline_data");
            if (inline != null) {
                b64 = inline.optString("data", null);
                mime = inline.optString("mimeType", inline.optString("mime_type", mime));
                break;
            }
        }
        if (b64 == null || b64.isEmpty()) throw new Exception("A IA respondeu sem imagem. Resposta: " + abbrev(body));
        byte[] bytes = Base64.decode(b64, Base64.DEFAULT);
        String ext = (mime != null && mime.contains("jpeg")) ? "jpg" : "png";
        File out = new File(dir, "ia_" + System.currentTimeMillis() + "." + ext);
        FileOutputStream fos = new FileOutputStream(out);
        fos.write(bytes); fos.close();
        return out;
    }

    private static String abbrev(String s) { return s == null ? "" : (s.length() > 300 ? s.substring(0, 300) : s); }

    private static String readAll(InputStream is) throws Exception {
        if (is == null) return "";
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192]; int n;
        while ((n = is.read(buf)) > 0) baos.write(buf, 0, n);
        is.close();
        return new String(baos.toByteArray(), "UTF-8");
    }
}
