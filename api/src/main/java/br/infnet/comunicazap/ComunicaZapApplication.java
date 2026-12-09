package br.infnet.comunicazap;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Back-end do Comunica Zap. O Spring Boot sobe o servidor web (Tomcat), cria os objetos anotados
 * (@RestController, @Service, @Repository, @Component) e injeta as dependências pelos construtores.
 * @EnableScheduling liga o Agendador (@Scheduled).
 */
@SpringBootApplication
@EnableScheduling
public class ComunicaZapApplication {

    public static void main(String[] args) {
        SpringApplication.run(ComunicaZapApplication.class, args);
    }
}
