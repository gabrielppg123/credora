param([string]$Api='http://localhost:8094',[string]$AdminPassword='',[string]$ConsultaPassword='')
$ErrorActionPreference='Stop'
# Credenciais explicitas prevalecem; depois ambiente e arquivo .env local.
function CredencialLocal([string]$chave, [string]$valor) {
    if ($valor) { return $valor }
    $valor = [Environment]::GetEnvironmentVariable($chave)
    if ($valor) { return $valor }
    $arquivo = Join-Path (Split-Path -Parent $PSScriptRoot) '.env'
    if (Test-Path -LiteralPath $arquivo) {
        $prefixo = $chave + '='
        $linhas = @(Get-Content -LiteralPath $arquivo | Where-Object { $_.StartsWith($prefixo) })
        if ($linhas.Count -eq 1) {
            $valor = $linhas[0].Substring($prefixo.Length)
            if ($valor) { return $valor }
        }
    }
    throw "Credencial local nao configurada: $chave"
}
$AdminPassword = CredencialLocal 'CREDORA_ADMIN_PASSWORD' $AdminPassword
$ConsultaPassword = CredencialLocal 'CREDORA_CONSULTA_PASSWORD' $ConsultaPassword
function Cabecalho($usuario,$senha) { @{Authorization='Basic '+[Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes("${usuario}:$senha"))} }
$h=Cabecalho 'admin' $AdminPassword
$consulta=Cabecalho 'consulta' $ConsultaPassword
function Get-Api($rota) { Invoke-RestMethod -Uri "$Api/api/$rota" -Headers $h }
function Post-Api($rota,$dados) { Invoke-RestMethod -Uri "$Api/api/$rota" -Headers $h -Method Post -ContentType 'application/json' -Body ($dados|ConvertTo-Json -Depth 8 -Compress) }
function Confere($ok,$msg) { if(-not $ok){throw "FALHOU: $msg"}; Write-Host "OK: $msg" -ForegroundColor Green }
$health=Invoke-RestMethod "$Api/actuator/health/readiness"
Confere ($health.status -eq 'UP') 'Readiness UP'
$antes=Get-Api 'resumo'
$nome='Cliente teste '+[Guid]::NewGuid().ToString().Substring(0,8)
$c=Post-Api 'clientes' @{nome=$nome;email='teste@example.test';telefone=''}
Confere ([bool]$c.id) 'Cliente criado'
$o=Post-Api 'operacoes' @{clienteId=$c.id;principal=1000;taxaTotal=10;quantidade=3;primeiroVencimento=(Get-Date).AddDays(2).ToString('yyyy-MM-dd')}
Confere ($o.parcelas.Count -eq 3 -and [decimal]$o.total -eq 1100 -and [decimal]$o.parcelas[2].valor -eq 366.68) 'Parcelamento e centavos'
$p=$o.parcelas[0]
$pag=Post-Api "parcelas/$($p.id)/pagamentos" @{valor=100;forma='PIX'}
$op=Get-Api "operacoes/$($o.id)"
Confere ([decimal]$op.parcelas[0].saldo -eq 266.66 -and [decimal]$op.saldo -eq 1000) 'Pagamento parcial e saldo'
$rejeitado=$false
try { Post-Api "parcelas/$($p.id)/pagamentos" @{valor=1000;forma='PIX'} | Out-Null } catch { if([int]$_.Exception.Response.StatusCode -eq 400){$rejeitado=$true}else{throw} }
Confere $rejeitado 'Pagamento superior ao saldo rejeitado'
$de=(Get-Date).ToString('yyyy-MM-dd');$ate=(Get-Date).AddDays(5).ToString('yyyy-MM-dd')
$recebiveis=@(Get-Api "recebiveis?clienteId=$($c.id)&de=$de&ate=$ate&abertas=true")
Confere ($recebiveis.Count -eq 1 -and $recebiveis[0].parcela.id -eq $p.id) 'Filtro Criteria por cliente e vencimento'
$depois=Get-Api 'resumo'
Confere (([decimal]$depois.recebido-[decimal]$antes.recebido) -eq 100 -and ([decimal]$depois.contratado-[decimal]$antes.contratado) -eq 1100) 'Resumo JPQL e atualização de cache'
$bloqueado=$false
try { Invoke-RestMethod -Uri "$Api/api/clientes" -Method Post -Headers $consulta -ContentType 'application/json' -Body '{"nome":"Sem permissao"}' | Out-Null } catch { if([int]$_.Exception.Response.StatusCode -eq 403){$bloqueado=$true}else{throw} }
Confere $bloqueado 'Spring Security: consulta nao pode gravar'
$encontrado=$false
for($i=0;$i -lt 30;$i++){
  $ev=Get-Api 'eventos'
  if(@($ev.consumidos | Where-Object {$_.agregadoId -eq $pag.id -and $_.tipo -eq 'PAGAMENTO_REGISTRADO'}).Count -gt 0){$encontrado=$true;break}
  Start-Sleep -Seconds 2
}
Confere $encontrado 'Evento Kafka publicado e consumido'
Write-Host 'Credora V1: smoke test concluido. Registros de teste permanecem na base.' -ForegroundColor Green
