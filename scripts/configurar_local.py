"""Configura credenciais de uma instalacao local, sem expor valores."""
import argparse
import re
import secrets
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
CHAVES = ('POSTGRES_PASSWORD', 'DB_PASSWORD', 'CREDORA_ADMIN_PASSWORD',
          'CREDORA_CONSULTA_PASSWORD', 'CREDORA_DB2_PASSWORD')
FORMATO = re.compile(r'[A-Za-z0-9_!@%&*+=:.,/?~^-]+')


def ler_env(caminho):
    valores = {}
    for linha in caminho.read_text(encoding='utf-8-sig').splitlines():
        chave, separador, valor = linha.partition('=')
        if not separador or chave.lstrip().startswith('#'):
            continue
        chave = chave.strip()
        if chave in valores:
            raise ValueError(f'Chave duplicada: {chave}.')
        valores[chave] = valor
    return valores


def validar(valores):
    for chave in CHAVES:
        if not FORMATO.fullmatch(valores.get(chave, '')):
            raise ValueError(f'Credencial ausente ou formato nao suportado: {chave}.')
    if valores['DB_PASSWORD'] != valores['POSTGRES_PASSWORD']:
        raise ValueError('DB_PASSWORD e POSTGRES_PASSWORD divergem. Verifique o ambiente PostgreSQL.')


def docker_consulta(*args):
    resultado = subprocess.run(['docker', *args], capture_output=True, text=True)
    if resultado.returncode:
        raise RuntimeError('Docker indisponivel. Nenhuma credencial gerada.')
    return resultado.stdout.splitlines()


def verificar_instalacao_nova():
    # Se houver dados persistidos sem .env, nao inventar senhas para esses dados.
    containers = docker_consulta('ps', '-a', '--format', '{{.Names}}')
    volumes = docker_consulta('volume', 'ls', '--format', '{{.Name}}')
    if any(n.lower().startswith(('credora-', 'credora_')) for n in containers + volumes):
        raise RuntimeError('Ambiente Credora existente. Use recuperar_credenciais.py ou restaure o .env original.')


def senha():
    return 'Aa1' + secrets.token_hex(16)


def configurar(raiz):
    caminho = raiz / '.env'
    if caminho.exists():
        valores = ler_env(caminho)
        validar(valores)
        print('.env existente validado. Nenhuma credencial alterada.')
        return valores
    verificar_instalacao_nova()
    pg = senha()
    valores = {'POSTGRES_PASSWORD': pg, 'DB_PASSWORD': pg,
               'CREDORA_ADMIN_PASSWORD': senha(), 'CREDORA_CONSULTA_PASSWORD': senha(),
               'CREDORA_DB2_PASSWORD': senha(), 'CREDORA_SEED': 'true'}
    validar(valores)
    with caminho.open('x', encoding='utf-8', newline='\n') as arquivo:
        arquivo.write('# Credenciais locais. Nao versionar.\n')
        for chave, valor in valores.items():
            arquivo.write(f'{chave}={valor}\n')
    print('.env criado com credenciais aleatorias. Valores nao exibidos.')
    return valores


def verificar_veltrix(valores, raiz_veltrix):
    arquivo = raiz_veltrix / '.env'
    if not arquivo.is_file():
        raise ValueError('.env do Veltrix ausente. Nenhum arquivo Veltrix alterado.')
    veltrix = ler_env(arquivo)
    if veltrix.get('CREDORA_CONSULTA_PASSWORD') != valores['CREDORA_CONSULTA_PASSWORD']:
        raise ValueError('Credencial consulta diverge no Veltrix. Nenhum arquivo Veltrix alterado.')
    print('Credencial de integracao com Veltrix: correspondente.')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--verificar-veltrix', type=Path, metavar='DIRETORIO')
    args = parser.parse_args()
    valores = configurar(ROOT)
    if args.verificar_veltrix:
        verificar_veltrix(valores, args.verificar_veltrix)
    print('Nenhum container ou banco foi alterado.')


if __name__ == '__main__':
    try:
        main()
    except (ValueError, RuntimeError) as erro:
        raise SystemExit(str(erro)) from None
    except (OSError, UnicodeError):
        raise SystemExit('Falha ao acessar configuracao local. Nenhuma credencial exibida.') from None
