#!/usr/bin/env python3
"""Gera as imagens do jogo a partir das cenas desenhadas em SVG.

Cada cena fica em tools/cenas/<id>.svg. Dentro do SVG, cada diferença possível é marcada assim:

    data-dif="3" data-estado="a"   -> elemento que só existe na imagem original
    data-dif="3" data-estado="b"   -> elemento que só existe na imagem alterada
    data-nome="relógio" data-nivel="2"   -> em qualquer elemento da diferença (1 = fácil, 3 = sutil)

O script renderiza a imagem original e, para cada diferença, uma versão com só aquela alteração.
Comparando as duas ele descobre o retângulo exato que mudou, recorta esse pedaço e grava as
coordenadas. O app sorteia 7 recortes e cola sobre a imagem base para montar a réplica.

Saída:
    app/src/main/assets/cenas/cenas.json        coordenadas de todas as diferenças
    app/src/main/assets/cenas/<id>/base.webp    imagem original
    app/src/main/assets/cenas/<id>/dif_NN.webp  recorte de cada diferença
    tools/saida/<id>_conferencia.png            original x todas as diferenças, para revisão visual

Requisitos: Python 3 com Pillow, rsvg-convert (librsvg) e cwebp (libwebp).
Uso: python3 tools/gerar_cenas.py
"""

import json
import math
import shutil
import subprocess
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw

RAIZ = Path(__file__).resolve().parent
PASTA_CENAS = RAIZ / "cenas"
PASTA_SAIDA = RAIZ / "saida"
PASTA_ASSETS = RAIZ.parent / "app" / "src" / "main" / "assets" / "cenas"

LARGURA, ALTURA = 1200, 900
ORDEM_DAS_CENAS = ["sala"]

MARGEM_DO_RECORTE = 3
RAIO_MINIMO = 64          # área de toque mínima, em pixels da imagem
FOLGA_DO_RAIO = 14
AREA_MINIMA_ALTERADA = 120
TAMANHO_MAXIMO = 340
DISTANCIA_MINIMA_ENTRE_CENTROS = 100
MINIMO_DE_DIFERENCAS = 9

NS_SVG = "http://www.w3.org/2000/svg"
ET.register_namespace("", NS_SVG)


def renderizar(arvore, destino):
    """Grava o SVG em disco e converte para PNG no tamanho do jogo."""
    svg_temporario = destino.with_suffix(".svg")
    arvore.write(svg_temporario, encoding="utf-8", xml_declaration=True)
    subprocess.run(
        ["rsvg-convert", "-w", str(LARGURA), "-h", str(ALTURA), "-o", str(destino), str(svg_temporario)],
        check=True,
    )
    svg_temporario.unlink()
    return Image.open(destino).convert("RGB")


def aplicar_estados(raiz, diferencas_ativas):
    """Mostra o estado 'b' das diferenças ativas e o estado 'a' de todas as outras."""
    for elemento in raiz.iter():
        numero = elemento.get("data-dif")
        if numero is None:
            continue
        alterada = int(numero) in diferencas_ativas
        visivel = (elemento.get("data-estado") == "b") == alterada
        if visivel:
            elemento.attrib.pop("display", None)
        else:
            elemento.set("display", "none")


def ler_diferencas(raiz):
    """Devolve {numero: {"nome": ..., "nivel": ...}} lendo os atributos data-* do SVG."""
    diferencas = {}
    for elemento in raiz.iter():
        numero = elemento.get("data-dif")
        if numero is None:
            continue
        if elemento.get("data-estado") not in ("a", "b"):
            sys.exit(f"Diferença {numero}: data-estado precisa ser 'a' ou 'b'.")
        dados = diferencas.setdefault(int(numero), {"nome": None, "nivel": None})
        if elemento.get("data-nome"):
            dados["nome"] = elemento.get("data-nome")
        if elemento.get("data-nivel"):
            dados["nivel"] = int(elemento.get("data-nivel"))
    for numero, dados in diferencas.items():
        if not dados["nome"] or dados["nivel"] not in (1, 2, 3):
            sys.exit(f"Diferença {numero}: faltou data-nome ou data-nivel (1 a 3).")
    return dict(sorted(diferencas.items()))


def salvar_webp(imagem, destino):
    """Grava em WebP sem perda: fora das diferenças, original e réplica ficam idênticas pixel a pixel."""
    png_temporario = destino.with_suffix(".png")
    imagem.save(png_temporario)
    subprocess.run(["cwebp", "-quiet", "-lossless", "-z", "9", str(png_temporario), "-o", str(destino)], check=True)
    png_temporario.unlink()


