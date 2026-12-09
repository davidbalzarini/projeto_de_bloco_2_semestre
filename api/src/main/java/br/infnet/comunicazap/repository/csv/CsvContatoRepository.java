package br.infnet.comunicazap.repository.csv;

import br.infnet.comunicazap.model.Contato;
import br.infnet.comunicazap.repository.ContatoRepository;
import br.infnet.comunicazap.util.Telefones;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static br.infnet.comunicazap.repository.csv.CsvArquivo.*;

/** contatos.csv — categoriaIds separados por "|" (MR03). */
@Repository
public class CsvContatoRepository extends CsvRepositorioBase<Contato> implements ContatoRepository {

    public static final String CABECALHO = "id;nomeCompleto;telefone;regiao;categoriaIds;dataCadastro;ativo;"
            + "optOut;dataOptOut;whatsappId;cadastradoPorId;importacaoId";

    public CsvContatoRepository(@Value("${comunicazap.dados.pasta:dados}") String pasta) {
        super(Path.of(pasta).resolve("contatos.csv"), CABECALHO);
    }

    /** Busca considerando números com e sem o nono dígito. */
    @Override
    public Optional<Contato> findByTelefone(String telefone) {
        String chave = Telefones.chaveComparacao(telefone);
        return findAll().stream().filter(c -> Telefones.chaveComparacao(c.getTelefone()).equals(chave)).findFirst();
    }

    @Override
    public Optional<Contato> findByWhatsappId(String whatsappId) {
        if (whatsappId == null) return Optional.empty();
        return findAll().stream().filter(c -> whatsappId.equals(c.getWhatsappId())).findFirst();
    }

    @Override
    public List<Contato> buscar(String termo) {
        if (termo == null || termo.isBlank()) return findAll();
        String t = termo.trim().toLowerCase();
        String digitos = t.replaceAll("\\D", "");
        return findAll().stream()
                .filter(c -> c.getNomeCompleto().toLowerCase().contains(t)
                        || (!digitos.isEmpty() && c.getTelefone().contains(digitos)))
                .toList();
    }

    @Override
    protected Contato deLinha(String[] c) {
        return new Contato(inteiro(c, 0), campo(c, 1), campo(c, 2), campo(c, 3), listaInteiros(c, 4),
                dataHora(c, 5), booleano(c, 6), booleano(c, 7), dataHora(c, 8),
                campo(c, 9).isBlank() ? null : campo(c, 9), inteiro(c, 10), inteiroOuNulo(c, 11));
    }

    @Override
    protected String[] paraLinha(Contato x) {
        return new String[]{txt(x.getId()), x.getNomeCompleto(), x.getTelefone(), x.getRegiao(),
                juntar(x.getCategoriaIds(), "|"), txt(x.getDataCadastro()), txt(x.isAtivo()), txt(x.isOptOut()),
                txt(x.getDataOptOut()), txt(x.getWhatsappId()), txt(x.getCadastradoPorId()), txt(x.getImportacaoId())};
    }

    @Override
    protected int idDe(Contato x) { return x.getId(); }

    @Override
    protected void atribuirId(Contato x, int id) { x.definirId(id); }
}
