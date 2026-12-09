package br.infnet.comunicazap.cli.view;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * View do terminal: só mostra informações e lê o que o usuário digita. Não tem regra de negócio.
 */
public class Console {

    public static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    public static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Scanner in;
    private final PrintStream out;

    public Console() {
        this.out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        this.in = new Scanner(System.in, StandardCharsets.UTF_8);
    }

    // --------------------------------------------------------------- saída

    public void titulo(String t) {
        out.println();
        out.println("=== " + t + " " + "=".repeat(Math.max(3, 50 - t.length())));
    }

    public void linha(String t) { out.println(t); }
    public void vazio() { out.println(); }
    public void sucesso(String t) { out.println("[OK] " + t); }
    public void erro(String t) { out.println("[ERRO] " + t); }
    public void aviso(String t) { out.println("[!] " + t); }
    public void info(String t) { out.println("    " + t); }
    public void semQuebra(String t) { out.print(t); out.flush(); }

    /** Imprime uma tabela simples com colunas alinhadas. */
    public void tabela(List<String> cabecalho, List<List<String>> linhas) {
        if (linhas.isEmpty()) {
            out.println("(nenhum registro)");
            return;
        }
        int[] larg = new int[cabecalho.size()];
        for (int i = 0; i < cabecalho.size(); i++) larg[i] = cabecalho.get(i).length();
        for (List<String> l : linhas)
            for (int i = 0; i < l.size() && i < larg.length; i++) larg[i] = Math.min(40, Math.max(larg[i], tam(l.get(i))));
        out.println(formatar(cabecalho, larg));
        StringBuilder sep = new StringBuilder();
        for (int w : larg) sep.append("-".repeat(w)).append("-+-");
        out.println(sep.substring(0, sep.length() - 2));
        for (List<String> l : linhas) out.println(formatar(l, larg));
    }

    private static int tam(String s) {
        return s == null ? 0 : s.length();
    }

    private static String formatar(List<String> cols, int[] larg) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < larg.length; i++) {
            String v = i < cols.size() && cols.get(i) != null ? cols.get(i).replace('\n', ' ') : "";
            if (v.length() > larg[i]) v = v.substring(0, larg[i] - 1) + "…";
            sb.append(v).append(" ".repeat(larg[i] - v.length()));
            if (i < larg.length - 1) sb.append(" | ");
        }
        return sb.toString();
    }

    // --------------------------------------------------------------- entrada

    public String lerTexto(String rotulo) {
        out.print(rotulo + ": ");
        out.flush();
        if (!in.hasNextLine()) throw new EntradaEncerradaException();
        return in.nextLine().trim();
    }

    public String lerTextoObrigatorio(String rotulo) {
        while (true) {
            String t = lerTexto(rotulo);
            if (!t.isBlank()) return t;
            erro("Campo obrigatório.");
        }
    }

    /** Texto de várias linhas, encerrado por uma linha com apenas um ponto. */
    public String lerTextoLongo(String rotulo) {
        out.println(rotulo + " (termine com uma linha contendo apenas .)");
        List<String> linhas = new ArrayList<>();
        while (true) {
            if (!in.hasNextLine()) throw new EntradaEncerradaException();
            String l = in.nextLine();
            if (l.trim().equals(".")) break;
            linhas.add(l);
        }
        return String.join("\n", linhas).trim();
    }

    public Integer lerInteiroOpcional(String rotulo) {
        while (true) {
            String t = lerTexto(rotulo);
            if (t.isBlank()) return null;
            try {
                return Integer.parseInt(t);
            } catch (NumberFormatException e) {
                erro("Digite um número.");
            }
        }
    }

    public int lerInteiro(String rotulo) {
        while (true) {
            Integer v = lerInteiroOpcional(rotulo);
            if (v != null) return v;
            erro("Digite um número.");
        }
    }

    public boolean confirmar(String pergunta) {
        String r = lerTexto(pergunta + " (s/n)").toLowerCase();
        return r.startsWith("s");
    }

    public LocalDate lerData(String rotulo) {
        while (true) {
            String t = lerTexto(rotulo + " (dd/mm/aaaa)");
            try {
                return LocalDate.parse(t, DATA);
            } catch (Exception e) {
                erro("Data inválida.");
            }
        }
    }

    /** Aceita "dd/mm/aaaa hh:mm" ou "+N" (daqui a N minutos). */
    public LocalDateTime lerDataHora(String rotulo) {
        while (true) {
            String t = lerTexto(rotulo + " (dd/mm/aaaa hh:mm ou +minutos)");
            try {
                if (t.startsWith("+")) {
                    return LocalDateTime.now().plusMinutes(Long.parseLong(t.substring(1).trim())).withNano(0);
                }
                return LocalDateTime.parse(t, DATA_HORA);
            } catch (Exception e) {
                erro("Data/hora inválida.");
            }
        }
    }

    public void pausar() {
        lerTexto("\nENTER para continuar");
    }

    // --------------------------------------------------------------- formatação de dados da API

    public static String texto(Map<String, Object> m, String chave) {
        Object v = m.get(chave);
        return v == null ? "" : String.valueOf(v);
    }

    public static String dataHora(Object iso) {
        if (iso == null || String.valueOf(iso).isBlank() || "null".equals(String.valueOf(iso))) return "-";
        try {
            return LocalDateTime.parse(String.valueOf(iso)).format(DATA_HORA);
        } catch (Exception e) {
            try {
                return LocalDate.parse(String.valueOf(iso)).format(DATA);
            } catch (Exception e2) {
                return String.valueOf(iso);
            }
        }
    }

    /** Lançada quando a entrada padrão termina (ex.: Ctrl+Z / Ctrl+D). */
    public static class EntradaEncerradaException extends RuntimeException {
    }
}
