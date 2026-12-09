package br.infnet.comunicazap.repository.csv;

import br.infnet.comunicazap.model.TemplateMensagem;
import br.infnet.comunicazap.repository.TemplateRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.nio.file.Path;

import static br.infnet.comunicazap.repository.csv.CsvArquivo.*;

/** templates.csv — o texto pode ter várias linhas (vai entre aspas). */
@Repository
public class CsvTemplateRepository extends CsvRepositorioBase<TemplateMensagem> implements TemplateRepository {

    public static final String CABECALHO = "id;titulo;texto;dataCriacao;dataAtualizacao;gestorId";

    public CsvTemplateRepository(@Value("${comunicazap.dados.pasta:dados}") String pasta) {
        super(Path.of(pasta).resolve("templates.csv"), CABECALHO);
    }

    @Override
    protected TemplateMensagem deLinha(String[] c) {
        return new TemplateMensagem(inteiro(c, 0), campo(c, 1), campo(c, 2), dataHora(c, 3), dataHora(c, 4), inteiro(c, 5));
    }

    @Override
    protected String[] paraLinha(TemplateMensagem x) {
        return new String[]{txt(x.getId()), x.getTitulo(), x.getTexto(), txt(x.getDataCriacao()),
                txt(x.getDataAtualizacao()), txt(x.getGestorId())};
    }

    @Override
    protected int idDe(TemplateMensagem x) { return x.getId(); }

    @Override
    protected void atribuirId(TemplateMensagem x, int id) { x.definirId(id); }
}