def gerar_cena(identificador):
    arquivo_svg = PASTA_CENAS / f"{identificador}.svg"
    arvore = ET.parse(arquivo_svg)
    raiz = arvore.getroot()
    titulo = raiz.get("data-titulo") or identificador
    diferencas = ler_diferencas(raiz)
    if len(diferencas) < MINIMO_DE_DIFERENCAS:
        sys.exit(f"{identificador}: só {len(diferencas)} diferenças; o mínimo é {MINIMO_DE_DIFERENCAS}.")

    pasta_cena = PASTA_ASSETS / identificador
    if pasta_cena.exists():
        shutil.rmtree(pasta_cena)
    pasta_cena.mkdir(parents=True)

    aplicar_estados(raiz, set())
    original = renderizar(arvore, PASTA_SAIDA / f"{identificador}_original.png")
    salvar_webp(original, pasta_cena / "base.webp")

    registros = []
    avisos = []
    for numero, dados in diferencas.items():
        aplicar_estados(raiz, {numero})
        alterada = renderizar(arvore, PASTA_SAIDA / f"{identificador}_dif_{numero:02d}.png")
        diferenca = ImageChops.difference(original, alterada)
        caixa = diferenca.getbbox()
        if caixa is None:
            sys.exit(f"{identificador}: a diferença {numero} ({dados['nome']}) não muda nenhum pixel.")

        esquerda = max(0, caixa[0] - MARGEM_DO_RECORTE)
        topo = max(0, caixa[1] - MARGEM_DO_RECORTE)
        direita = min(LARGURA, caixa[2] + MARGEM_DO_RECORTE)
        base = min(ALTURA, caixa[3] + MARGEM_DO_RECORTE)
        largura, altura = direita - esquerda, base - topo

        pixels_alterados = sum(1 for valor in diferenca.convert("L").crop(caixa).getdata() if valor > 0)
        if pixels_alterados < AREA_MINIMA_ALTERADA:
            avisos.append(f"dif {numero} ({dados['nome']}): só {pixels_alterados} pixels mudam; pode ficar invisível")
        if max(largura, altura) > TAMANHO_MAXIMO:
            avisos.append(f"dif {numero} ({dados['nome']}): recorte de {largura}x{altura}; grande demais")

        nome_recorte = f"dif_{numero:02d}.webp"
        salvar_webp(alterada.crop((esquerda, topo, direita, base)), pasta_cena / nome_recorte)

        raio = max(RAIO_MINIMO, round(max(largura, altura) / 2) + FOLGA_DO_RAIO)
        registros.append({
            "id": numero,
            "nome": dados["nome"],
            "nivel": dados["nivel"],
            "recorte": f"{identificador}/{nome_recorte}",
            "x": esquerda,
            "y": topo,
            "largura": largura,
            "altura": altura,
            "centroX": esquerda + largura // 2,
            "centroY": topo + altura // 2,
            "raio": raio,
        })
        (PASTA_SAIDA / f"{identificador}_dif_{numero:02d}.png").unlink()

    for i, primeira in enumerate(registros):
        for segunda in registros[i + 1:]:
            distancia = math.hypot(primeira["centroX"] - segunda["centroX"], primeira["centroY"] - segunda["centroY"])
            if distancia < DISTANCIA_MINIMA_ENTRE_CENTROS:
                avisos.append(f"dif {primeira['id']} e {segunda['id']} estão a {distancia:.0f} px; perto demais")

    aplicar_estados(raiz, set(diferencas))
    todas = renderizar(arvore, PASTA_SAIDA / f"{identificador}_todas.png")
    montar_conferencia(identificador, original, todas, registros)

    print(f"{identificador}: {len(registros)} diferenças, base {(pasta_cena / 'base.webp').stat().st_size // 1024} KB")
    for registro in registros:
        print(f"   {registro['id']:>2}  nível {registro['nivel']}  {registro['largura']:>3}x{registro['altura']:<3}"
              f"  centro ({registro['centroX']:>4},{registro['centroY']:>3})  raio {registro['raio']:>3}  {registro['nome']}")
    for aviso in avisos:
        print(f"   AVISO: {aviso}")

    return {"id": identificador, "titulo": titulo, "base": f"{identificador}/base.webp", "diferencas": registros}, avisos


def montar_conferencia(identificador, original, todas, registros):
    """Monta original e alterada lado a lado, com as áreas de toque desenhadas, para revisão visual."""
    folha = Image.new("RGB", (LARGURA * 2 + 20, ALTURA), "#111111")
    folha.paste(original, (0, 0))
    marcada = todas.copy()
    desenho = ImageDraw.Draw(marcada)
    for registro in registros:
        cx, cy, raio = registro["centroX"], registro["centroY"], registro["raio"]
        desenho.ellipse((cx - raio, cy - raio, cx + raio, cy + raio), outline="#FF2D2D", width=3)
        desenho.text((cx - raio + 6, cy - raio + 4), str(registro["id"]), fill="#FF2D2D")
    folha.paste(marcada, (LARGURA + 20, 0))
    folha.save(PASTA_SAIDA / f"{identificador}_conferencia.png")


def main():
    for ferramenta in ("rsvg-convert", "cwebp"):
        if shutil.which(ferramenta) is None:
            sys.exit(f"Ferramenta ausente: {ferramenta}. No macOS: brew install librsvg webp")

    PASTA_SAIDA.mkdir(exist_ok=True)
    PASTA_ASSETS.mkdir(parents=True, exist_ok=True)

    pedidas = sys.argv[1:] or ORDEM_DAS_CENAS
    cenas, total_de_avisos = [], 0
    for identificador in ORDEM_DAS_CENAS:
        if not (PASTA_CENAS / f"{identificador}.svg").exists():
            continue
        if identificador not in pedidas:
            continue
        cena, avisos = gerar_cena(identificador)
        cenas.append(cena)
        total_de_avisos += len(avisos)

    if set(pedidas) == set(ORDEM_DAS_CENAS) or not sys.argv[1:]:
        catalogo = {"largura": LARGURA, "altura": ALTURA, "cenas": cenas}
        (PASTA_ASSETS / "cenas.json").write_text(
            json.dumps(catalogo, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        print(f"cenas.json gravado com {len(cenas)} cena(s).")
    else:
        print("Geração parcial: cenas.json não foi regravado.")
    if total_de_avisos:
        print(f"{total_de_avisos} aviso(s) acima: revise antes de usar.")


if __name__ == "__main__":
    main()
