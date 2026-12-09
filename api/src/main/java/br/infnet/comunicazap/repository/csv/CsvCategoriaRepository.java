package br.infnet.comunicazap.repository.csv;

import br.infnet.comunicazap.model.CategoriaInteresse;
import br.infnet.comunicazap.repository.CategoriaRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.nio.file.Path;
import java.util.Optional;

import static br.infnet.comunicazap.repository.csv.CsvArquivo.*;

/** categorias.csv */
@Repository
public class CsvCategoriaRepository extends CsvRepositorioBase<CategoriaInteresse> implements CategoriaRepository {

    public static final String CABECALHO = "id;nome;descricao";

    public CsvCategoriaRepository(@Value("${comunicazap.dados.pasta:dados}") String pasta) {
        super(Path.of(pasta).resolve("categorias.csv"), CABECALHO);
    }

    @Override
    public Optional<CategoriaInteresse> findByNome(String nome) {
        return findAll().stream().filter(c -> c.getNome().equalsIgnoreCase(nome.trim())).findFirst();
    }

    @Override
    protected CategoriaInteresse deLinha(String[] c) {
        return new CategoriaInteresse(inteiro(c, 0), campo(c, 1), campo(c, 2));
    }

    @Override
    protected String[] paraLinha(CategoriaInteresse x) {
        return new String[]{txt(x.getId()), x.getNome(), x.getDescricao()};
    }

    @Override
    protected int idDe(CategoriaInteresse x) { return x.getId(); }

    @Override
    protected void atribuirId(CategoriaInteresse x, int id) { x.definirId(id); }
}
