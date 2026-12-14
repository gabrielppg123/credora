"""Importa credenciais dos containers locais existentes, sem exibir valores."""
import json
import re
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


def ambiente(container):
    resultado = subprocess.run(
        ['docker', 'inspect', '--format', '{{json .Config.Env}}', container],
        capture_output=True, text=True, check=False,
    )
    if resultado.returncode:
        raise RuntimeError(f'Nao foi possivel consultar o container {container}.')
    return dict(item.split('=', 1) for item in json.loads(resultado.stdout) if '=' in item)


def recuperar():
    pg = ambiente('credora-postgres-1')
    api = ambiente('credora-backend-1')
    db2 = ambiente('credora-db2-db2-1')
    if (api.get('DB_URL') != 'jdbc:postgresql://postgres:5432/credora'
            or api.get('DB_USER') != pg.get('POSTGRES_USER')
            or not pg.get('POSTGRES_PASSWORD')
            or api.get('DB_PASSWORD') != pg.get('POSTGRES_PASSWORD')):
        raise RuntimeError('Configuracao PostgreSQL divergente. Nenhum arquivo foi alterado.')
    valores = {
        'POSTGRES_PASSWORD': pg['POSTGRES_PASSWORD'],
        'DB_PASSWORD': api['DB_PASSWORD'],
        'CREDORA_ADMIN_PASSWORD': api.get('CREDORA_ADMIN_PASSWORD'),
        'CREDORA_CONSULTA_PASSWORD': api.get('CREDORA_CONSULTA_PASSWORD'),
        'CREDORA_DB2_PASSWORD': db2.get('DB2INST1_PASSWORD'),
        'CREDORA_SEED': api.get('CREDORA_SEED', 'true'),
    }
    for chave, valor in valores.items():
        if not valor or not re.fullmatch(r'[A-Za-z0-9_!@%&*+=:.,/?~^-]+', valor):
            raise RuntimeError(f'Valor ausente ou formato nao suportado: {chave}. Nenhum arquivo foi alterado.')
    return valores


def main():
    destino = ROOT / '.env'
    if destino.exists():
        print('.env ja existe. Nenhum arquivo foi alterado.')
        return
    valores = recuperar()
    texto = '# Credenciais locais. Nao versionar.\n' + ''.join(f'{k}={v}\n' for k, v in valores.items())
    with destino.open('x', encoding='utf-8', newline='\n') as arquivo:
        arquivo.write(texto)
    print('Credenciais locais recuperadas. Valores nao exibidos.')
    print('PostgreSQL, usuarios Credora e DB2: configuracoes importadas.')
    print('Nenhum container, banco ou senha foi alterado.')


if __name__ == '__main__':
    try:
        main()
    except RuntimeError as erro:
        raise SystemExit(str(erro)) from None
    except (OSError, ValueError, TypeError, KeyError):
        raise SystemExit('Falha na recuperacao das credenciais. Confira o ambiente local sem compartilhar valores.') from None
