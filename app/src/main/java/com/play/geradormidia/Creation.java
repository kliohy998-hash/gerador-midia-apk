package com.play.geradormidia;

public class Creation {
    public String id;
    public String title;
    public String prompt;
    public String kind;      // imagem | video | musica
    public String style;
    public String filename;  // arquivo dentro de filesDir/criacoes
    public String mime;
    public long createdAt;
    public int likes;
    public boolean liked;
    public boolean published;
    public boolean reported; // denunciada: sai do feed e nao republica
    public String origin;    // de onde veio de verdade (ia_pollinations, ia_gemini_adulto, local, local_fallback, musica_local, video_local)

    public String originLabel() {
        if ("ia_pollinations".equals(origin)) return "Imagem por IA real (internet, sem chave embutida)";
        if ("ia_gemini_adulto".equals(origin)) return "Imagem por IA (chave do adulto salva neste aparelho)";
        if ("local_fallback".equals(origin)) return "Imagem LOCAL no aparelho (a IA falhou/sem internet)";
        if ("musica_local".equals(origin)) return "Musica LOCAL (WAV sintetizado no aparelho, nao IA)";
        if ("video_local".equals(origin)) return "Video LOCAL (MP4 no aparelho, sem som, nao IA)";
        if ("local".equals(origin)) return "Imagem LOCAL no aparelho (PNG por codigo, nao IA)";
        if ("musica".equals(kind)) return "Musica LOCAL (WAV sintetizado no aparelho, nao IA)";
        if ("video".equals(kind)) return "Video LOCAL (MP4 no aparelho, sem som, nao IA)";
        return "Imagem LOCAL no aparelho (PNG por codigo, nao IA)";
    }

    public String kindLabel() {
        if ("video".equals(kind)) return "Video";
        if ("musica".equals(kind)) return "Musica";
        return "Imagem";
    }
}
