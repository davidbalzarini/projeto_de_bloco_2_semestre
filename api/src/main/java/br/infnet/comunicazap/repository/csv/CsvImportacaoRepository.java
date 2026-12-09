package br.infnet.comunicazap.repository.csv;

import br.infnet.comunicazap.model.ImportacaoPlanilha;
import br.infnet.comunicazap.repository.ImportacaoRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.nio.file.Path;

import static br.infnet.comunicazap.repository.csv.CsvArquivo.*;

/** importacoes.csv — linhas rejeitadas separadas por "||". */
@Repository
public class CsvImportacaoRepository extends CsvRepositorioBase<ImportacaoPlanilha> implements ImportacaoRepository {

    public static final String CABECALHO = "id;nomeArquivo;dataHora;totalLinhas;totalImportados;linhasRejeitadas;operadorId;confirmada";

    public CsvImportacaoRepository(@Value("${comunicazap.dados.pasta:dados}") String pasta) {
        super(Path.of(pasta).resolve("importacoes.csv"), CABECALHO);
    }

    @Override
    protected ImportacaoPlanilha deLinha(String[] c) {
        return new ImportacaoPlanilha(inteiro(c, 0), campo(c, 1), dataHora(c, 2), inteiro(c, 3), inteiro(c, 4),
                listaTextos(c, 5), inteiro(c, 6), booleano(c, 7));
    }

    @Override
    protected String[] paraLinha(ImportacaoPlanilha x) {
        return new String[]{txt(x.getId()), x.getNomeArquivo(), txt(x.getDataHora()), txt(x.getTotalLinhas()),
                txt(x.getTotalImportados()), juntar(x.getLinhasRejeitadas(), "||"), txt(x.getOperadorId()),
                txt(x.isConfirmada())};
    }

    @Override
    protected int idDe(ImportacaoPlanilha x) { return x.getId(); }

    @Override
    protected void atribuirId(ImportacaoPlanilha x, int id) { x.definirId(id); }
}
