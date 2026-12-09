package br.infnet.comunicazap.repository;

import br.infnet.comunicazap.model.Segmentacao;

import java.util.Optional;

/** Contrato de acesso aos dados; a implementação fica em CsvSegmentacaoRepository. */
public interface SegmentacaoRepository extends Repositorio<Segmentacao> {

    Optional<Segmentacao> findByCampanhaId(int campanhaId);
}
