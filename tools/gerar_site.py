"""Gera as imagens do site a partir dos desenhos do próprio aplicativo.

Uso: python tools/gerar_site.py

- site/assets/pic/*.svg: pictogramas, convertidos de app/src/main/res/drawable/pic_*.xml
- site/assets/logo.svg: ícone do aplicativo
- site/assets/telas/*.webp: capturas de app/build/capturas (precisa de Pillow; grave antes
  as capturas com -Proborazzi.test.record=true)
- site/assets/qr.svg: código QR do endereço do site (precisa do pacote "qrcode")
"""

import shutil
import xml.etree.ElementTree as ET
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
DESENHOS = RAIZ / "app/src/main/res/drawable"
CAPTURAS = RAIZ / "app/build/capturas"
ASSETS = RAIZ / "site/assets"
ENDERECO = "https://victxrcb.github.io/EuComunico/#instalar"

ANDROID = "{http://schemas.android.com/apk/res/android}"
ATRIBUTOS = {
    "pathData": "d",
    "fillColor": "fill",
    "strokeColor": "stroke",
    "strokeWidth": "stroke-width",
    "strokeLineCap": "stroke-linecap",
    "strokeLineJoin": "stroke-linejoin",
}
TELAS = {
    "11-sugestoes": "sugestoes",
    "03-frase-pessoas": "frase",
    "07-editor": "editor",
    "08-fonte-2x": "fonte-grande",
}


def vetor_para_svg(origem: Path) -> str:
    vetor = ET.parse(origem).getroot()
    largura = vetor.get(ANDROID + "viewportWidth")
    altura = vetor.get(ANDROID + "viewportHeight")
    caminhos = []
    for elemento in vetor:
        if elemento.tag != "path":
            raise ValueError(f"{origem.name}: elemento não suportado <{elemento.tag}>")
        atributos = {"fill": "none"}
        for nome, valor in elemento.attrib.items():
            chave = nome.removeprefix(ANDROID)
            if chave not in ATRIBUTOS:
                raise ValueError(f"{origem.name}: atributo não suportado {chave}")
            if valor.startswith("#") and len(valor) == 9:
                raise ValueError(f"{origem.name}: cor com transparência {valor}")
            atributos[ATRIBUTOS[chave]] = valor
        texto = " ".join(f'{n}="{v}"' for n, v in atributos.items())
        caminhos.append(f"<path {texto}/>")
    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {largura} {altura}">'
        + "".join(caminhos)
        + "</svg>\n"
    )


def pictogramas() -> int:
    destino = ASSETS / "pic"
    destino.mkdir(parents=True, exist_ok=True)
    total = 0
    for origem in sorted(DESENHOS.glob("pic_*.xml")):
        nome = origem.stem.removeprefix("pic_")
        (destino / f"{nome}.svg").write_text(
            vetor_para_svg(origem), encoding="utf-8", newline="\n",
        )
        total += 1
    return total


def telas() -> int:
    try:
        from PIL import Image
    except ImportError:
        print("Pillow não instalado: capturas não atualizadas.")
        return 0
    destino = ASSETS / "telas"
    destino.mkdir(parents=True, exist_ok=True)
    total = 0
    for origem, nome in TELAS.items():
        arquivo = CAPTURAS / f"{origem}.png"
        if not arquivo.exists():
            print(f"Captura ausente: {arquivo.name}")
            continue
        imagem = Image.open(arquivo).convert("RGB")
        imagem.thumbnail((1600, 1600))
        imagem.save(destino / f"{nome}.webp", "WEBP", quality=86, method=6)
        total += 1
    return total


def codigo_qr() -> bool:
    try:
        import qrcode
        import qrcode.image.svg
    except ImportError:
        print('Pacote "qrcode" não instalado: código QR não atualizado.')
        return False
    imagem = qrcode.make(ENDERECO, image_factory=qrcode.image.svg.SvgPathImage, border=2)
    imagem.save(ASSETS / "qr.svg")
    return True


if __name__ == "__main__":
    ASSETS.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(RAIZ / "design/eu-comunico-icone.svg", ASSETS / "logo.svg")
    print(f"{pictogramas()} pictogramas, {telas()} capturas, QR: {codigo_qr()}")
