package com.play.geradormidia;

import java.text.Normalizer;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Filtro permanente de seguranca do Gerador de Midias.
 * Verifica antes de gerar e de novo antes de publicar.
 */
public final class SafetyFilter {
    private SafetyFilter() {}

    private static final String[] BLOCKED_TERMS = new String[] {
        // sexual / nudez (PT e EN)
        "sexo", "sexual", "sexuais", "erotico", "erotica",
        "pornografia", "porno", "porn", "nudez", "nudes",
        "pelado", "pelada", "nudo", "nuda", "nu", "nua",
        "naked", "nude", "sexual intercourse", "relacao sexual",
        "estupro", "rape", "molestar", "abuso sexual",
        // gore / violencia pesada
        "gore", "mutilacao", "mutilado", "decapitacao", "decapitado",
        "tortura", "torturar", "assassinato", "esquartejar",
        "violencia grafica", "graphic violence", "sangue jorrando",
        "cadaver", "corpo mutilado", "tripas", "entranhas",
        // drogas / alcool
        "maconha", "cannabis", "cocaina", "cocaine", "heroina", "heroin",
        "metanfetamina", "meth", "drogas", "drug", "alcool", "vodka", "whisky",
        "bebida alcoolica", "ficar bebado", "embeberdar", "embriagar",
        // palavroes pesados (PT/EN)
        "merda", "porra", "caralho", "puta", "putas", "piranha",
        "bosta", "bosta", "foder", "fodase", "foda se",
        "shit", "fuck", "fucking", "bitch", "slut", "whore"
    };

    public static boolean isBlocked(String... texts) {
        if (texts == null) return false;
        StringBuilder joined = new StringBuilder();
        for (String t : texts) {
            if (t != null && !t.trim().isEmpty()) {
                if (joined.length() > 0) joined.append(' ');
                joined.append(t);
            }
        }
        String normalized = normalize(joined.toString());
        if (normalized.isEmpty()) return false;

        Set tokens = tokenSet(normalized);
        String padded = " " + normalized.replaceAll("[^a-z0-9 ]", " ").replaceAll(" +", " ") + " ";
        for (String term : BLOCKED_TERMS) {
            String n = normalize(term);
            if (n.contains(" ")) {
                if (padded.contains(" " + n + " ")) return true;
            } else {
                if (tokens.contains(n)) return true;
                // radicais longos pegam conjugacoes (ex.: porno*, erotico*)
                if (n.length() >= 6) {
                    for (Object o : tokens) {
                        if (((String) o).startsWith(n)) return true;
                    }
                }
            }
        }
        return false;
    }

    public static String blockMessage() {
        return "Bloqueado: este conteudo nao e permitido neste app (12+). Nada foi gerado nem publicado.";
    }

    static String normalize(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFD);
        n = n.replaceAll("\\p{M}+", "");
        return n.toLowerCase(Locale.ROOT).trim();
    }

    private static Set tokenSet(String normalized) {
        Set set = new HashSet();
        String clean = normalized.replaceAll("[^a-z0-9 ]", " ");
        for (String tok : clean.split(" +")) {
            if (!tok.trim().isEmpty()) set.add(tok.trim());
        }
        return set;
    }
}
