package br.infnet.comunicazap.model;

import br.infnet.comunicazap.model.enums.StatusEnvio;
import br.infnet.comunicazap.model.exception.RegraNegocioException;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

/**
 * C12 · Consolidação de envios e falhas em um período (RF07, UC07).
 * TP4 (MR06): passa a mostrar também entregues e lidas.
 */
public class RelatorioEngajamento {

    private int id;
    private final LocalDate periodoInicio;
    private final LocalDate periodoFim;
    private int totalEnviadas;
    private int totalFalhas;
    private int totalEntregues;
    private int totalLidas;
    private final LocalDateTime dataGeracao;
    private final int gestorId;

    public RelatorioEngajamento(int id, LocalDate periodoInicio, LocalDate periodoFim, int totalEnviadas,
                                int totalFalhas, int totalEntregues, int totalLidas,
                                LocalDateTime dataGeracao, int gestorId) {
        if (periodoInicio == null || periodoFim == null) throw new RegraNegocioException("Informe o período");
        if (periodoFim.isBefore(periodoInicio))
            throw new RegraNegocioException("A data final deve ser igual ou posterior à data inicial");
        this.id = id;
        this.periodoInicio = periodoInicio;
        this.periodoFim = periodoFim;
        this.totalEnviadas = totalEnviadas;
        this.totalFalhas = totalFalhas;
        this.totalEntregues = totalEntregues;
        this.totalLidas = totalLidas;
        this.dataGeracao = dataGeracao;
        this.gestorId = gestorId;
    }

    /** UC07 passo 3: consolida os envios processados dentro do período. */
    public void consolidar(List<Envio> envios) {
        totalEnviadas = totalFalhas = totalEntregues = totalLidas = 0;
        for (Envio e : envios) {
            if (e.getDataHoraEnvio() == null || e.getStatus() == StatusEnvio.PENDENTE) continue;
            LocalDate dia = e.getDataHoraEnvio().toLocalDate();
            if (dia.isBefore(periodoInicio) || dia.isAfter(periodoFim)) continue;
            totalEnviadas++;
            switch (e.getStatus()) {
                case FALHA -> totalFalhas++;
                case ENTREGUE -> totalEntregues++;
                case LIDO -> {
                    totalEntregues++;
                    totalLidas++;
                }
                default -> { }
            }
        }
    }

    @JsonIgnore
    public boolean temDados() {
        return totalEnviadas > 0;
    }

    @JsonProperty("taxaFalha")
    public double taxaFalha() {
        return totalEnviadas == 0 ? 0 : (double) totalFalhas / totalEnviadas;
    }

    @JsonProperty("taxaLeitura")
    public double taxaLeitura() {
        return totalEnviadas == 0 ? 0 : (double) totalLidas / totalEnviadas;
    }

    /** UC07 FA2: exporta como planilha CSV (abre no Excel). */
    public String exportar(String formato) {
        if (!"csv".equalsIgnoreCase(formato)) throw new RegraNegocioException("Formato de exportação suportado: csv");
        return "periodoInicio;periodoFim;totalEnviadas;totalFalhas;totalEntregues;totalLidas;taxaFalha;taxaLeitura;dataGeracao\n"
                + periodoInicio + ";" + periodoFim + ";" + totalEnviadas + ";" + totalFalhas + ";" + totalEntregues + ";"
                + totalLidas + ";" + String.format(Locale.ROOT, "%.4f", taxaFalha()) + ";"
                + String.format(Locale.ROOT, "%.4f", taxaLeitura()) + ";" + dataGeracao + "\n";
    }

    public void definirId(int id) { this.id = id; }
    public int getId() { return id; }
    public LocalDate getPeriodoInicio() { return periodoInicio; }
    public LocalDate getPeriodoFim() { return periodoFim; }
    public int getTotalEnviadas() { return totalEnviadas; }
    public int getTotalFalhas() { return totalFalhas; }
    public int getTotalEntregues() { return totalEntregues; }
    public int getTotalLidas() { return totalLidas; }
    public LocalDateTime getDataGeracao() { return dataGeracao; }
    public int getGestorId() { return gestorId; }
}
