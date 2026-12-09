package br.infnet.comunicazap.repository.csv;

import br.infnet.comunicazap.model.EventoStatus;
import br.infnet.comunicazap.model.enums.StatusEnvio;
import br.infnet.comunicazap.repository.EventoStatusRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.nio.file.Path;
import java.util.List;

import static br.infnet.comunicazap.repository.csv.CsvArquivo.*;

/** eventos_status.csv */
@Repository
public class CsvEventoStatusRepository extends CsvRepositorioBase<EventoStatus> implements EventoStatusRepository {

    public static final String CABECALHO = "id;envioId;status;dataHora;detalhe";

    public CsvEventoStatusRepository(@Value("${comunicazap.dados.pasta:dados}") String pasta) {
        super(Path.of(pasta).resolve("eventos_status.csv"), CABECALHO);
    }

    @Override
    public List<EventoStatus> findByEnvioId(int envioId) {
        return findAll().stream().filter(e -> e.getEnvioId() == envioId).toList();
    }

    @Override
    protected EventoStatus deLinha(String[] c) {
        return new EventoStatus(inteiro(c, 0), inteiro(c, 1), StatusEnvio.valueOf(campo(c, 2)), dataHora(c, 3), campo(c, 4));
    }

    @Override
    protected String[] paraLinha(EventoStatus x) {
        return new String[]{txt(x.getId()), txt(x.getEnvioId()), x.getStatus().name(), txt(x.getDataHora()), x.getDetalhe()};
    }

    @Override
    protected int idDe(EventoStatus x) { return x.getId(); }

    @Override
    protected void atribuirId(EventoStatus x, int id) { x.definirId(id); }
}
