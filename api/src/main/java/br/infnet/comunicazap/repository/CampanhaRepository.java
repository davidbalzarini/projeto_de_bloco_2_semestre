package br.infnet.comunicazap.repository;

import br.infnet.comunicazap.model.Campanha;
import br.infnet.comunicazap.model.enums.StatusCampanha;

import java.util.List;

/** Contrato de acesso aos dados; a implementação fica em CsvCampanhaRepository. */
public interface CampanhaRepository extends Repositorio<Campanha> {

    List<Campanha> findByStatus(StatusCampanha status);

    List<Campanha> findByTemplate(int templateId);
}
