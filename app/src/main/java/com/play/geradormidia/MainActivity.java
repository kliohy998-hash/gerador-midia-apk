package com.play.geradormidia;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.provider.MediaStore;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.MediaController;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;
import android.widget.ArrayAdapter;

import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private CreationStore store;
    private SharedPreferences prefs;
    private LinearLayout mineList;
    private LinearLayout pubList;
    private View createBox;
    private View mineBox;
    private View pubBox;
    private Button tabCreate;
    private Button tabMine;
    private Button tabPub;
    private EditText promptEt;
    private EditText modelEt;
    private EditText keyEt;
    private Spinner kindSp;
    private Spinner styleSp;
    private CheckBox aiCb;
    private Button genBtn;
    private TextView statusTv;
    private ImageView previewIv;
    private MediaPlayer player;

    private static final int BG = Color.rgb(23, 16, 43);
    private static final int CARD = Color.rgb(38, 27, 72);
    private static final int ACCENT = Color.rgb(124, 92, 255);
    private static final int ACCENT2 = Color.rgb(0, 190, 170);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("gerador", MODE_PRIVATE);
        store = new CreationStore(this);
        buildUi();
        refreshLists();
    }

    @Override protected void onDestroy() {
        stopPlayer();
        super.onDestroy();
    }

    // ---------- UI ----------
    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }
    private LinearLayout.LayoutParams matchWrapMargin(int bottomDp) {
        LinearLayout.LayoutParams p = matchWrap();
        p.setMargins(0, 0, 0, dp(bottomDp));
        return p;
    }

    private GradientDrawable roundedBg(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private TextView txt(String s, float sizeSp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sizeSp);
        t.setTextColor(color);
        return t;
    }

    private Button btn(String s, int color) {
        Button b = new Button(this);
        b.setText(s);
        b.setTextColor(Color.WHITE);
        b.setBackground(roundedBg(color, 12));
        b.setAllCaps(false);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        p.setMargins(dp(3), dp(3), dp(3), dp(3));
        b.setLayoutParams(p);
        return b;
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(16), dp(16), dp(16), dp(8));

        TextView title = txt("Gerador de Midias", 27, Color.WHITE);
        title.getPaint().setFakeBoldText(true);
        root.addView(title, matchWrapMargin(2));

        TextView sub = txt("Crie imagem, musica e video e publique no feed do app. Conteudo 18+ e bloqueado sempre.", 14, Color.rgb(190, 180, 230));
        root.addView(sub, matchWrapMargin(10));

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabCreate = btn("Criar", ACCENT);
        tabMine = btn("Minhas", ACCENT2);
        tabPub = btn("Publicadas", ACCENT2);
        tabCreate.setOnClickListener(v -> showPanel(0));
        tabMine.setOnClickListener(v -> showPanel(1));
        tabPub.setOnClickListener(v -> showPanel(2));
        tabs.addView(tabCreate); tabs.addView(tabMine); tabs.addView(tabPub);
        root.addView(tabs, matchWrapMargin(10));

        ScrollView scroll = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(body, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        createBox = buildCreatePanel();
        mineBox = buildMinePanel();
        pubBox = buildPubPanel();
        body.addView(createBox, matchWrap());
        body.addView(mineBox, matchWrap());
        body.addView(pubBox, matchWrap());
        setContentView(root);
        showPanel(0);
    }

    private View buildCreatePanel() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);

        box.addView(txt("O que voce quer criar?", 16, Color.WHITE), matchWrapMargin(4));

        promptEt = new EditText(this);
        promptEt.setHint("Ex.: um robo fofo no espaco, uma musica de festa, um castelo de blocos");
        promptEt.setHintTextColor(Color.rgb(150, 140, 190));
        promptEt.setTextColor(Color.WHITE);
        promptEt.setBackground(roundedBg(Color.rgb(34, 25, 64), 12));
        promptEt.setPadding(dp(12), dp(10), dp(12), dp(10));
        promptEt.setMinLines(3);
        promptEt.setGravity(Gravity.TOP);
        box.addView(promptEt, matchWrapMargin(8));

        ArrayAdapter<String> kindAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
            new String[]{"Imagem", "Musica", "Video"});
        kindSp = new Spinner(this);
        kindSp.setAdapter(kindAdapter);
        kindSp.setBackground(roundedBg(Color.rgb(34, 25, 64), 12));
        kindSp.setPadding(dp(8), dp(6), dp(8), dp(6));
        box.addView(kindSp, matchWrapMargin(8));

        ArrayAdapter<String> styleAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
            new String[]{"Colorido", "Espaco", "Natureza", "Cidade", "Festa"});
        styleSp = new Spinner(this);
        styleSp.setAdapter(styleAdapter);
        styleSp.setBackground(roundedBg(Color.rgb(34, 25, 64), 12));
        styleSp.setPadding(dp(8), dp(6), dp(8), dp(6));
        box.addView(styleSp, matchWrapMargin(8));

        previewIv = new ImageView(this);
        previewIv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        previewIv.setBackground(roundedBg(Color.rgb(34, 25, 64), 12));
        previewIv.setVisibility(View.GONE);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(220));
        pp.setMargins(0, 0, 0, dp(8));
        box.addView(previewIv, pp);

        aiCb = new CheckBox(this);
        aiCb.setText("Usar imagem por IA real na internet (so para Imagem)");
        aiCb.setChecked(true);
        aiCb.setTextColor(Color.WHITE);
        box.addView(aiCb, matchWrapMargin(2));
        box.addView(txt("Padrao: IA real sem chave embutida (Pollinations), precisa de internet e o provedor pode falhar ou limitar. Se um adulto salvar a propria chave Gemini abaixo, o app usa a chave do adulto. Se a IA/internet falhar, gera imagem local rotulada como local - nunca finge IA.", 13, Color.rgb(190, 180, 230)), matchWrapMargin(6));

        modelEt = new EditText(this);
        modelEt.setHint("Modelo da IA (pode deixar vazio)");
        modelEt.setHintTextColor(Color.rgb(150, 140, 190));
        modelEt.setTextColor(Color.WHITE);
        modelEt.setSingleLine(true);
        modelEt.setBackground(roundedBg(Color.rgb(34, 25, 64), 12));
        modelEt.setPadding(dp(12), dp(10), dp(12), dp(10));
        String savedModel = prefs.getString("ai_model", "");
        if (savedModel != null && !savedModel.isEmpty()) modelEt.setText(savedModel);
        box.addView(modelEt, matchWrapMargin(6));

        keyEt = new EditText(this);
        keyEt.setHint("Chave API da IA (so o adulto digita, nunca no chat)");
        keyEt.setHintTextColor(Color.rgb(150, 140, 190));
        keyEt.setTextColor(Color.WHITE);
        keyEt.setSingleLine(true);
        keyEt.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        keyEt.setBackground(roundedBg(Color.rgb(34, 25, 64), 12));
        keyEt.setPadding(dp(12), dp(10), dp(12), dp(10));
        box.addView(keyEt, matchWrapMargin(6));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        genBtn = btn("Gerar", ACCENT);
        genBtn.setOnClickListener(v -> generate());
        Button saveKey = btn("Salvar chave no aparelho", ACCENT2);
        saveKey.setOnClickListener(v -> saveAiKey());
        row.addView(genBtn); row.addView(saveKey);
        box.addView(row, matchWrapMargin(6));

        statusTv = txt("", 14, Color.rgb(255, 220, 130));
        box.addView(statusTv, matchWrapMargin(6));

        box.addView(txt("Musica e video sao gerados no aparelho e rotulados como locais: musica WAV sintetizada (nao IA) e video MP4 sem som (nao IA). Imagem local, quando aparece, tambem e rotulada como local.", 13, Color.rgb(170, 160, 210)), matchWrap());
        return box;
    }

    private View buildMinePanel() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(txt("Minhas criacoes", 19, Color.WHITE), matchWrapMargin(6));
        mineList = new LinearLayout(this);
        mineList.setOrientation(LinearLayout.VERTICAL);
        box.addView(mineList, matchWrap());
        return box;
    }

    private View buildPubPanel() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(txt("Feed do app (publicadas)", 19, Color.WHITE), matchWrapMargin(6));
        pubList = new LinearLayout(this);
        pubList.setOrientation(LinearLayout.VERTICAL);
        box.addView(pubList, matchWrap());
        return box;
    }

    private void showPanel(int which) {
        createBox.setVisibility(which == 0 ? View.VISIBLE : View.GONE);
        mineBox.setVisibility(which == 1 ? View.VISIBLE : View.GONE);
        pubBox.setVisibility(which == 2 ? View.VISIBLE : View.GONE);
        tabCreate.setBackground(roundedBg(which == 0 ? ACCENT : ACCENT2, 12));
        tabMine.setBackground(roundedBg(which == 1 ? ACCENT : ACCENT2, 12));
        tabPub.setBackground(roundedBg(which == 2 ? ACCENT : ACCENT2, 12));
    }

    // ---------- Geracao ----------
    private String selectedKind() {
        int i = kindSp.getSelectedItemPosition();
        if (i == 1) return "musica";
        if (i == 2) return "video";
        return "imagem";
    }

    private void generate() {
        String prompt = promptEt.getText().toString().trim();
        String kind = selectedKind();
        String style = String.valueOf(styleSp.getSelectedItem());
        if (prompt.isEmpty()) { setStatus("Escreva um pedido primeiro."); return; }
        if (SafetyFilter.isBlocked(prompt, style)) { setStatus(SafetyFilter.blockMessage()); return; }

        genBtn.setEnabled(false);
        genBtn.setText("Gerando...");
        final boolean useAi = aiCb.isChecked() && "imagem".equals(kind);
        setStatus(useAi ? "Pedindo imagem por IA real na internet... pode demorar, nao feche o app." : "Gerando no aparelho...");
        final String apiKey = prefs.getString("ai_key", "");
        final String model = modelEt.getText().toString().trim();

        new Thread(() -> {
            try {
                long now = System.currentTimeMillis();
                long seed = now ^ (long) prompt.hashCode() * 31L;
                Creation c = new Creation();
                c.id = Long.toString(now);
                c.title = prompt.length() > 42 ? prompt.substring(0, 42) + "..." : prompt;
                c.prompt = prompt;
                c.kind = kind;
                c.style = style;
                c.createdAt = now;
                c.likes = 0; c.liked = false; c.published = false; c.reported = false;

                String note = "";
                if ("imagem".equals(kind) && useAi) {
                    if (apiKey != null && !apiKey.trim().isEmpty()) {
                        try {
                            File f = MediaGen.createAiImage(store.dir(), prompt, style, apiKey.trim(), model);
                            c.filename = f.getName();
                            c.mime = f.getName().endsWith(".jpg") ? "image/jpeg" : "image/png";
                            c.origin = "ia_gemini_adulto";
                            note = "Imagem por IA com a chave do adulto salva neste aparelho.";
                        } catch (Exception aiErr) {
                            c.filename = "img_" + now + ".png";
                            c.mime = "image/png";
                            c.origin = "local_fallback";
                            MediaGen.createImage(new File(store.dir(), c.filename), prompt, style, seed);
                            String m = aiErr.getMessage() == null ? "erro" : aiErr.getMessage();
                            if (m.length() > 160) m = m.substring(0, 160);
                            note = "A IA com a chave falhou (" + m + ") - foi gerada imagem LOCAL rotulada como local, nao IA.";
                        }
                    } else {
                        try {
                            File f = MediaGen.createPollinationsImage(store.dir(), prompt, style, seed);
                            c.filename = f.getName();
                            c.mime = f.getName().endsWith(".png") ? "image/png" : (f.getName().endsWith(".webp") ? "image/webp" : "image/jpeg");
                            c.origin = "ia_pollinations";
                            note = "Imagem por IA real na internet (Pollinations, sem chave embutida).";
                        } catch (Exception aiErr) {
                            c.filename = "img_" + now + ".png";
                            c.mime = "image/png";
                            c.origin = "local_fallback";
                            MediaGen.createImage(new File(store.dir(), c.filename), prompt, style, seed);
                            String m = aiErr.getMessage() == null ? "erro" : aiErr.getMessage();
                            if (m.length() > 160) m = m.substring(0, 160);
                            note = "A IA na internet falhou (" + m + ") - foi gerada imagem LOCAL rotulada como local, nao IA. Confira a internet e tente de novo.";
                        }
                    }
                } else if ("imagem".equals(kind)) {
                    c.filename = "img_" + now + ".png";
                    c.mime = "image/png";
                    c.origin = "local";
                    MediaGen.createImage(new File(store.dir(), c.filename), prompt, style, seed);
                    note = "Imagem LOCAL desenhada por codigo no aparelho (PNG), nao IA - a opcao de IA estava desmarcada.";
                } else if ("musica".equals(kind)) {
                    c.filename = "mus_" + now + ".wav";
                    c.mime = "audio/wav";
                    c.origin = "musica_local";
                    MediaGen.createMusic(new File(store.dir(), c.filename), prompt, style, seed);
                    note = "Musica LOCAL (WAV sintetizado no aparelho, nao IA).";
                } else {
                    c.filename = "vid_" + now + ".mp4";
                    c.mime = "video/mp4";
                    c.origin = "video_local";
                    MediaGen.createVideo(new File(store.dir(), c.filename), prompt, style, seed);
                    note = "Video LOCAL (MP4 gerado no aparelho, sem som, nao IA).";
                }
                final String statusText = "Pronto! " + c.kindLabel() + " gerado e salvo em Minhas criacoes. " + note;

                if (SafetyFilter.isBlocked(c.prompt, c.title, c.style)) {
                    new File(store.dir(), c.filename).delete();
                    throw new Exception(SafetyFilter.blockMessage());
                }

                store.add(c);
                runOnUiThread(() -> {
                    genBtn.setEnabled(true); genBtn.setText("Gerar");
                    if ("imagem".equals(c.kind)) {
                        Bitmap b = loadScaled(new File(store.dir(), c.filename), 900);
                        if (b != null) { previewIv.setImageBitmap(b); previewIv.setVisibility(View.VISIBLE); }
                    }
                    setStatus(statusText);
                    refreshLists();
                    showPanel(1);
                });
            } catch (Exception e) {
                String msg = e.getMessage() == null ? "erro desconhecido" : e.getMessage();
                runOnUiThread(() -> {
                    genBtn.setEnabled(true); genBtn.setText("Gerar");
                    setStatus("Nao deu: " + msg);
                });
            }
        }).start();
    }

    private void saveAiKey() {
        String key = keyEt.getText().toString().trim();
        String model = modelEt.getText().toString().trim();
        if (!key.isEmpty()) {
            prefs.edit().putString("ai_key", key).apply();
            keyEt.setText("");
        }
        prefs.edit().putString("ai_model", model).apply();
        Toast.makeText(this, "Salvo so neste aparelho", Toast.LENGTH_SHORT).show();
        setStatus("Configuracao da IA salva neste aparelho.");
    }

    private void setStatus(String s) { statusTv.setText(s); }

    // ---------- Listas ----------
    private void refreshLists() {
        mineList.removeAllViews();
        pubList.removeAllViews();
        java.util.List<Creation> all = store.all();
        if (all.isEmpty()) {
            mineList.addView(txt("Nenhuma criacao ainda. Va em Criar e gere a primeira.", 14, Color.rgb(190, 180, 230)), matchWrapMargin(8));
        }
        for (Creation c : all) mineList.addView(makeCard(c, false), matchWrapMargin(10));

        java.util.List<Creation> pubs = store.published();
        if (pubs.isEmpty()) {
            pubList.addView(txt("Nada publicado ainda. Abra uma criacao em Minhas e toque Publicar.", 14, Color.rgb(190, 180, 230)), matchWrapMargin(8));
        }
        for (Creation c : pubs) pubList.addView(makeCard(c, true), matchWrapMargin(10));
    }

    private View makeCard(final Creation c, boolean publishedTab) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundedBg(CARD, 16));
        card.setPadding(dp(12), dp(12), dp(12), dp(12));

        if ("imagem".equals(c.kind)) {
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            Bitmap b = loadScaled(fileOf(c), 700);
            if (b != null) iv.setImageBitmap(b);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(180));
            lp.setMargins(0, 0, 0, dp(8));
            card.addView(iv, lp);
        } else {
            TextView big = txt("musica".equals(c.kind) ? "♪ Musica" : "▶ Video", 20, Color.WHITE);
            big.getPaint().setFakeBoldText(true);
            card.addView(big, matchWrapMargin(4));
        }

        TextView t = txt(c.title, 17, Color.WHITE);
        t.getPaint().setFakeBoldText(true);
        card.addView(t, matchWrapMargin(2));

        String date = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(new Date(c.createdAt));
        card.addView(txt(c.kindLabel() + " • " + c.style + " • " + date + " • ♥ " + c.likes, 13, Color.rgb(190, 180, 230)), matchWrapMargin(2));
        TextView pr = txt(c.prompt, 13, Color.rgb(210, 200, 245));
        pr.setMaxLines(2);
        card.addView(pr, matchWrapMargin(6));
        card.addView(txt(c.originLabel(), 13, Color.rgb(255, 220, 130)), matchWrapMargin(6));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        Button open = btn("Abrir", ACCENT);
        open.setOnClickListener(v -> openCreation(c));
        row.addView(open);

        Button save = btn("Salvar no aparelho", ACCENT2);
        save.setOnClickListener(v -> exportCreation(c));
        row.addView(save);

        if (!publishedTab) {
            Button pub = btn(c.published ? "Despublicar" : "Publicar", c.published ? Color.rgb(200, 120, 60) : ACCENT);
            pub.setOnClickListener(v -> togglePublish(c));
            row.addView(pub);
            Button del = btn("Apagar", Color.rgb(190, 60, 80));
            del.setOnClickListener(v -> confirmDelete(c));
            row.addView(del);
        } else {
            Button like = btn(c.liked ? "Curtido ♥" : "Curtir ♥", ACCENT);
            like.setOnClickListener(v -> {
                if (!c.liked) { c.liked = true; c.likes++; store.save(); refreshLists(); }
            });
            row.addView(like);
            Button report = btn("Denunciar", Color.rgb(190, 60, 80));
            report.setOnClickListener(v -> {
                c.reported = true; c.published = false; store.save(); refreshLists();
                Toast.makeText(this, "Denunciada: saiu do feed e nao pode republicar", Toast.LENGTH_SHORT).show();
            });
            row.addView(report);
        }
        card.addView(row, matchWrap());
        return card;
    }

    private File fileOf(Creation c) { return new File(store.dir(), c.filename); }

    private void togglePublish(Creation c) {
        if (!c.published) {
            if (c.reported) {
                Toast.makeText(this, "Esta criacao foi denunciada e nao pode voltar ao feed", Toast.LENGTH_LONG).show();
                return;
            }
            if (SafetyFilter.isBlocked(c.prompt, c.title, c.style)) {
                Toast.makeText(this, SafetyFilter.blockMessage(), Toast.LENGTH_LONG).show();
                return;
            }
            c.published = true;
        } else {
            c.published = false;
        }
        store.save();
        refreshLists();
        Toast.makeText(this, c.published ? "Publicada no feed do app" : "Despublicada", Toast.LENGTH_SHORT).show();
    }

    private void confirmDelete(final Creation c) {
        new AlertDialog.Builder(this)
            .setTitle("Apagar criacao?")
            .setMessage(c.title)
            .setPositiveButton("Apagar", (d, w) -> {
                fileOf(c).delete();
                store.remove(c);
                refreshLists();
            })
            .setNegativeButton("Cancelar", null)
            .show();
    }

    private void openCreation(Creation c) {
        File f = fileOf(c);
        if (!f.exists()) { Toast.makeText(this, "Arquivo nao encontrado", Toast.LENGTH_SHORT).show(); return; }
        if ("imagem".equals(c.kind)) {
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            Bitmap b = loadScaled(f, 1200);
            if (b != null) iv.setImageBitmap(b);
            new AlertDialog.Builder(this).setTitle(c.title).setView(iv)
                .setPositiveButton("Fechar", null).show();
        } else if ("musica".equals(c.kind)) {
            playMusic(f);
        } else {
            showVideo(c, f);
        }
    }

    private void playMusic(File f) {
        try {
            stopPlayer();
            player = new MediaPlayer();
            player.setDataSource(f.getAbsolutePath());
            player.prepare();
            player.setOnCompletionListener(mp -> { /* fica parado no fim */ });
            player.start();
            Toast.makeText(this, "Tocando...", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Nao tocou: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void stopPlayer() {
        try { if (player != null) { player.stop(); player.release(); } } catch (Exception ignored) {}
        player = null;
    }

    private void showVideo(Creation c, File f) {
        VideoView vv = new VideoView(this);
        vv.setVideoPath(f.getAbsolutePath());
        MediaController mc = new MediaController(this);
        mc.setAnchorView(vv);
        vv.setMediaController(mc);
        vv.requestFocus();
        vv.setOnPreparedListener(mp -> vv.start());
        new AlertDialog.Builder(this)
            .setTitle(c.title)
            .setView(vv)
            .setPositiveButton("Fechar", (d, w) -> { try { vv.stopPlayback(); } catch (Exception ignored) {} })
            .show();
    }

    private void exportCreation(final Creation c) {
        setStatus("Salvando no aparelho...");
        new Thread(() -> {
            String result;
            try {
                result = copyToDevice(c);
            } catch (Exception e) {
                result = "Nao salvou: " + (e.getMessage() == null ? "erro" : e.getMessage());
            }
            final String msg = result;
            runOnUiThread(() -> setStatus(msg));
        }).start();
    }

    private String copyToDevice(Creation c) throws Exception {
        File src = fileOf(c);
        if (!src.exists()) throw new Exception("arquivo nao encontrado");
        String ext = c.filename.contains(".") ? c.filename.substring(c.filename.lastIndexOf('.')) : "";
        String name = "gerador_" + c.id + ext;
        if (Build.VERSION.SDK_INT >= 29) {
            Uri collection;
            String rel;
            if ("imagem".equals(c.kind)) { collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI; rel = "Pictures/GeradorMidia"; }
            else if ("musica".equals(c.kind)) { collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI; rel = "Music/GeradorMidia"; }
            else { collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI; rel = "Movies/GeradorMidia"; }
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            v.put(MediaStore.MediaColumns.MIME_TYPE, c.mime);
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, rel);
            Uri uri = getContentResolver().insert(collection, v);
            if (uri == null) throw new Exception("o Android nao deixou salvar");
            OutputStream os = getContentResolver().openOutputStream(uri);
            FileInputStream is = new FileInputStream(src);
            byte[] buf = new byte[8192]; int n;
            while ((n = is.read(buf)) > 0) os.write(buf, 0, n);
            is.close(); os.close();
            return "Salvo no aparelho em " + rel + " como " + name;
        } else {
            File base = getExternalFilesDir(null);
            File dir = new File(base, "GeradorMidia");
            if (!dir.exists()) dir.mkdirs();
            File dst = new File(dir, name);
            FileInputStream is = new FileInputStream(src);
            java.io.FileOutputStream os = new java.io.FileOutputStream(dst);
            byte[] buf = new byte[8192]; int n;
            while ((n = is.read(buf)) > 0) os.write(buf, 0, n);
            is.close(); os.close();
            return "Salvo em " + dst.getAbsolutePath();
        }
    }

    private Bitmap loadScaled(File f, int maxSize) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getAbsolutePath(), o);
            int size = Math.max(o.outWidth, o.outHeight);
            int scale = 1;
            while (size / (scale * 2) >= maxSize && scale < 32) scale *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = scale;
            return BitmapFactory.decodeFile(f.getAbsolutePath(), o2);
        } catch (Exception e) {
            return null;
        }
    }
}
