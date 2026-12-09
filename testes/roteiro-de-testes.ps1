# ======================================================================================
#  Comunica Zap - roteiro automático de testes (todos os casos de uso, pela API REST)
#  Usa o WhatsApp de verdade: as mensagens vão para o número abaixo.
#  Pré-requisitos: WAHA rodando (docker) e servidor iniciado (iniciar-servidor.bat).
# ======================================================================================
param(
    [string]$Api = "http://localhost:8095",
    [string]$Telefone = "21 995599218",
    [string]$Nome = "David Balzarini"
)

$ErrorActionPreference = "Stop"
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$script:ok = 0
$script:falhas = 0

# ------------------------------------------------------------------ utilitários

function Titulo([string]$texto) {
    Write-Host ""
    Write-Host ("=== " + $texto + " " + ("=" * [Math]::Max(3, 70 - $texto.Length))) -ForegroundColor Cyan
}

function Passou([string]$texto) {
    $script:ok++
    Write-Host "  [OK] $texto" -ForegroundColor Green
}

function Falhou([string]$texto) {
    $script:falhas++
    Write-Host "  [FALHOU] $texto" -ForegroundColor Red
}

function Info([string]$texto) {
    Write-Host "       $texto" -ForegroundColor Gray
}

# Chama a API e devolve o JSON já convertido em objeto. Em erro HTTP, lança exceção com o status e a mensagem.
function Api([string]$Metodo, [string]$Rota, $Corpo = $null, [string]$Token = "") {
    $headers = @{}
    if ($Token) { $headers["Authorization"] = "Bearer $Token" }
    $params = @{ Uri = "$Api$Rota"; Method = $Metodo; Headers = $headers; UseBasicParsing = $true }
    if ($null -ne $Corpo -and "$Corpo" -ne "") {
        $json = $Corpo | ConvertTo-Json -Depth 6
        $params["Body"] = [System.Text.Encoding]::UTF8.GetBytes($json)
        $params["ContentType"] = "application/json; charset=utf-8"
    }
    try {
        $r = Invoke-WebRequest @params
        $texto = [System.Text.Encoding]::UTF8.GetString($r.RawContentStream.ToArray())
        if (-not $texto) { return $null }
        if ("$($r.Headers['Content-Type'])" -like "*json*") { return $texto | ConvertFrom-Json }
        return $texto
    } catch [System.Net.WebException] {
        $resp = $_.Exception.Response
        if ($null -eq $resp) { throw "Sem conexão com a API em $Api. O servidor está rodando?" }
        $status = [int]$resp.StatusCode
        $leitor = New-Object System.IO.StreamReader($resp.GetResponseStream(), [System.Text.Encoding]::UTF8)
        $corpoErro = $leitor.ReadToEnd()
        $mensagem = $corpoErro
        try { $mensagem = ($corpoErro | ConvertFrom-Json).erro } catch { }
        $ex = New-Object System.Exception("HTTP $status - $mensagem")
        $ex.Data["status"] = $status
        $ex.Data["corpo"] = $corpoErro
        throw $ex
    }
}

# Executa uma ação que DEVE ser recusada pela API (fluxo alternativo).
function DeveRecusar([string]$descricao, [int]$statusEsperado, [scriptblock]$acao) {
    try {
        & $acao | Out-Null
        Falhou "$descricao (era esperado HTTP $statusEsperado, mas a API aceitou)"
    } catch {
        $status = $_.Exception.Data["status"]
        if ($status -eq $statusEsperado) { Passou "$descricao -> $($_.Exception.Message)" }
        else { Falhou "$descricao -> $($_.Exception.Message)" }
    }
}

function Agora([int]$segundos) {
    return (Get-Date).AddSeconds($segundos).ToString("yyyy-MM-ddTHH:mm:ss")
}

# ------------------------------------------------------------------ início

Titulo "Comunica Zap - roteiro de testes"
Info "API: $Api | contato de teste: $Nome ($Telefone)"
try {
    $saude = Api GET "/api/saude"
    Passou "API no ar (hora do servidor: $($saude.horaServidor))"
} catch {
    Write-Host "  $($_.Exception.Message)" -ForegroundColor Red
    Write-Host "  Inicie o servidor (iniciar-servidor.bat) e rode este roteiro de novo." -ForegroundColor Yellow
    exit 1
}

