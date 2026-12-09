package br.infnet.comunicazap.model;

import br.infnet.comunicazap.model.exception.RegraNegocioException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * C11 · Importação em lote de contatos (UC09).
 * TP4 (MR05): a planilha é um CSV exportado do Excel/Google Sheets com as colunas
 * nome;telefone;categorias;regiao (categorias separadas por "|").
 */
public class ImportacaoPlanilha {

    public static final List<String> COLUNAS = List.of("nome", "telefone", "categorias", "regiao");

    private int id;
    private final String nomeArquivo;
    private final LocalDateTime dataHora;
    private int totalLinhas;
    private int totalImportados;
    private final List<String> linhasRejeitadas = new ArrayList<>();
    private final int operadorId;
    private boolean confirmada;

    public ImportacaoPlanilha(int id, String nomeArquivo, LocalDateTime dataHora, int totalLinhas,
                              int totalImportados, List<String> linhasRejeitadas, int operadorId, boolean confirmada) {
        if (nomeArquivo == null || nomeArquivo.isBlank()) throw new RegraNegocioException("Nome do arquivo é obrigatório");
        this.id = id;
        this.nomeArquivo = nomeArquivo.trim();
        this.dataHora = dataHora;
        this.totalLinhas = totalLinhas;
        this.totalImportados = totalImportados;
        if (linhasRejeitadas != null) this.linhasRejeitadas.addAll(linhasRejeitadas);
        this.operadorId = operadorId;
        this.confirmada = confirmada;
    }

    /** UC09 passo 2: confere a extensão e o cabeçalho. Devolve o separador usado (; ou ,). */
    public String validarFormato(String cabecalho) {
        if (!nomeArquivo.toLowerCase(Locale.ROOT).endsWith(".csv"))
            throw new RegraNegocioException("Formato não suportado. Salve a planilha como CSV (.csv).");
        if (cabecalho == null || cabecalho.isBlank()) throw new RegraNegocioException("Arquivo vazio");
        String limpo = cabecalho.replace("﻿", "").trim().toLowerCase(Locale.ROOT);
        String separador = limpo.contains(";") ? ";" : ",";
        List<String> colunas = new ArrayList<>();
        for (String c : limpo.split(separador)) colunas.add(c.trim());
        if (colunas.size() < 3 || !colunas.subList(0, 3).equals(COLUNAS.subList(0, 3)))
            throw new RegraNegocioException("Cabeçalho inválido. Esperado: " + String.join(";", COLUNAS));
        return separador;
    }

    public void rejeitarLinha(int numeroLinha, String conteudo, String motivo) {
        linhasRejeitadas.add("Linha " + numeroLinha + ": " + motivo + " -> " + conteudo);
    }

    public void contarLinha() {
        totalLinhas++;
    }

    /** UC09 passo 5: registra o resultado após o operador confirmar. */
    public void confirmar(int importados) {
        this.totalImportados = importados;
        this.confirmada = true;
    }

    public void definirId(int id) { this.id = id; }
    public int getId() { return id; }
    public String getNomeArquivo() { return nomeArquivo; }
    public LocalDateTime getDataHora() { return dataHora; }
    public int getTotalLinhas() { return totalLinhas; }
    public int getTotalImportados() { return totalImportados; }
    public List<String> getLinhasRejeitadas() { return List.copyOf(linhasRejeitadas); }
    public int getOperadorId() { return operadorId; }
    public boolean isConfirmada() { return confirmada; }
}
