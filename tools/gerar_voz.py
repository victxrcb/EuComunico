"""Gera os áudios da demonstração do site com a ElevenLabs, uma palavra por arquivo.

Só é enviado ao serviço o vocabulário fixo da demonstração (site/motor.js). Nada digitado ou
montado por visitantes sai do navegador, e a chave nunca vai para o site nem para o repositório.

A chave (começa com "sk_") é lida do arquivo
%USERPROFILE%\\.eucomunico-assinatura\\elevenlabs.key ou, se ele não existir, da variável
ELEVENLABS_API_KEY.

Uso:
  python tools/gerar_voz.py --listar                 palavras e total de caracteres (sem chave)
  python tools/gerar_voz.py --vozes                  vozes disponíveis na conta
  python tools/gerar_voz.py --voz ID_DA_VOZ          gera os arquivos que faltam
  python tools/gerar_voz.py --voz ID_DA_VOZ --refazer
"""

import argparse
import hashlib
import json
import os
import subprocess
import sys
import unicodedata
import urllib.error
import urllib.request
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
DESTINO = RAIZ / "site/assets/voz"
MANIFESTO = RAIZ / "site/vozes.js"
ARQUIVO_DA_CHAVE = Path.home() / ".eucomunico-assinatura/elevenlabs.key"
API = "https://api.elevenlabs.io/v1"
MULTI = "eleven_multilingual_v2"
# O texto anterior não é falado; ele evita que palavras curtas saiam em outro idioma.
PADRAO = {"model_id": MULTI, "previous_text": "Vamos falar em português do Brasil. A palavra é:"}
SEMENTE_7 = {**PADRAO, "seed": 7}
REPITA = {"model_id": MULTI, "previous_text": "Repita comigo:", "seed": 11}
FLASH = {"model_id": "eleven_flash_v2_5", "language_code": "pt", "seed": 5}
# Palavras que saíram erradas com o pedido padrão, conferidas por transcrição.
AJUSTES = {
    "de": FLASH, "para a": FLASH,
    "eu": REPITA, "em": REPITA, "ir para o": REPITA,
    "gosto de": SEMENTE_7, "para": SEMENTE_7, "vou para o": SEMENTE_7,
    "vou para a": SEMENTE_7, "ir para a": SEMENTE_7,
    "no": {**PADRAO, "seed": 21, "pontuacao": "!"},
}


def falas() -> list[str]:
    saida = subprocess.run(
        ["node", "-e", "console.log(JSON.stringify(require('./site/motor.js').falas))"],
        cwd=RAIZ, capture_output=True, check=True,
    ).stdout
    return json.loads(saida.decode("utf-8"))


def nome_do_arquivo(fala: str) -> str:
    sem_acento = unicodedata.normalize("NFD", fala).encode("ascii", "ignore").decode()
    nome = "-".join(sem_acento.lower().split())
    if sem_acento != fala:
        # "avó" e "avô" ficariam iguais sem o acento: o resumo do texto os distingue.
        nome += "-" + hashlib.sha1(fala.encode("utf-8")).hexdigest()[:6]
    return f"{nome}.mp3"


def chave() -> str:
    # O arquivo do projeto vem primeiro: uma variável antiga no sistema não o encobre.
    if ARQUIVO_DA_CHAVE.is_file():
        valor = ARQUIVO_DA_CHAVE.read_text(encoding="utf-8-sig").strip()
    else:
        valor = os.environ.get("ELEVENLABS_API_KEY", "").strip()
    if not valor.startswith("sk_"):
        sys.exit(
            'Chave ausente ou inválida: a chave da ElevenLabs começa com "sk_".\n'
            f"Grave a chave em {ARQUIVO_DA_CHAVE} ou defina ELEVENLABS_API_KEY",
        )
    return valor


def pedir(caminho: str, corpo: dict | None = None) -> bytes:
    pedido = urllib.request.Request(
        f"{API}/{caminho}",
        data=None if corpo is None else json.dumps(corpo).encode("utf-8"),
        headers={"xi-api-key": chave(), "Content-Type": "application/json"},
    )
    try:
        with urllib.request.urlopen(pedido, timeout=60) as resposta:
            return resposta.read()
    except urllib.error.HTTPError as erro:
        sys.exit(f"ElevenLabs respondeu {erro.code}: {erro.read().decode('utf-8', 'replace')}")


def listar_vozes() -> None:
    for voz in json.loads(pedir("voices"))["voices"]:
        rotulos = voz.get("labels") or {}
        detalhes = ", ".join(
            rotulos[c] for c in ("gender", "age", "accent", "language") if rotulos.get(c)
        )
        print(f"{voz['voice_id']}  {voz['name']}  [{voz.get('category')}] {detalhes}")


def gerar(voz: str, refazer: bool) -> None:
    palavras = falas()
    nomes = {fala: nome_do_arquivo(fala) for fala in palavras}
    if len(set(nomes.values())) != len(nomes):
        sys.exit("Duas falas diferentes geraram o mesmo nome de arquivo.")
    DESTINO.mkdir(parents=True, exist_ok=True)
    novos = 0
    for fala, nome in nomes.items():
        arquivo = DESTINO / nome
        if arquivo.exists() and not refazer:
            continue
        corpo = dict(AJUSTES.get(fala, PADRAO))
        corpo["text"] = fala[0].upper() + fala[1:] + corpo.pop("pontuacao", ".")
        audio = pedir(f"text-to-speech/{voz}?output_format=mp3_44100_64", corpo)
        arquivo.write_bytes(audio)
        novos += 1
        print(f"{nome}  ({len(audio)} bytes)")
    manifesto = {fala: f"assets/voz/{nome}" for fala, nome in sorted(nomes.items())}
    MANIFESTO.write_text(
        "// Gerado por tools/gerar_voz.py.\n"
        f"window.Vozes = {json.dumps(manifesto, ensure_ascii=False, indent=2)};\n",
        encoding="utf-8", newline="\n",
    )
    print(f"{novos} áudios novos, {len(nomes)} no total.")


if __name__ == "__main__":
    for saida in (sys.stdout, sys.stderr):
        saida.reconfigure(encoding="utf-8")
    opcoes = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    opcoes.add_argument("--listar", action="store_true")
    opcoes.add_argument("--vozes", action="store_true")
    opcoes.add_argument("--voz")
    opcoes.add_argument("--refazer", action="store_true")
    args = opcoes.parse_args()
    if args.listar:
        lista = falas()
        print(", ".join(lista))
        print(f"{len(lista)} falas, {sum(map(len, lista))} caracteres.")
    elif args.vozes:
        listar_vozes()
    elif args.voz:
        gerar(args.voz, args.refazer)
    else:
        opcoes.print_help()
