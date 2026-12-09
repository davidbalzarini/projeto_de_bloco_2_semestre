# Comunica Zap (Spring Boot)

Disparo de campanhas pelo WhatsApp com agendamento, segmentação de contatos, acompanhamento de entrega/leitura e descadastro (SAIR).
Projeto de Bloco · Engenharia de Software · INFNET · David Balzarini Pereira.

- **api/** — back-end em **Spring Boot 3** (Java 17): API REST, persistência em **CSV**, Agendador (`@Scheduled`) e integração com o WhatsApp via [WAHA](https://waha.devlike.pro).
- **cli/** — interface de linha de comando em Java que consome a API REST (HttpClient + Jackson).

## Como rodar (Windows)

Pré-requisitos: Java 17+, Maven (ou IntelliJ) e Docker Desktop.

1. `docker compose up -d` — sobe o WAHA (painel: http://localhost:3000/dashboard, admin/admin).
2. `compilar.bat` — `mvn package` (compila os dois módulos e roda os testes).
3. `iniciar-servidor.bat` — sobe a API em http://localhost:8095/api.
4. `iniciar-cli.bat` — abre o terminal.

| Usuário  | Senha        | Perfil   |
|----------|--------------|----------|
| admin    | admin123     | Gestor   |
| operador | operador123  | Operador |

Primeiro uso: entre como **admin** → `6 - WhatsApp da empresa` → `1 - Conectar` e leia o QR code no celular (*Aparelhos conectados*).
Depois, como **operador**, cadastre/importe contatos (`exemplos/contatos_exemplo.csv`) e crie uma campanha com horário `+1`.

No IntelliJ: abra a pasta como projeto Maven e rode `ComunicaZapApplication` (módulo api) e `CliApp` (módulo cli). Rode a partir desta pasta, para o `application.properties` daqui ser lido.

Sem celular: em `application.properties`, troque `comunicazap.mensageria=waha` por `simulado`.

## Estrutura (módulo api)

```
br.infnet.comunicazap
├── ComunicaZapApplication   @SpringBootApplication + @EnableScheduling
├── config/                  ConfiguracaoApp (@Bean: relógio e mensageria), DadosIniciais (primeira execução)
├── controller/              @RestController por grupo de casos de uso, WebhookController, TratadorDeErros
│   └── dto/                 records de requisição e resposta
├── service/                 @Service com as regras dos casos de uso + Agendador (@Scheduled)
├── model/                   entidades (+ enums, exception)
├── repository/              interfaces (contratos)
│   └── csv/                 @Repository: CsvRepositorioBase<T> e os 10 Csv*Repository
├── mensageria/              ServicoMensageria, WahaServicoMensageria, ServicoMensageriaSimulado
└── util/                    Telefones, Senhas
```

## Testes

**Roteiro automático (todos os casos de uso, com o WhatsApp real):** com o WAHA e o servidor rodando, dê dois cliques em `testar-tudo.bat`. Ele usa a API REST para passar pelos UC01 a UC15 (caminho feliz e fluxos alternativos), envia mensagens para o número configurado no topo de `testes/roteiro-de-testes.ps1` e mostra OK/FALHOU em cada verificação. Na parte do descadastro, responda SAIR no celular (se não responder em 90 s, o roteiro simula o webhook).

**Testes JUnit:**
`mvn test` roda testes de unidade das regras (Campanha, Envio, Contato) e um teste de integração que sobe a aplicação com `MockMvc`.
