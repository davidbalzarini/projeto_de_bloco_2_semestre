package br.infnet.comunicazap.controller;

import br.infnet.comunicazap.controller.dto.TemplateRequest;
import br.infnet.comunicazap.model.TemplateMensagem;
import br.infnet.comunicazap.service.AutenticacaoService;
import br.infnet.comunicazap.service.TemplateService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** UC02 · Gerenciar Templates de Mensagens. Leitura liberada aos operadores (usada no UC03). */
@RestController
@RequestMapping("/api/templates")
public class TemplateController {

    private final TemplateService templates;
    private final AutenticacaoService autenticacao;

    public TemplateController(TemplateService templates, AutenticacaoService autenticacao) {
        this.templates = templates;
        this.autenticacao = autenticacao;
    }

    @GetMapping
    public List<TemplateMensagem> listar(@RequestHeader(value = "Authorization", required = false) String auth) {
        autenticacao.exigirUsuario(auth);
        return templates.listar();
    }

    @GetMapping("/{id}")
    public TemplateMensagem buscar(@RequestHeader(value = "Authorization", required = false) String auth,
                                   @PathVariable int id) {
        autenticacao.exigirUsuario(auth);
        return templates.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TemplateMensagem criar(@RequestHeader(value = "Authorization", required = false) String auth,
                                  @RequestBody TemplateRequest req) {
        return templates.criar(autenticacao.exigirGestor(auth), req.titulo(), req.texto());
    }

    @PutMapping("/{id}")
    public TemplateMensagem editar(@RequestHeader(value = "Authorization", required = false) String auth,
                                   @PathVariable int id, @RequestBody TemplateRequest req) {
        autenticacao.exigirGestor(auth);
        return templates.editar(id, req.titulo(), req.texto());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@RequestHeader(value = "Authorization", required = false) String auth,
                                        @PathVariable int id) {
        autenticacao.exigirGestor(auth);
        templates.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