# ------------------------------------------------------------------ UC08
Titulo "UC08 - Autenticar Usuário"
DeveRecusar "FA1: senha errada" 401 { Api POST "/api/auth/login" @{ login = "admin"; senha = "senha-errada" } }
$respGestor = Api POST "/api/auth/login" @{ login = "admin"; senha = "admin123" }
$TG = $respGestor.token
Passou "Gestor autenticado: $($respGestor.usuario.nome) ($($respGestor.usuario.perfil))"
$respOperador = Api POST "/api/auth/login" @{ login = "operador"; senha = "operador123" }
$TO = $respOperador.token
Passou "Operador autenticado: $($respOperador.usuario.nome) ($($respOperador.usuario.perfil))"
DeveRecusar "Rota protegida sem token" 401 { Api GET "/api/contatos" }
DeveRecusar "Operador tentando função de Gestor (criar template)" 403 { Api POST "/api/templates" @{ titulo = "x"; texto = "y" } $TO }

# ------------------------------------------------------------------ UC12
Titulo "UC12 - Gerenciar Equipe de Atendimento"
$loginTeste = "operador.teste"
$opTeste = $null
try {
    $opTeste = Api POST "/api/operadores" @{ nome = "Operador de Teste"; login = $loginTeste; senha = "teste123" } $TG
    Passou "Operador cadastrado: #$($opTeste.id) $($opTeste.login)"
} catch {
    Info "Operador de teste já existia (rodada anterior): $($_.Exception.Message)"
    $opTeste = (Api GET "/api/operadores" $null $TG | Where-Object { $_.login -eq $loginTeste })
}
DeveRecusar "FA1: login duplicado" 422 { Api POST "/api/operadores" @{ nome = "Outro"; login = $loginTeste; senha = "teste123" } $TG }
DeveRecusar "FA2: senha curta" 422 { Api POST "/api/operadores" @{ nome = "Outro"; login = "outro.login"; senha = "123" } $TG }
Api DELETE "/api/operadores/$($opTeste.id)" $null $TG | Out-Null
Passou "Operador removido (conta desativada, histórico preservado)"
DeveRecusar "Login de conta desativada" 422 { Api POST "/api/auth/login" @{ login = $loginTeste; senha = "teste123" } }
Api PUT "/api/operadores/$($opTeste.id)" @{ ativo = $true } $TG | Out-Null
Passou "Operador reativado pelo Gestor"
$equipe = Api GET "/api/operadores" $null $TG
Info ("Equipe: " + (($equipe | ForEach-Object { "$($_.login) (" + $(if ($_.ativo) { "ativo" } else { "inativo" }) + ")" }) -join ", "))

# ------------------------------------------------------------------ UC14
Titulo "UC14 - Conectar WhatsApp da Empresa"
$st = Api GET "/api/whatsapp/status" $null $TG
Info "Status atual: $($st.status) | provedor: $($st.provedor)"
if ($st.status -eq "INDISPONIVEL") {
    Falhou "WAHA não está rodando. Rode: docker start comunicazap-waha"
    exit 1
}
if ($st.status -ne "CONECTADO") {
    Api POST "/api/whatsapp/conexao" @{} $TG | Out-Null
    Info "Sessão iniciada. Leia o QR code no celular (WhatsApp > Aparelhos conectados)."
    $limite = (Get-Date).AddMinutes(2)
    $ultimoQr = (Get-Date).AddMinutes(-1)
    while ((Get-Date) -lt $limite) {
        $st = Api GET "/api/whatsapp/status" $null $TG
        if ($st.status -eq "CONECTADO") { break }
        if ($st.status -eq "AGUARDANDO_QR" -and ((Get-Date) - $ultimoQr).TotalSeconds -gt 20) {
            $ultimoQr = Get-Date
            $arquivoQr = Join-Path (Get-Location) "qrcode-whatsapp.png"
            Invoke-WebRequest -Uri "$Api/api/whatsapp/qr.png" -Headers @{ Authorization = "Bearer $TG" } -OutFile $arquivoQr -UseBasicParsing
            Start-Process $arquivoQr
            Info "QR code aberto: $arquivoQr"
        }
        Start-Sleep -Seconds 3
    }
}
if ($st.status -eq "CONECTADO") { Passou "WhatsApp conectado: número $($st.numero)" }
else { Falhou "WhatsApp não conectou (status $($st.status))"; exit 1 }
$teste = Api POST "/api/whatsapp/teste" @{ telefone = $Telefone; texto = "Comunica Zap: mensagem de teste do roteiro automático (UC14)." } $TG
Passou "Mensagem de teste enviada para $Telefone (id $($teste.idExterno))"

