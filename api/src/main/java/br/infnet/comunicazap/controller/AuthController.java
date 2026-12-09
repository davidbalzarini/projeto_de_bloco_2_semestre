package br.infnet.comunicazap.controller;

import br.infnet.comunicazap.controller.dto.LoginRequest;
import br.infnet.comunicazap.controller.dto.LoginResponse;
import br.infnet.comunicazap.model.Usuario;
import br.infnet.comunicazap.service.AutenticacaoService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

/** UC08 · Autenticar Usuário. */
@RestController
@RequestMapping("/api")
public class AuthController {

    private final AutenticacaoService autenticacao;

    public AuthController(AutenticacaoService autenticacao) {
        this.autenticacao = autenticacao;
    }

    @GetMapping("/saude")
    public Map<String, Object> saude() {
        return Map.of("status", "ok", "sistema", "Comunica Zap", "horaServidor", LocalDateTime.now().withNano(0));
    }

    @PostMapping("/auth/login")
    public LoginResponse login(@RequestBody LoginRequest req) {
        AutenticacaoService.SessaoAtiva s = autenticacao.login(req.login(), req.senha());
        return new LoginResponse(s.token(), s.expiraEm(), autenticacao.usuarioDoToken(s.token()));
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<Void> logout(@RequestHeader(value = "Authorization", required = false) String auth) {
        autenticacao.logout(AutenticacaoService.extrairToken(auth));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/auth/eu")
    public Usuario eu(@RequestHeader(value = "Authorization", required = false) String auth) {
        return autenticacao.exigirUsuario(auth);
    }
}
