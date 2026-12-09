package br.infnet.comunicazap.repository;

import br.infnet.comunicazap.model.Envio;

import java.util.List;
import java.util.Optional;

/** Contrato de acesso aos dados; a implementação fica em CsvEnvioRepository. */
public interface EnvioRepository extends Repositorio<Envio> {

    List<Envio> findByCampanhaId(int campanhaId);

    List<Envio> findByContatoId(int contatoId);

    /** Casa o id recebido no callback com o id devolvido no envio (pela chave da mensagem). */
    Optional<Envio> findByIdExterno(String idExterno);
}
