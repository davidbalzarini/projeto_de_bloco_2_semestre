package br.infnet.comunicazap.repository.csv;

import br.infnet.comunicazap.model.Envio;
import br.infnet.comunicazap.model.enums.StatusEnvio;
import br.infnet.comunicazap.repository.EnvioRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static br.infnet.comunicazap.repository.csv.CsvArquivo.*;

/** envios.csv */
@Repository
public class CsvEnvioRepository extends CsvRepositorioBase<Envio> implements EnvioRepository {

    public static final String CABECALHO = "id;campanhaId;contatoId;conteudo;status;idExterno;tentativas;"
            + "dataHoraEnvio;proximaTentativa;detalhe";

    public CsvEnvioRepository(@Value("${comunicazap.dados.pasta:dados}") String pasta) {
        super(Path.of(pasta).resolve("envios.csv"), CABECALHO);
    }

    @Override
    public List<Envio> findByCampanhaId(int campanhaId) {
        return findAll().stream().filter(e -> e.getCampanhaId() == campanhaId).toList();
    }

    @Override
    public List<Envio> findByContatoId(int contatoId) {
        return findAll().stream().filter(e -> e.getContatoId() == contatoId).toList();
    }

    /** Casa o id recebido no callback com o id devolvido no envio (pela chave da mensagem). */
    @Override
    public Optional<Envio> findByIdExterno(String idExterno) {
        String chave = Envio.chaveMensagem(idExterno);
        if (chave == null || chave.isBlank()) return Optional.empty();
        return findAll().stream()
                .filter(e -> Objects.equals(Envio.chaveMensagem(e.getIdExterno()), chave))
                .findFirst();
    }

    @Override
    protected Envio deLinha(String[] c) {
        return new Envio(inteiro(c, 0), inteiro(c, 1), inteiro(c, 2), campo(c, 3), StatusEnvio.valueOf(campo(c, 4)),
                campo(c, 5).isBlank() ? null : campo(c, 5), inteiro(c, 6), dataHora(c, 7), dataHora(c, 8),
                campo(c, 9).isBlank() ? null : campo(c, 9));
    }

    @Override
    protected String[] paraLinha(Envio x) {
        return new String[]{txt(x.getId()), txt(x.getCampanhaId()), txt(x.getContatoId()), x.getConteudo(),
                x.getStatus().name(), txt(x.getIdExterno()), txt(x.getTentativas()), txt(x.getDataHoraEnvio()),
                txt(x.getProximaTentativa()), txt(x.getDetalhe())};
    }

    @Override
    protected int idDe(Envio x) { return x.getId(); }

    @Override
    protected void atribuirId(Envio x, int id) { x.definirId(id); }
}
