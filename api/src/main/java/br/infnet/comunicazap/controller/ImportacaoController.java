package br.infnet.comunicazap.controller;

import br.infnet.comunicazap.controller.dto.ImportacaoRequest;
import br.infnet.comunicazap.model.ImportacaoPlanilha;
import br.infnet.comunicazap.service.AutenticacaoService;
import br.infnet.comunicazap.service.ImportacaoService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** UC09 · Importar Contatos via Planilha (prévia e confirmação). */
@RestController
@RequestMapping("/api/importacoes")
public class ImportacaoController {

    private final ImportacaoService importacoes;
    private final AutenticacaoService autenticacao;

    public ImportacaoController(ImportacaoService importacoes, AutenticacaoService autenticacao) {
        this.importacoes = importacoes;
        this.autenticacao = autenticacao;
    }

    @PostMapping("/previa")
    public Map<String, Object> previa(@RequestHeader(value = "Authorization", required = false) String auth,
                                      @RequestBody ImportacaoRequest req) {
        return importacoes.previa(autenticacao.exigirOperador(auth), req.nomeArquivo(), req.conteudo());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ImportacaoPlanilha confirmar(@RequestHeader(value = "Authorization", required = false) String auth,
                                        @RequestBody ImportacaoRequest req) {
        return importacoes.confirmar(autenticacao.exigirOperador(auth), req.nomeArquivo(), req.conteudo());
    }

    @GetMapping
    public List<ImportacaoPlanilha> listar(@RequestHeader(value = "Authorization", required = false) String auth) {
        autenticacao.exigirUsuario(auth);
        return importacoes.listar();
    }
}
