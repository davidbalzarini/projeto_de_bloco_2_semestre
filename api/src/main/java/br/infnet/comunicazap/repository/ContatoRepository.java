package br.infnet.comunicazap.repository;

import br.infnet.comunicazap.model.Contato;

import java.util.List;
import java.util.Optional;

/** Contrato de acesso aos dados; a implementação fica em CsvContatoRepository. */
public interface ContatoRepository extends Repositorio<Contato> {

    /** Busca considerando números com e sem o nono dígito. */
    Optional<Contato> findByTelefone(String telefone);

    Optional<Contato> findByWhatsappId(String whatsappId);

    List<Contato> buscar(String termo);
}
