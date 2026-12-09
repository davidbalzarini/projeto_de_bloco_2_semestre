package br.infnet.comunicazap.controller;

import br.infnet.comunicazap.controller.dto.SegmentacaoRequest;
import br.infnet.comunicazap.controller.dto.SegmentacaoResponse;
import br.infnet.comunicazap.service.AutenticacaoService;
import br.infnet.comunicazap.service.SegmentacaoService;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** UC13 · Segmentar Lista de Contatos (prévia antes de agendar a campanha). */
@RestController
@RequestMapping("/api/segmentacoes")
public class SegmentacaoController {

    private final SegmentacaoService segmentacao;
    private final AutenticacaoService autenticacao;

    public SegmentacaoController(SegmentacaoService segmentacao, AutenticacaoService autenticacao) {
        this.segmentacao = segmentacao;
        this.autenticacao = autenticacao;
    }

    @PostMapping("/previa")
    public SegmentacaoResponse previa(@RequestHeader(value = "Authorization", required = false) String auth,
                                      @RequestBody SegmentacaoRequest req) {
        autenticacao.exigirOperador(auth);
        SegmentacaoService.Resultado r = segmentacao.segmentar(req.categoriaId(), req.regiao());
        return new SegmentacaoResponse(r.segmentacao().getTotalContatos(), r.contatos());
    }
}
