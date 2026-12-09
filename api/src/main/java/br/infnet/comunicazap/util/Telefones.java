package br.infnet.comunicazap.util;

/** Regras de formato de telefone (55 + DDD + número, 12 ou 13 dígitos). */
public final class Telefones {

    private Telefones() {
    }

    /** Remove tudo que não é dígito e acrescenta 55 quando o número veio só com DDD. */
    public static String normalizar(String telefone) {
        if (telefone == null) return "";
        String d = telefone.replaceAll("\\D", "");
        if (d.length() == 10 || d.length() == 11) d = "55" + d;
        return d;
    }

    public static boolean valido(String telefoneNormalizado) {
        return telefoneNormalizado != null
                && telefoneNormalizado.matches("55\\d{10,11}")
                && !telefoneNormalizado.substring(2, 4).startsWith("0");
    }

    /**
     * Chave usada para comparar números com e sem o nono dígito.
     * O WhatsApp às vezes devolve celulares antigos com 12 dígitos (sem o 9).
     */
    public static String chaveComparacao(String telefone) {
        String d = normalizar(telefone);
        if (d.length() == 13 && d.startsWith("55") && d.charAt(4) == '9') {
            return d.substring(0, 4) + d.substring(5);
        }
        return d;
    }

    /** Extrai os dígitos de um chatId do WhatsApp (ex.: 5521999999999@c.us). */
    public static String deChatId(String chatId) {
        if (chatId == null) return "";
        int arroba = chatId.indexOf('@');
        return (arroba >= 0 ? chatId.substring(0, arroba) : chatId).replaceAll("\\D", "");
    }

    public static String formatar(String t) {
        if (t == null || t.length() < 12) return t;
        String ddd = t.substring(2, 4);
        String resto = t.substring(4);
        int meio = resto.length() - 4;
        return "+55 (" + ddd + ") " + resto.substring(0, meio) + "-" + resto.substring(meio);
    }
}
