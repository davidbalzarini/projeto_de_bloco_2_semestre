package br.infnet.comunicazap.controller;

import br.infnet.comunicazap.controller.dto.OperadorRequest;
import br.infnet.comunicazap.model.Operador;
import br.infnet.comunicazap.service.AutenticacaoService;
import br.infnet.comunicazap.service.EquipeService;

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

/** UC12 · Gerenciar Equipe de Atendimento. */
@RestController
@RequestMapping("/api/operadores")
public class EquipeController {

    private final EquipeService equipe;
    private final AutenticacaoService autenticacao;

    public EquipeController(EquipeService equipe, AutenticacaoService autenticacao) {
        this.equipe = equipe;
        this.autenticacao = autenticacao;
    }

    @GetMapping
    public List<Operador> listar(@RequestHeader(value = "Authorization", required = false) String auth) {
        return equipe.listarOperadores(autenticacao.exigirGestor(auth));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Operador cadastrar(@RequestHeader(value = "Authorization", required = false) String auth,
                              @RequestBody OperadorRequest req) {
        return equipe.cadastrarOperador(autenticacao.exigirGestor(auth), req.nome(), req.login(), req.senha());
    }

    @PutMapping("/{id}")
    public Operador editar(@RequestHeader(value = "Authorization", required = false) String auth,
                           @PathVariable int id, @RequestBody OperadorRequest req) {
        return equipe.editarOperador(autenticacao.exigirGestor(auth), id, req.nome(), req.senha(), req.ativo());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@RequestHeader(value = "Authorization", required = false) String auth,
                                        @PathVariable int id) {
        equipe.removerOperador(autenticacao.exigirGestor(auth), id);
        return ResponseEntity.noContent().build();
    }
}
