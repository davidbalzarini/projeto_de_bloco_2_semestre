package br.infnet.comunicazap.repository.csv;

import br.infnet.comunicazap.model.Gestor;
import br.infnet.comunicazap.model.Operador;
import br.infnet.comunicazap.model.Usuario;
import br.infnet.comunicazap.model.enums.PerfilUsuario;
import br.infnet.comunicazap.repository.UsuarioRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static br.infnet.comunicazap.repository.csv.CsvArquivo.*;

/** usuarios.csv — Gestor e Operador no mesmo arquivo, diferenciados pela coluna perfil. */
@Repository
public class CsvUsuarioRepository extends CsvRepositorioBase<Usuario> implements UsuarioRepository {

    public static final String CABECALHO =
            "id;perfil;nome;login;senhaHash;ativo;tentativasFalhas;bloqueadoAte;dataCriacao;gestorId";

    public CsvUsuarioRepository(@Value("${comunicazap.dados.pasta:dados}") String pasta) {
        super(Path.of(pasta).resolve("usuarios.csv"), CABECALHO);
    }

    @Override
    public Optional<Usuario> findByLogin(String login) {
        String l = login == null ? "" : login.trim().toLowerCase();
        return findAll().stream().filter(u -> u.getLogin().equals(l)).findFirst();
    }

    @Override
    public List<Operador> findOperadoresDoGestor(int gestorId) {
        return findAll().stream()
                .filter(u -> u instanceof Operador o && o.getGestorId() == gestorId)
                .map(u -> (Operador) u)
                .toList();
    }

    @Override
    protected Usuario deLinha(String[] c) {
        PerfilUsuario perfil = PerfilUsuario.valueOf(campo(c, 1));
        if (perfil == PerfilUsuario.GESTOR) {
            return new Gestor(inteiro(c, 0), campo(c, 2), campo(c, 3), campo(c, 4), booleano(c, 5),
                    inteiro(c, 6), dataHora(c, 7), dataHora(c, 8));
        }
        return new Operador(inteiro(c, 0), campo(c, 2), campo(c, 3), campo(c, 4), booleano(c, 5),
                inteiro(c, 6), dataHora(c, 7), dataHora(c, 8), inteiro(c, 9));
    }

    @Override
    protected String[] paraLinha(Usuario u) {
        String gestorId = u instanceof Operador o ? String.valueOf(o.getGestorId()) : "";
        return new String[]{txt(u.getId()), u.getPerfil().name(), u.getNome(), u.getLogin(), u.getSenhaHash(),
                txt(u.isAtivo()), txt(u.getTentativasFalhas()), txt(u.getBloqueadoAte()), txt(u.getDataCriacao()), gestorId};
    }

    @Override
    protected int idDe(Usuario u) { return u.getId(); }

    @Override
    protected void atribuirId(Usuario u, int id) { u.definirId(id); }
}
