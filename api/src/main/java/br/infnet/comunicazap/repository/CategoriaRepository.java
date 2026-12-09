package br.infnet.comunicazap.repository;

import br.infnet.comunicazap.model.CategoriaInteresse;

import java.util.Optional;

/** Contrato de acesso aos dados; a implementação fica em CsvCategoriaRepository. */
public interface CategoriaRepository extends Repositorio<CategoriaInteresse> {

    Optional<CategoriaInteresse> findByNome(String nome);
}
