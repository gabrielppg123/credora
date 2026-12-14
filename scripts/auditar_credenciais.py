"""Audita credenciais locais nos arquivos preparados para commit, sem exibir valores."""
import base64
from pathlib import Path
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]
CHAVES = ("POSTGRES_PASSWORD", "DB_PASSWORD", "CREDORA_ADMIN_PASSWORD",
          "CREDORA_CONSULTA_PASSWORD", "CREDORA_DB2_PASSWORD")


def git(*args):
    return subprocess.run(["git", *args], cwd=ROOT, check=True,
                          stdout=subprocess.PIPE, stderr=subprocess.PIPE).stdout


def main():
    valores = {}
    for linha in (ROOT / ".env").read_text(encoding="utf-8-sig").splitlines():
        chave, sep, valor = linha.partition("=")
        if sep and chave.strip() in CHAVES:
            chave = chave.strip()
            if chave in valores or not valor:
                raise ValueError("Credencial ausente ou duplicada.")
            valores[chave] = valor.encode("utf-8")
    if set(valores) != set(CHAVES):
        raise ValueError("Configuracao de credenciais incompleta.")
    arquivos = [a.decode("utf-8") for a in git("ls-files", "-z").split(b"\0") if a]
    if not arquivos:
        raise ValueError("Nenhum arquivo preparado para auditoria.")
    ocorrencias = 0
    for arquivo in arquivos:
        conteudo = git("show", ":" + arquivo)
        for chave, valor in valores.items():
            if valor in conteudo or base64.b64encode(valor) in conteudo:
                print(f"ATENCAO: {arquivo} - {chave}")
                ocorrencias += 1
    print(f"Credenciais verificadas: {len(valores)}")
    print(f"Arquivos verificados: {len(arquivos)}")
    print(f"Ocorrencias encontradas: {ocorrencias}")
    return 1 if ocorrencias else 0


if __name__ == "__main__":
    try:
        sys.exit(main())
    except (OSError, ValueError, subprocess.CalledProcessError):
        print("Auditoria interrompida: confira .env e indice Git. Valores nao exibidos.", file=sys.stderr)
        sys.exit(2)
