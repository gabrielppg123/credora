"""Migração local de configurações: não lê nem imprime valores de .env."""
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]


def substituir(texto, padrao, novo, nome):
    resultado, total = re.subn(padrao, lambda _: novo, texto, flags=re.MULTILINE)
    if total != 1:
        raise ValueError(f'Configuracao inesperada: {nome}.')
    return resultado


def preparar():
    if not (ROOT / '.env').is_file():
        raise ValueError('.env local ausente. Recupere as credenciais antes de continuar.')
    arquivos = {}
    def ler(nome):
        caminho = ROOT / nome
        dados = caminho.read_bytes()
        bom = dados.startswith(b'\xef\xbb\xbf')
        crlf = b'\r\n' in dados
        texto = dados.decode('utf-8-sig').replace('\r\n', '\n')
        arquivos[caminho] = [dados, texto, bom, crlf]
        return arquivos[caminho]

    item = ler('compose.yaml')
    for chave in ('POSTGRES_PASSWORD', 'DB_PASSWORD', 'CREDORA_ADMIN_PASSWORD', 'CREDORA_CONSULTA_PASSWORD'):
        item[1] = substituir(item[1], rf'^      {chave}: \$\{{{chave}(?::[^\n]*)?\}}[ \t]*$',
            f'      {chave}: ${{{chave}:?Configure {chave} no arquivo .env}}', f'compose.yaml/{chave}')
    item = ler('backend/src/main/resources/application.yml')
    for chave, variavel, espacos in [('password','DB_PASSWORD',4),('admin-password','CREDORA_ADMIN_PASSWORD',2),('consulta-password','CREDORA_CONSULTA_PASSWORD',2)]:
        prefixo = ' '*espacos + chave + ': '
        item[1] = substituir(item[1], rf'^{re.escape(prefixo)}\$\{{{variavel}(?::[^\n]*)?\}}[ \t]*$',
            prefixo + '${' + variavel + '}', f'application.yml/{chave}')
    item = ler('.env.example')
    for chave in ('POSTGRES_PASSWORD', 'DB_PASSWORD', 'CREDORA_ADMIN_PASSWORD', 'CREDORA_CONSULTA_PASSWORD'):
        item[1] = substituir(item[1], rf'^{chave}=.*$', chave+'=', f'.env.example/{chave}')
    if re.search(r'^CREDORA_DB2_PASSWORD=', item[1], re.M):
        item[1] = substituir(item[1], r'^CREDORA_DB2_PASSWORD=.*$', 'CREDORA_DB2_PASSWORD=', '.env.example/DB2')
    else:
        item[1] = item[1].rstrip('\n')+'\nCREDORA_DB2_PASSWORD=\n'
    item[1] = re.sub(r'^# Defaults[^\n]*', '# Configuracao de exemplo. Preencha via automacao local; nao versione o .env.', item[1], flags=re.M)
    item = ler('scripts/testar-v1.ps1')
    for chave in ('AdminPassword','ConsultaPassword'):
        item[1] = substituir(item[1], rf"\[string\]\${chave}='[^'\n]*'", f"[string]${chave}=''", f'testar-v1.ps1/{chave}')
    bloco = '''$ErrorActionPreference='Stop'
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
$ConsultaPassword = CredencialLocal 'CREDORA_CONSULTA_PASSWORD' $ConsultaPassword'''
    if 'function CredencialLocal(' not in item[1]:
        item[1] = substituir(item[1], r"^\$ErrorActionPreference='Stop'$", bloco, 'testar-v1.ps1/inicializacao')
    return arquivos


def main():
    arquivos = preparar()
    # Todas as substituições foram validadas antes de escrever.
    escritos = []
    try:
        for caminho, (original, texto, bom, crlf) in arquivos.items():
            dados = texto.replace('\n','\r\n' if crlf else '\n').encode('utf-8-sig' if bom else 'utf-8')
            if dados != original:
                escritos.append((caminho, original))
                caminho.write_bytes(dados)
    except OSError:
        for caminho, original in reversed(escritos):
            caminho.write_bytes(original)
        raise
    for caminho in arquivos:
        print('OK:', caminho.relative_to(ROOT).as_posix())
    print('Configuracoes atualizadas. .env e containers preservados.')

if __name__ == '__main__':
    try:
        main()
    except (ValueError, OSError) as erro:
        raise SystemExit(str(erro)) from None
