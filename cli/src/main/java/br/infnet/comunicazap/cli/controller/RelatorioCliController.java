package br.infnet.comunicazap.cli.controller;

import br.infnet.comunicazap.cli.http.ApiClient;
import br.infnet.comunicazap.cli.view.Console;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;

/** Tela do UC07 · Gerar Relatório de Engajamento. */
public class RelatorioCliController extends CliBase {

    public RelatorioCliController(ApiClient api, Console tela) {
        super(api, tela);
    }

    public void gerar() {
        executar(() -> {
            tela.titulo("Relatório de engajamento");
            LocalDate inicio = tela.lerData("Data inicial");
            LocalDate fim = tela.lerData("Data final");
            Map<String, Object> r = api.postObjeto("/api/relatorios", Map.of("inicio", inicio.toString(), "fim", fim.toString()));
            int enviadas = ((Number) r.get("totalEnviadas")).intValue();
            if (enviadas == 0) {
                tela.aviso("Não há envios registrados no período selecionado.");
                return;
            }
            tela.linha("Período: " + inicio.format(Console.DATA) + " a " + fim.format(Console.DATA));
            tela.linha("Mensagens enviadas ...: " + enviadas);
            tela.linha("Entregues ............: " + r.get("totalEntregues"));
            tela.linha("Lidas ................: " + r.get("totalLidas"));
            tela.linha("Falhas de entrega ....: " + r.get("totalFalhas")
                    + String.format(Locale.ROOT, " (%.1f%%)", ((Number) r.get("taxaFalha")).doubleValue() * 100));
            if (tela.confirmar("Exportar para planilha (CSV)?")) {
                String csv = String.valueOf(api.get("/api/relatorios/" + r.get("id") + "/exportacao?formato=csv"));
                Path arquivo = Path.of("relatorio_engajamento_" + inicio + "_a_" + fim + ".csv");
                try {
                    Files.writeString(arquivo, csv, StandardCharsets.UTF_8);
                    tela.sucesso("Arquivo gerado: " + arquivo.toAbsolutePath());
                } catch (IOException e) {
                    tela.erro("Não foi possível gravar o arquivo: " + e.getMessage());
                }
            }
        });
    }
}
