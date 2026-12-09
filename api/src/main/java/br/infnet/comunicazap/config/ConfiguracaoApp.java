package br.infnet.comunicazap.config;

import br.infnet.comunicazap.mensageria.ServicoMensageria;
import br.infnet.comunicazap.mensageria.ServicoMensageriaSimulado;
import br.infnet.comunicazap.mensageria.WahaServicoMensageria;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Duration;

/**
 * Objetos que não são classes nossas anotadas e precisam ser criados "à mão" para o Spring injetar:
 * o relógio do sistema e a implementação da mensageria escolhida no application.properties.
 */
@Configuration
public class ConfiguracaoApp {

    /** Relógio com precisão de segundos: as datas gravadas no CSV ficam sem frações. */
    @Bean
    public Clock relogio() {
        return Clock.tick(Clock.systemDefaultZone(), Duration.ofSeconds(1));
    }

    /** mensageria=waha usa o WhatsApp real; mensageria=simulado serve para demonstração sem celular. */
    @Bean
    public ServicoMensageria servicoMensageria(@Value("${comunicazap.mensageria:waha}") String tipo,
                                               @Value("${comunicazap.waha.url:http://localhost:3000}") String url,
                                               @Value("${comunicazap.waha.api-key:}") String apiKey,
                                               @Value("${comunicazap.waha.sessao:default}") String sessao) {
        if ("simulado".equalsIgnoreCase(tipo)) return new ServicoMensageriaSimulado();
        return new WahaServicoMensageria(url, apiKey, sessao);
    }
}
