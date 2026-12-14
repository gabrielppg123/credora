"""Prepara o Secret da Credora no Kubernetes local sem imprimir credenciais."""
import argparse
import json
import subprocess
from configurar_local import ROOT, ler_env, validar


def executar(contexto, *args, dados=None):
    resultado = subprocess.run(
        ['kubectl', '--context', contexto, '--request-timeout=15s', *args],
        input=dados, capture_output=True, text=True,
    )
    if resultado.returncode:
        raise RuntimeError('Consulta ou criacao Kubernetes falhou. Verifique o cluster e as permissoes; nenhuma credencial exibida.')
    return resultado.stdout.strip()


def manifesto(valores):
    return {'apiVersion': 'v1', 'kind': 'Secret',
            'metadata': {'name': 'credora-secrets', 'namespace': 'credora'},
            'type': 'Opaque', 'stringData': {
                'db-password': valores['DB_PASSWORD'],
                'admin-password': valores['CREDORA_ADMIN_PASSWORD'],
                'consulta-password': valores['CREDORA_CONSULTA_PASSWORD']}}


def criar(contexto, valores):
    executar(contexto, 'get', 'namespace', 'credora', '-o', 'name')
    if executar(contexto, '-n', 'credora', 'get', 'secret', 'credora-secrets', '--ignore-not-found', '-o', 'name'):
        print('Secret existente preservado. Valores nao comparados nem alterados.')
        return
    # Evita inventar credenciais para um banco persistido ou ambiente existente.
    for recurso in ('pvc', 'deployment', 'statefulset', 'pod'):
        if executar(contexto, '-n', 'credora', 'get', recurso, '-o', 'name'):
            raise RuntimeError('Ambiente existente sem Secret. Restaure o Secret original antes de prosseguir.')
    # create, nao apply: nao sobrescreve Secret nem salva valores em anotacao.
    executar(contexto, 'create', '-f', '-', dados=json.dumps(manifesto(valores)))
    print('Secret credora-secrets criado. Valores nao exibidos.')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--create', action='store_true', help='Cria somente o Secret em namespace local novo.')
    parser.add_argument('--context', choices=['docker-desktop'])
    args = parser.parse_args()
    if args.create and not args.context:
        parser.error('--create exige --context docker-desktop')
    valores = ler_env(ROOT / '.env')
    validar(valores)
    manifesto(valores)
    print('Configuracao local do Secret validada. Valores nao exibidos.')
    if args.create:
        criar(args.context, valores)
    else:
        print('Modo de verificacao: Kubernetes nao consultado nem alterado.')


if __name__ == '__main__':
    try:
        main()
    except (ValueError, RuntimeError, OSError, UnicodeError):
        # Nao imprimir excecoes que possam incluir dados de configuracao.
        raise SystemExit('Nao foi possivel concluir a configuracao. Verifique o .env, o contexto local e a existencia de dados persistidos. Nenhuma credencial exibida.') from None
