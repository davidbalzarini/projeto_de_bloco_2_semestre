package br.infnet.comunicazap.repository.csv;

import br.infnet.comunicazap.model.RelatorioEngajamento;
import br.infnet.comunicazap.repository.RelatorioRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.nio.file.Path;

import static br.infnet.comunicazap.repository.csv.CsvArquivo.*;

/** relatorios.csv — histórico dos relatórios gerados pelo Gestor. */
@Repository
public class CsvRelatorioRepository extends CsvRepositorioBase<RelatorioEngajamento> implements RelatorioRepository {

    public static final String CABECALHO = "id;periodoInicio;periodoFim;totalEnviadas;totalFalhas;totalEntregues;"
            + "totalLidas;dataGeracao;gestorId";

    public CsvRelatorioRepository(@Value("${comunicazap.dados.pasta:dados}") String pasta) {
        super(Path.of(pasta).resolve("relatorios.csv"), CABECALHO);
    }

    @Override
    protected RelatorioEngajamento deLinha(String[] c) {
        return new RelatorioEngajamento(inteiro(c, 0), data(c, 1), data(c, 2), inteiro(c, 3), inteiro(c, 4),
                inteiro(c, 5), inteiro(c, 6), dataHora(c, 7), inteiro(c, 8));
    }

    @Override
    protected String[] paraLinha(RelatorioEngajamento x) {
        return new String[]{txt(x.getId()), txt(x.getPeriodoInicio()), txt(x.getPeriodoFim()), txt(x.getTotalEnviadas()),
                txt(x.getTotalFalhas()), txt(x.getTotalEntregues()), txt(x.getTotalLidas()), txt(x.getDataGeracao()),
                txt(x.getGestorId())};
    }

    @Override
    protected int idDe(RelatorioEngajamento x) { return x.getId(); }

    @Override
    protected void atribuirId(RelatorioEngajamento x, int id) { x.definirId(id); }
}
