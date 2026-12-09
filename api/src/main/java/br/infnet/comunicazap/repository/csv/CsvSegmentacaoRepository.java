package br.infnet.comunicazap.repository.csv;

import br.infnet.comunicazap.model.Segmentacao;
import br.infnet.comunicazap.repository.SegmentacaoRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.nio.file.Path;
import java.util.Optional;

import static br.infnet.comunicazap.repository.csv.CsvArquivo.*;

/** segmentacoes.csv — contatoIds separados por "|". */
@Repository
public class CsvSegmentacaoRepository extends CsvRepositorioBase<Segmentacao> implements SegmentacaoRepository {

    public static final String CABECALHO = "id;campanhaId;categoriaId;regiao;totalContatos;contatoIds;dataGeracao";

    public CsvSegmentacaoRepository(@Value("${comunicazap.dados.pasta:dados}") String pasta) {
        super(Path.of(pasta).resolve("segmentacoes.csv"), CABECALHO);
    }

    @Override
    public Optional<Segmentacao> findByCampanhaId(int campanhaId) {
        return findAll().stream().filter(s -> s.getCampanhaId() == campanhaId).findFirst();
    }

    @Override
    protected Segmentacao deLinha(String[] c) {
        return new Segmentacao(inteiro(c, 0), inteiro(c, 1), inteiroOuNulo(c, 2), campo(c, 3),
                listaInteiros(c, 5), dataHora(c, 6));
    }

    @Override
    protected String[] paraLinha(Segmentacao x) {
        return new String[]{txt(x.getId()), txt(x.getCampanhaId()), txt(x.getCategoriaId()), x.getRegiao(),
                txt(x.getTotalContatos()), juntar(x.getContatoIds(), "|"), txt(x.getDataGeracao())};
    }

    @Override
    protected int idDe(Segmentacao x) { return x.getId(); }

    @Override
    protected void atribuirId(Segmentacao x, int id) { x.definirId(id); }
}
