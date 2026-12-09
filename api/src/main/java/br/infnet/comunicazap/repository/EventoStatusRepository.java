package br.infnet.comunicazap.repository;

import br.infnet.comunicazap.model.EventoStatus;

import java.util.List;

/** Contrato de acesso aos dados; a implementação fica em CsvEventoStatusRepository. */
public interface EventoStatusRepository extends Repositorio<EventoStatus> {

    List<EventoStatus> findByEnvioId(int envioId);
}
