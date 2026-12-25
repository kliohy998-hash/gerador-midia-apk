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

    public String kindLabel() {
        if ("video".equals(kind)) return "Video";
        if ("musica".equals(kind)) return "Musica";
        return "Imagem";
    }
}
