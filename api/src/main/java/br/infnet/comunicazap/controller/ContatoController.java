package br.infnet.comunicazap.controller;

import br.infnet.comunicazap.controller.dto.ContatoRequest;
import br.infnet.comunicazap.model.Contato;
import br.infnet.comunicazap.model.enums.StatusEnvio;
import br.infnet.comunicazap.service.AutenticacaoService;
import br.infnet.comunicazap.service.ContatoService;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** UC01 Cadastrar Contato, UC05 Atualizar Dados Cadastrais e UC04 Consultar Histórico. */
@RestController
@RequestMapping("/api/contatos")
public class ContatoController {

    private final ContatoService contatos;
    private final AutenticacaoService autenticacao;

    public ContatoController(ContatoService contatos, AutenticacaoService autenticacao) {
        this.contatos = contatos;
        this.autenticacao = autenticacao;
    }

    @GetMapping
    public List<Contato> listar(@RequestHeader(value = "Authorization", required = false) String auth,
                                @RequestParam(required = false) String busca) {
        autenticacao.exigirUsuario(auth);
        return contatos.listar(busca);
    }

    @GetMapping("/{id}")
    public Contato buscar(@RequestHeader(value = "Authorization", required = false) String auth, @PathVariable int id) {
        autenticacao.exigirUsuario(auth);
        return contatos.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Contato cadastrar(@RequestHeader(value = "Authorization", required = false) String auth,
                             @RequestBody ContatoRequest req) {
        return contatos.cadastrar(autenticacao.exigirUsuario(auth), req.nomeCompleto(), req.telefone(),
                req.categoriaIds(), req.regiao());
    }

    @PutMapping("/{id}")
    public Contato atualizar(@RequestHeader(value = "Authorization", required = false) String auth,
                             @PathVariable int id, @RequestBody ContatoRequest req) {
        autenticacao.exigirOperador(auth);
        return contatos.atualizar(id, req.nomeCompleto(), req.telefone(), req.categoriaIds(), req.regiao(),
                req.ativo(), req.optOut());
    }

    @GetMapping("/{id}/historico")
    public List<Map<String, Object>> historico(@RequestHeader(value = "Authorization", required = false) String auth,
                                               @PathVariable int id,
                                               @RequestParam(required = false) StatusEnvio status,
                                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        autenticacao.exigirUsuario(auth);
        return contatos.historico(id, status, inicio, fim);
    }
}
