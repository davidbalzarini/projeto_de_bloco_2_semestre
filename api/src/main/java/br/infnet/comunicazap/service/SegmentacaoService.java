package br.infnet.comunicazap.service;

import br.infnet.comunicazap.model.Contato;
import br.infnet.comunicazap.model.Segmentacao;
import br.infnet.comunicazap.repository.ContatoRepository;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/** UC13 · Segmentar Lista de Contatos (incluído pelo UC03). */
@Service
public class SegmentacaoService {

    private final ContatoRepository contatos;
    private final CategoriaService categorias;
    private final Clock relogio;

    public SegmentacaoService(ContatoRepository contatos, CategoriaService categorias, Clock relogio) {
        this.contatos = contatos;
        this.categorias = categorias;
        this.relogio = relogio;
    }

    /** Aplica os critérios e devolve a segmentação com os contatos (FA1: nenhum contato -> exceção). */
    public Resultado segmentar(Integer categoriaId, String regiao) {
        if (categoriaId != null) categorias.validarExistem(List.of(categoriaId));
        Segmentacao s = Segmentacao.comCriterios(categoriaId, regiao);
        List<Contato> selecionados = s.aplicar(contatos.findAll(), LocalDateTime.now(relogio));
        return new Resultado(s, selecionados);
    }

    public record Resultado(Segmentacao segmentacao, List<Contato> contatos) {
    }
}