# ------------------------------------------------------------------ UC02
Titulo "UC02 - Gerenciar Templates de Mensagens"
$tpl = Api POST "/api/templates" @{ titulo = "Roteiro de testes"; texto = "Oi, {primeiro_nome}! Este é um teste do Comunica Zap. Para não receber mais mensagens, responda SAIR." } $TG
Passou "Template criado: #$($tpl.id) $($tpl.titulo)"
$tpl = Api PUT "/api/templates/$($tpl.id)" @{ titulo = "Roteiro de testes (editado)"; texto = "" } $TG
Passou "Template editado: $($tpl.titulo)"
DeveRecusar "FA2: texto acima de 1024 caracteres" 422 { Api POST "/api/templates" @{ titulo = "Longo"; texto = ("a" * 1100) } $TG }

# ------------------------------------------------------------------ UC01
Titulo "UC01 - Cadastrar Contato"
DeveRecusar "FA1: campos obrigatórios ausentes" 422 { Api POST "/api/contatos" @{ nomeCompleto = ""; telefone = ""; categoriaIds = @() } $TO }
DeveRecusar "FA1: telefone inválido" 422 { Api POST "/api/contatos" @{ nomeCompleto = "Teste"; telefone = "123"; categoriaIds = @(1) } $TO }
$contatoId = $null
try {
    $c = Api POST "/api/contatos" @{ nomeCompleto = $Nome; telefone = $Telefone; categoriaIds = @(1, 2); regiao = "Rio de Janeiro" } $TO
    $contatoId = $c.id
    Passou "Contato cadastrado: #$contatoId $($c.nomeCompleto) $($c.telefoneFormatado)"
} catch {
    if ($_.Exception.Data["status"] -eq 409) {
        $contatoId = ($_.Exception.Data["corpo"] | ConvertFrom-Json).contatoExistenteId
        Passou "Contato já existia: usando o #$contatoId"
    } else { throw }
}
DeveRecusar "FA2: telefone duplicado (escrito de outro jeito)" 409 { Api POST "/api/contatos" @{ nomeCompleto = "Duplicado"; telefone = "(21) 99559-9218"; categoriaIds = @(1) } $TO }

# ------------------------------------------------------------------ UC05
Titulo "UC05 - Atualizar Dados Cadastrais"
$c = Api PUT "/api/contatos/$contatoId" @{ nomeCompleto = $Nome; categoriaIds = @(1, 2); regiao = "Rio de Janeiro - RJ"; optOut = $false; ativo = $true } $TO
Passou "Contato atualizado: região '$($c.regiao)', categorias $($c.categoriaIds -join ','), descadastrado: $($c.optOut)"
DeveRecusar "FA1: dados inválidos mantêm o cadastro" 422 { Api PUT "/api/contatos/$contatoId" @{ telefone = "999" } $TO }
DeveRecusar "Gestor não atualiza contato (UC05 é do Operador)" 403 { Api PUT "/api/contatos/$contatoId" @{ regiao = "x" } $TG }

# ------------------------------------------------------------------ UC09
Titulo "UC09 - Importar Contatos via Planilha"
$csv = "nome;telefone;categorias;regiao`nLinha com telefone ruim;123;Promoções;Centro`nCategoria inexistente;21 98888-1111;Inexistente;Tijuca`n$Nome;$Telefone;Promoções;Rio`n"
$previa = Api POST "/api/importacoes/previa" @{ nomeArquivo = "teste.csv"; conteudo = $csv } $TO
Passou "Prévia: $($previa.totalLinhas) linhas, $(@($previa.validos).Count) válidas, $(@($previa.rejeitadas).Count) rejeitadas"
foreach ($r in $previa.rejeitadas) { Info $r }
DeveRecusar "FA1: nenhuma linha válida para confirmar" 422 { Api POST "/api/importacoes" @{ nomeArquivo = "teste.csv"; conteudo = $csv } $TO }
DeveRecusar "FA2: arquivo que não é CSV" 422 { Api POST "/api/importacoes/previa" @{ nomeArquivo = "teste.xlsx"; conteudo = $csv } $TO }

# ------------------------------------------------------------------ UC13
Titulo "UC13 - Segmentar Lista de Contatos"
$seg = Api POST "/api/segmentacoes/previa" @{ categoriaId = 1; regiao = "Rio" } $TO
Passou "Segmentação (Promoções, região 'Rio'): $($seg.totalContatos) contato(s): $(($seg.contatos | ForEach-Object { $_.nomeCompleto }) -join ', ')"
DeveRecusar "FA1: nenhum contato atende aos critérios" 422 { Api POST "/api/segmentacoes/previa" @{ categoriaId = 3; regiao = "Barra" } $TO }

