package br.infnet.comunicazap.controller;

import br.infnet.comunicazap.controller.dto.RelatorioRequest;
import br.infnet.comunicazap.model.RelatorioEngajamento;
import br.infnet.comunicazap.service.AutenticacaoService;
import br.infnet.comunicazap.service.RelatorioService;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** UC07 · Gerar Relatório de Engajamento. */
@RestController
@RequestMapping("/api/relatorios")
public class RelatorioController {

    private final RelatorioService relatorios;
    private final AutenticacaoService autenticacao;

    public RelatorioController(RelatorioService relatorios, AutenticacaoService autenticacao) {
        this.relatorios = relatorios;
        this.autenticacao = autenticacao;
    }

    @GetMapping
    public List<RelatorioEngajamento> listar(@RequestHeader(value = "Authorization", required = false) String auth) {
        autenticacao.exigirGestor(auth);
        return relatorios.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RelatorioEngajamento gerar(@RequestHeader(value = "Authorization", required = false) String auth,
                                      @RequestBody RelatorioRequest req) {
        if (req.inicio() == null || req.fim() == null)
            throw new IllegalArgumentException("Informe inicio e fim no formato AAAA-MM-DD");
        return relatorios.gerar(autenticacao.exigirGestor(auth), req.inicio(), req.fim());
    }

    @GetMapping("/{id}/exportacao")
    public ResponseEntity<String> exportar(@RequestHeader(value = "Authorization", required = false) String auth,
                                           @PathVariable int id,
                                           @RequestParam(defaultValue = "csv") String formato) {
        autenticacao.exigirGestor(auth);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8))
                .body(relatorios.exportar(id, formato));
    }
}
