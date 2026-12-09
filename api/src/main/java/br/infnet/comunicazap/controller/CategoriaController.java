package br.infnet.comunicazap.controller;

import br.infnet.comunicazap.controller.dto.CategoriaRequest;
import br.infnet.comunicazap.model.CategoriaInteresse;
import br.infnet.comunicazap.service.AutenticacaoService;
import br.infnet.comunicazap.service.CategoriaService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Categorias de interesse (RF01, UC13). */
@RestController
@RequestMapping("/api/categorias")
public class CategoriaController {

    private final CategoriaService categorias;
    private final AutenticacaoService autenticacao;

    public CategoriaController(CategoriaService categorias, AutenticacaoService autenticacao) {
        this.categorias = categorias;
        this.autenticacao = autenticacao;
    }

    @GetMapping
    public List<CategoriaInteresse> listar(@RequestHeader(value = "Authorization", required = false) String auth) {
        autenticacao.exigirUsuario(auth);
        return categorias.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoriaInteresse criar(@RequestHeader(value = "Authorization", required = false) String auth,
                                    @RequestBody CategoriaRequest req) {
        autenticacao.exigirGestor(auth);
        return categorias.criar(req.nome(), req.descricao());
    }
}