# ------------------------------------------------------------------ UC03
Titulo "UC03 - Agendar Disparo de Campanha"
DeveRecusar "FA1: data/horário no passado" 422 { Api POST "/api/campanhas" @{ nome = "Passado"; templateId = $tpl.id; categoriaId = 1; dataHoraAgendada = (Agora -60) } $TO }
DeveRecusar "FA3: intervalo fora da faixa" 422 { Api POST "/api/campanhas" @{ nome = "Intervalo"; templateId = $tpl.id; categoriaId = 1; dataHoraAgendada = (Agora 3600); intervaloSegundos = 1 } $TO }
DeveRecusar "Gestor não agenda (UC03 é do Operador)" 403 { Api POST "/api/campanhas" @{ nome = "Gestor"; templateId = $tpl.id; dataHoraAgendada = (Agora 3600) } $TG }
$camp = Api POST "/api/campanhas" @{ nome = "Roteiro de testes"; templateId = $tpl.id; categoriaId = 1; regiao = "Rio"; dataHoraAgendada = (Agora 40); intervaloSegundos = 5 } $TO
Passou "Campanha agendada: #$($camp.id) para $($camp.dataHoraAgendada) ($($camp.status))"
$campCancelar = Api POST "/api/campanhas" @{ nome = "Para cancelar"; templateId = $tpl.id; dataHoraAgendada = (Agora 172800) } $TO
Passou "Segunda campanha agendada para daqui a 2 dias: #$($campCancelar.id)"

# ------------------------------------------------------------------ UC02 FA1
Titulo "UC02 - FA1: excluir template em uso"
DeveRecusar "Template usado por campanha pendente não pode ser excluído" 422 { Api DELETE "/api/templates/$($tpl.id)" $null $TG }

# ------------------------------------------------------------------ UC06
Titulo "UC06 - Cancelar Envio Programado"
$cc = Api POST "/api/campanhas/$($campCancelar.id)/cancelar" @{} $TO
Passou "Campanha #$($cc.id) agora está $($cc.status)"
DeveRecusar "FA1: campanha já cancelada não pode ser cancelada de novo" 422 { Api POST "/api/campanhas/$($campCancelar.id)/cancelar" @{} $TG }

# ------------------------------------------------------------------ UC10 + UC11
Titulo "UC10 e UC11 - Disparo automático e status de entrega"
Info "A campanha #$($camp.id) dispara em ~40 s. ABRA A MENSAGEM no celular quando ela chegar (para virar LIDO)."
$limite = (Get-Date).AddMinutes(4)
$ultimo = ""
$detalhe = $null
$entregueDesde = $null
while ((Get-Date) -lt $limite) {
    $detalhe = Api GET "/api/campanhas/$($camp.id)" $null $TO
    $envios = Api GET "/api/campanhas/$($camp.id)/envios" $null $TO
    $statusEnvios = (@($envios) | ForEach-Object { $_.status }) -join ","
    $linha = "campanha $($detalhe.status) | envio(s): $statusEnvios"
    if ($linha -ne $ultimo) { Info ((Get-Date).ToString("HH:mm:ss") + "  " + $linha); $ultimo = $linha }
    if ($detalhe.status -eq "CONCLUIDA" -and ($statusEnvios -match "LIDO|FALHA")) { break }
    if ($statusEnvios -match "ENTREGUE") {
        if ($null -eq $entregueDesde) { $entregueDesde = Get-Date }
        elseif (((Get-Date) - $entregueDesde).TotalSeconds -gt 60) { break }
    }
    Start-Sleep -Seconds 5
}
if ($detalhe.status -eq "CONCLUIDA") { Passou "UC10: campanha disparada e concluída pelo Agendador" } else { Falhou "UC10: campanha ficou em $($detalhe.status)" }
if ($ultimo -match "LIDO") { Passou "UC11: status LIDO recebido do WhatsApp pelo webhook" }
elseif ($ultimo -match "ENTREGUE") { Passou "UC11: status ENTREGUE recebido pelo webhook (a mensagem não foi aberta a tempo)" }
else { Falhou "UC11: nenhum status de entrega chegou pelo webhook (confira o WHATSAPP_HOOK_URL do docker-compose)" }
DeveRecusar "UC06 FA1: campanha já disparada não pode ser cancelada" 422 { Api POST "/api/campanhas/$($camp.id)/cancelar" @{} $TO }

