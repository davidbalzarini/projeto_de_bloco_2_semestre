package br.infnet.comunicazap.cli;

import br.infnet.comunicazap.cli.controller.CampanhaCliController;
import br.infnet.comunicazap.cli.controller.ContatoCliController;
import br.infnet.comunicazap.cli.controller.EquipeCliController;
import br.infnet.comunicazap.cli.controller.MenuController;
import br.infnet.comunicazap.cli.controller.RelatorioCliController;
import br.infnet.comunicazap.cli.controller.TemplateCliController;
import br.infnet.comunicazap.cli.controller.WhatsAppCliController;
import br.infnet.comunicazap.cli.http.ApiClient;
import br.infnet.comunicazap.cli.view.Console;

/** Interface de linha de comando: monta a view, o cliente HTTP e os controllers, e abre o menu. */
public class CliApp {

    public static void main(String[] args) {
        System.setOut(new java.io.PrintStream(new java.io.FileOutputStream(java.io.FileDescriptor.out), true,
                java.nio.charset.StandardCharsets.UTF_8));
        String url = args.length > 0 ? args[0] : System.getenv().getOrDefault("COMUNICAZAP_API", "http://localhost:8095");
        Console tela = new Console();
        ApiClient api = new ApiClient(url);
        new MenuController(api, tela,
                new ContatoCliController(api, tela),
                new TemplateCliController(api, tela),
                new CampanhaCliController(api, tela),
                new RelatorioCliController(api, tela),
                new EquipeCliController(api, tela),
                new WhatsAppCliController(api, tela)).run();
    }
}
