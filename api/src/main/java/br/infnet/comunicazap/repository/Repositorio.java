package br.infnet.comunicazap.repository;

import java.util.List;
import java.util.Optional;

/**
 * Contrato genérico de acesso a dados. O Service depende desta interface, não do CSV,
 * para que a fonte de dados possa ser trocada mexendo só nesta camada.
 */
public interface Repositorio<T> {

    List<T> findAll();

    Optional<T> findById(int id);

    /** Insere (id 0 recebe um novo id) ou atualiza, gravando no arquivo. */
    T save(T entidade);

    void saveAll(List<T> entidades);

    void delete(int id);
}
