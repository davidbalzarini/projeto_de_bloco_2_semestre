package br.infnet.comunicazap.repository.csv;

import br.infnet.comunicazap.model.Campanha;
import br.infnet.comunicazap.model.enums.StatusCampanha;
import br.infnet.comunicazap.repository.CampanhaRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.nio.file.Path;
import java.util.List;

import static br.infnet.comunicazap.repository.csv.CsvArquivo.*;

/** campanhas.csv */
@Repository
public class CsvCampanhaRepository extends CsvRepositorioBase<Campanha> implements CampanhaRepository {

    public static final String CABECALHO = "id;nome;dataHoraAgendada;status;dataCriacao;dataCancelamento;"
            + "dataConclusao;operadorId;canceladaPorId;templateId;intervaloSegundos";

    public CsvCampanhaRepository(@Value("${comunicazap.dados.pasta:dados}") String pasta) {
        super(Path.of(pasta).resolve("campanhas.csv"), CABECALHO);
    }

    @Override
    public List<Campanha> findByStatus(StatusCampanha status) {
        return findAll().stream().filter(c -> c.getStatus() == status).toList();
    }

    @Override
    public List<Campanha> findByTemplate(int templateId) {
        return findAll().stream().filter(c -> c.getTemplateId() == templateId).toList();
    }

    @Override
    protected Campanha deLinha(String[] c) {
        return new Campanha(inteiro(c, 0), campo(c, 1), dataHora(c, 2), StatusCampanha.valueOf(campo(c, 3)),
                dataHora(c, 4), dataHora(c, 5), dataHora(c, 6), inteiro(c, 7), inteiroOuNulo(c, 8),
                inteiro(c, 9), inteiro(c, 10));
    }

    @Override
    protected String[] paraLinha(Campanha x) {
        return new String[]{txt(x.getId()), x.getNome(), txt(x.getDataHoraAgendada()), x.getStatus().name(),
                txt(x.getDataCriacao()), txt(x.getDataCancelamento()), txt(x.getDataConclusao()),
                txt(x.getOperadorId()), txt(x.getCanceladaPorId()), txt(x.getTemplateId()), txt(x.getIntervaloSegundos())};
    }

    @Override
    protected int idDe(Campanha x) { return x.getId(); }

    @Override
    protected void atribuirId(Campanha x, int id) { x.definirId(id); }
}
