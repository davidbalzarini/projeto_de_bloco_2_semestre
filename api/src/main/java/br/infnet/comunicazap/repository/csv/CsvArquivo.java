package br.infnet.comunicazap.repository.csv;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Leitura e escrita de arquivos CSV com separador ";".
 * Campos com ";", aspas ou quebra de linha são gravados entre aspas (o texto de um template pode ter várias linhas).
 * A gravação é feita num arquivo temporário e depois movida, para não corromper o CSV se o programa cair no meio.
 */
public final class CsvArquivo {

    public static final char SEPARADOR = ';';

    private CsvArquivo() {
    }

    /** Lê o arquivo e devolve as linhas de dados (sem o cabeçalho), já quebradas em campos. */
    public static List<String[]> ler(Path arquivo, String cabecalho) {
        List<String[]> linhas = new ArrayList<>();
        if (!Files.exists(arquivo)) return linhas;
        try (BufferedReader br = Files.newBufferedReader(arquivo, StandardCharsets.UTF_8)) {
            StringBuilder conteudo = new StringBuilder();
            char[] buf = new char[8192];
            int n;
            while ((n = br.read(buf)) != -1) conteudo.append(buf, 0, n);
            List<List<String>> registros = parse(conteudo.toString());
            boolean primeiro = true;
            for (List<String> r : registros) {
                if (primeiro) { // pula o cabeçalho
                    primeiro = false;
                    continue;
                }
                if (r.size() == 1 && r.get(0).isBlank()) continue;
                linhas.add(r.toArray(new String[0]));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Erro ao ler " + arquivo + ": " + e.getMessage(), e);
        }
        return linhas;
    }

    public static void escrever(Path arquivo, String cabecalho, List<String[]> linhas) {
        try {
            if (arquivo.getParent() != null) Files.createDirectories(arquivo.getParent());
            Path tmp = arquivo.resolveSibling(arquivo.getFileName() + ".tmp");
            try (BufferedWriter bw = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                bw.write(cabecalho);
                bw.newLine();
                for (String[] campos : linhas) {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < campos.length; i++) {
                        if (i > 0) sb.append(SEPARADOR);
                        sb.append(escapar(campos[i]));
                    }
                    bw.write(sb.toString());
                    bw.newLine();
                }
            }
            try {
                Files.move(tmp, arquivo, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                Files.move(tmp, arquivo, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Erro ao gravar " + arquivo + ": " + e.getMessage(), e);
        }
    }

    static String escapar(String v) {
        if (v == null) return "";
        if (v.indexOf(SEPARADOR) >= 0 || v.indexOf('"') >= 0 || v.indexOf('\n') >= 0 || v.indexOf('\r') >= 0) {
            return '"' + v.replace("\"", "\"\"") + '"';
        }
        return v;
    }

    /** Quebra o texto em registros, respeitando campos entre aspas (inclusive com quebra de linha). */
    public static List<List<String>> parse(String texto) {
        return parse(texto, SEPARADOR);
    }

    public static List<List<String>> parse(String texto, char separador) {
        List<List<String>> registros = new ArrayList<>();
        List<String> atual = new ArrayList<>();
        StringBuilder campo = new StringBuilder();
        boolean entreAspas = false;
        String t = texto.startsWith("﻿") ? texto.substring(1) : texto;
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (entreAspas) {
                if (c == '"') {
                    if (i + 1 < t.length() && t.charAt(i + 1) == '"') {
                        campo.append('"');
                        i++;
                    } else {
                        entreAspas = false;
                    }
                } else {
                    campo.append(c);
                }
            } else if (c == '"') {
                entreAspas = true;
            } else if (c == separador) {
                atual.add(campo.toString());
                campo.setLength(0);
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < t.length() && t.charAt(i + 1) == '\n') i++;
                atual.add(campo.toString());
                campo.setLength(0);
                registros.add(atual);
                atual = new ArrayList<>();
            } else {
                campo.append(c);
            }
        }
        if (campo.length() > 0 || !atual.isEmpty()) {
            atual.add(campo.toString());
            registros.add(atual);
        }
        return registros;
    }

    // ------------------------------------------------ conversões usadas pelos repositórios

    public static String campo(String[] c, int i) {
        return i < c.length ? c[i] : "";
    }

    public static int inteiro(String[] c, int i) {
        String v = campo(c, i).trim();
        return v.isEmpty() ? 0 : Integer.parseInt(v);
    }

    public static Integer inteiroOuNulo(String[] c, int i) {
        String v = campo(c, i).trim();
        return v.isEmpty() ? null : Integer.valueOf(v);
    }

    public static boolean booleano(String[] c, int i) {
        return Boolean.parseBoolean(campo(c, i).trim());
    }

    public static LocalDateTime dataHora(String[] c, int i) {
        String v = campo(c, i).trim();
        return v.isEmpty() ? null : LocalDateTime.parse(v);
    }

    public static LocalDate data(String[] c, int i) {
        String v = campo(c, i).trim();
        return v.isEmpty() ? null : LocalDate.parse(v);
    }

    public static List<Integer> listaInteiros(String[] c, int i) {
        List<Integer> r = new ArrayList<>();
        for (String p : campo(c, i).split("\\|")) if (!p.isBlank()) r.add(Integer.parseInt(p.trim()));
        return r;
    }

    public static List<String> listaTextos(String[] c, int i) {
        List<String> r = new ArrayList<>();
        String v = campo(c, i);
        if (v.isEmpty()) return r;
        for (String p : v.split("\\|\\|")) r.add(p);
        return r;
    }

    public static String txt(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    public static String juntar(List<?> lista, String sep) {
        StringBuilder sb = new StringBuilder();
        for (Object o : lista) {
            if (sb.length() > 0) sb.append(sep);
            sb.append(o);
        }
        return sb.toString();
    }
}