# ------------------------------------------------------------------ UC04
Titulo "UC04 - Consultar Histórico de Interações"
$hoje = (Get-Date).ToString("yyyy-MM-dd")
$hist = Api GET "/api/contatos/$contatoId/historico?inicio=$hoje&fim=$hoje" $null $TO
Passou "Histórico de hoje: $(@($hist).Count) mensagem(ns)"
foreach ($h in @($hist) | Select-Object -First 3) {
    Info ("campanha '" + $h.campanha + "' | " + $h.status + " | linha do tempo: " + ((@($h.eventos) | ForEach-Object { $_.status }) -join " > "))
}
$vazio = Api GET "/api/contatos/$contatoId/historico?inicio=2000-01-01&fim=2000-01-02" $null $TO
if (@($vazio).Count -eq 0) { Passou "FA1: filtro sem registros devolve lista vazia" } else { Falhou "FA1: esperava histórico vazio" }

# ------------------------------------------------------------------ UC15
Titulo "UC15 - Registrar Descadastro (opt-out)"
Write-Host "       >>> Responda SAIR no WhatsApp para a mensagem recebida e aguarde (até 90 s)..." -ForegroundColor Yellow
$limite = (Get-Date).AddSeconds(90)
$descadastrado = $false
while ((Get-Date) -lt $limite) {
    $c = Api GET "/api/contatos/$contatoId" $null $TO
    if ($c.optOut) { $descadastrado = $true; break }
    Start-Sleep -Seconds 3
}
if (-not $descadastrado) {
    Info "Não chegou o SAIR pelo celular. Simulando o webhook do WAHA com a mensagem 'SAIR'..."
    $numero = "55" + ($Telefone -replace "\D", "")
    $evento = @{ event = "message"; session = "default"; payload = @{ id = "false_teste"; from = "$numero@c.us"; fromMe = $false; body = "SAIR" } }
    Api POST "/api/webhooks/whatsapp" $evento | Out-Null
    Start-Sleep -Seconds 2
    $c = Api GET "/api/contatos/$contatoId" $null $TO
    $descadastrado = [bool]$c.optOut
}
if ($descadastrado) { Passou "Contato descadastrado em $($c.dataOptOut) (a confirmação foi enviada no WhatsApp)" } else { Falhou "Contato não foi descadastrado" }
DeveRecusar "Contato descadastrado fica fora da segmentação" 422 { Api POST "/api/segmentacoes/previa" @{ categoriaId = 1; regiao = "Rio" } $TO }
$c = Api PUT "/api/contatos/$contatoId" @{ optOut = $false } $TO
Passou "UC05: Operador reativou o recebimento (cliente autorizou de novo). Descadastrado: $($c.optOut)"

# ------------------------------------------------------------------ UC07
Titulo "UC07 - Gerar Relatório de Engajamento"
$rel = Api POST "/api/relatorios" @{ inicio = $hoje; fim = $hoje } $TG
Passou ("Hoje: {0} enviadas, {1} entregues, {2} lidas, {3} falhas (taxa de falha {4:P1})" -f $rel.totalEnviadas, $rel.totalEntregues, $rel.totalLidas, $rel.totalFalhas, [double]$rel.taxaFalha)
$exportado = Api GET "/api/relatorios/$($rel.id)/exportacao?formato=csv" $null $TG
$arquivoRel = Join-Path (Get-Location) "relatorio_roteiro_$hoje.csv"
[System.IO.File]::WriteAllText($arquivoRel, $exportado, (New-Object System.Text.UTF8Encoding($false)))
Passou "FA2: relatório exportado em $arquivoRel"
$relVazio = Api POST "/api/relatorios" @{ inicio = "2000-01-01"; fim = "2000-01-02" } $TG
if ($relVazio.totalEnviadas -eq 0) { Passou "FA1: período sem envios devolve totais zerados" } else { Falhou "FA1: esperava período vazio" }
DeveRecusar "Operador não gera relatório" 403 { Api POST "/api/relatorios" @{ inicio = $hoje; fim = $hoje } $TO }

# ------------------------------------------------------------------ UC02 (exclusão)
Titulo "UC02 - Excluir template sem uso"
Api DELETE "/api/templates/$($tpl.id)" $null $TG | Out-Null
Passou "Template #$($tpl.id) excluído (as campanhas que o usavam já terminaram)"

# ------------------------------------------------------------------ fim
Api POST "/api/auth/logout" @{} $TG | Out-Null
Api POST "/api/auth/logout" @{} $TO | Out-Null
Titulo "Resultado"
$cor = "Green"
if ($script:falhas -gt 0) { $cor = "Red" }
Write-Host "  $($script:ok) verificações OK, $($script:falhas) falha(s)" -ForegroundColor $cor
