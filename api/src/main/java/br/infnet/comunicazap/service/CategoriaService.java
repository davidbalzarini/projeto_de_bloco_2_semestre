package br.infnet.comunicazap.service;

import br.infnet.comunicazap.model.CategoriaInteresse;
import br.infnet.comunicazap.model.exception.RegraNegocioException;
import br.infnet.comunicazap.repository.CategoriaRepository;

import org.springframework.stereotype.Service;

import java.util.List;

/** Manutenção das categorias de interesse usadas no cadastro (RF01) e na segmentação (UC13). */
@Service
public class CategoriaService {

    private final CategoriaRepository categorias;

    public CategoriaService(CategoriaRepository categorias) {
        this.categorias = categorias;
    }

    public List<CategoriaInteresse> listar() {
        return categorias.findAll();
    }

    public CategoriaInteresse criar(String nome, String descricao) {
        if (nome != null && categorias.findByNome(nome).isPresent())
            throw new RegraNegocioException("Já existe a categoria '" + nome.trim() + "'");
        return categorias.save(new CategoriaInteresse(0, nome, descricao));
    }

    public void validarExistem(List<Integer> ids) {
        for (Integer id : ids) {
            if (categorias.findById(id).isEmpty())
                throw new RegraNegocioException("Categoria de interesse " + id + " não existe");
        }
    }
}
