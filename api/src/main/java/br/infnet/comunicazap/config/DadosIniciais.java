package br.infnet.comunicazap.config;

import br.infnet.comunicazap.mensageria.ServicoMensageria;
import br.infnet.comunicazap.model.CategoriaInteresse;
import br.infnet.comunicazap.model.Gestor;
import br.infnet.comunicazap.model.Operador;
import br.infnet.comunicazap.model.TemplateMensagem;
import br.infnet.comunicazap.repository.CategoriaRepository;
import br.infnet.comunicazap.repository.TemplateRepository;
import br.infnet.comunicazap.repository.UsuarioRepository;
import br.infnet.comunicazap.util.Senhas;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;

/** Roda uma vez quando o servidor sobe: na primeira execução cria gestor, operador, categorias e um template. */
@Component
public class DadosIniciais implements CommandLineRunner {

    private final UsuarioRepository usuarios;
    private final CategoriaRepository categorias;
    private final TemplateRepository templates;
    private final ServicoMensageria mensageria;
    private final Clock relogio;
    private final String porta;

    public DadosIniciais(UsuarioRepository usuarios, CategoriaRepository categorias, TemplateRepository templates,
                         ServicoMensageria mensageria, Clock relogio, @Value("${server.port:8095}") String porta) {
        this.usuarios = usuarios;
        this.categorias = categorias;
        this.templates = templates;
        this.mensageria = mensageria;
        this.relogio = relogio;
        this.porta = porta;
    }

    @Override
    public void run(String... args) {
        LocalDateTime agora = LocalDateTime.now(relogio);
        if (usuarios.findAll().isEmpty()) {
            Gestor g = (Gestor) usuarios.save(new Gestor(0, "Gestor Padrão", "admin", Senhas.gerarHash("admin123"),
                    true, 0, null, agora));
            usuarios.save(new Operador(0, "Operador Padrão", "operador", Senhas.gerarHash("operador123"),
                    true, 0, null, agora, g.getId()));
            System.out.println("Usuários iniciais criados: admin/admin123 (gestor) e operador/operador123 (operador).");
        }
        if (categorias.findAll().isEmpty()) {
            categorias.save(new CategoriaInteresse(0, "Promoções", "Ofertas e descontos"));
            categorias.save(new CategoriaInteresse(0, "Lançamentos", "Novos produtos"));
            categorias.save(new CategoriaInteresse(0, "Pós-venda", "Acompanhamento após a compra"));
        }
        if (templates.findAll().isEmpty()) {
            int gestorId = usuarios.findAll().stream().filter(u -> u instanceof Gestor).findFirst()
                    .map(u -> u.getId()).orElse(1);
            templates.save(new TemplateMensagem(0, "Promoção da semana",
                    "Olá, {primeiro_nome}! Esta semana temos ofertas especiais para você. "
                            + "Responda esta mensagem para saber mais.\n\nPara não receber mais mensagens, responda SAIR.",
                    agora, agora, gestorId));
        }
        System.out.println("==============================================");
        System.out.println(" Comunica Zap - API REST em http://localhost:" + porta + "/api");
        System.out.println(" Mensageria: " + mensageria.nome() + " | WhatsApp: " + mensageria.statusConexao());
        System.out.println("==============================================");
    }
}
