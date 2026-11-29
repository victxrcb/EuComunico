# -*- coding: utf-8 -*-
"""Gera os recursos visuais e sonoros próprios do aplicativo "Eu Comunico".

Todos os desenhos são originais, feitos com formas geométricas simples neste arquivo.
Execute a partir da raiz do projeto:  python tools/gerar_recursos.py
Saídas: vetores em res/drawable, ícone do aplicativo, som de seleção, catálogo Kotlin
e uma folha de conferência em build/pictogramas.html.
"""
import math
import os
import struct
import wave

RAIZ = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(RAIZ, "app", "src", "main", "res")
KOTLIN = os.path.join(RAIZ, "app", "src", "main", "java", "br", "com", "eucomunico", "ui", "components")

# Paleta
TINTA = "#1F2A44"
BRANCO = "#FFFFFF"
PELE = "#F2C49B"
PELE_M = "#C98E62"
PELE_E = "#8D5A3B"
CABELO = "#4A2E1F"
CABELO_P = "#26201D"
LOIRO = "#B9772B"
GRISALHO = "#B9C0C9"
AZUL = "#2F6FD6"
AZUL_C = "#A9D2F5"
VERDE = "#2E8B57"
VERDE_C = "#9BD3A8"
VERMELHO = "#D64541"
ROSA = "#E8739A"
AMARELO = "#F7C531"
LARANJA = "#EF8A2B"
ROXO = "#7B57B8"
MARROM = "#8A5A33"
CINZA = "#8D97A5"
CINZA_C = "#DDE2E8"


# ---------------------------------------------------------------- formas

def forma(d, fill=None, stroke=TINTA, w=3.0):
    return {"d": d, "fill": fill, "stroke": stroke, "w": w}


def n(v):
    return ("%.2f" % v).rstrip("0").rstrip(".")


def circ(cx, cy, r, fill=None, stroke=TINTA, w=3.0):
    return elipse(cx, cy, r, r, fill, stroke, w)


def elipse(cx, cy, rx, ry, fill=None, stroke=TINTA, w=3.0):
    d = "M%s,%s a%s,%s 0 1,0 %s,0 a%s,%s 0 1,0 %s,0 z" % (
        n(cx - rx), n(cy), n(rx), n(ry), n(2 * rx), n(rx), n(ry), n(-2 * rx))
    return forma(d, fill, stroke, w)


def ret(x, y, wd, h, r=0, fill=None, stroke=TINTA, w=3.0):
    if r <= 0:
        d = "M%s,%s h%s v%s h%s z" % (n(x), n(y), n(wd), n(h), n(-wd))
    else:
        d = ("M%s,%s h%s a%s,%s 0 0,1 %s,%s v%s a%s,%s 0 0,1 %s,%s h%s "
             "a%s,%s 0 0,1 %s,%s v%s a%s,%s 0 0,1 %s,%s z") % (
            n(x + r), n(y), n(wd - 2 * r), n(r), n(r), n(r), n(r), n(h - 2 * r),
            n(r), n(r), n(-r), n(r), n(-(wd - 2 * r)), n(r), n(r), n(-r), n(-r),
            n(-(h - 2 * r)), n(r), n(r), n(r), n(-r))
    return forma(d, fill, stroke, w)


def linha(d, cor=TINTA, w=4.0):
    return forma(d, None, cor, w)


def poli(pontos, fill=None, stroke=TINTA, w=3.0):
    d = "M" + " L".join("%s,%s" % (n(x), n(y)) for x, y in pontos) + " z"
    return forma(d, fill, stroke, w)


def gota(cx, y, r, fill=AZUL, stroke=TINTA, w=2.5):
    d = "M%s,%s C%s,%s %s,%s %s,%s a%s,%s 0 0,0 %s,0 C%s,%s %s,%s %s,%s z" % (
        n(cx), n(y), n(cx - r * .3), n(y + r * .8), n(cx - r), n(y + r * 1.4), n(cx - r), n(y + r * 2),
        n(r), n(r), n(2 * r), n(cx + r), n(y + r * 1.4), n(cx + r * .3), n(y + r * .8), n(cx), n(y))
    return forma(d, fill, stroke, w)


def coracao(cx, cy, s, fill=VERMELHO, stroke=TINTA, w=3.0):
    d = ("M%s,%s C%s,%s %s,%s %s,%s C%s,%s %s,%s %s,%s "
         "C%s,%s %s,%s %s,%s C%s,%s %s,%s %s,%s z") % (
        n(cx), n(cy + s), n(cx - s * .6), n(cy + s * .55), n(cx - s * 1.15), n(cy + s * .05),
        n(cx - s * 1.15), n(cy - s * .4),
        n(cx - s * 1.15), n(cy - s * 1.1), n(cx - s * .25), n(cy - s * 1.15), n(cx), n(cy - s * .5),
        n(cx + s * .25), n(cy - s * 1.15), n(cx + s * 1.15), n(cy - s * 1.1), n(cx + s * 1.15), n(cy - s * .4),
        n(cx + s * 1.15), n(cy + s * .05), n(cx + s * .6), n(cy + s * .55), n(cx), n(cy + s))
    return forma(d, fill, stroke, w)


def estrela(cx, cy, r, fill=AMARELO, stroke=TINTA, w=3.0):
    pts = []
    for i in range(10):
        a = -math.pi / 2 + i * math.pi / 5
        rr = r if i % 2 == 0 else r * .45
        pts.append((cx + rr * math.cos(a), cy + rr * math.sin(a)))
    return poli(pts, fill, stroke, w)


# ---------------------------------------------------------------- pessoas

def corpo(cx, topo, larg, alt, cor):
    d = "M%s,%s v%s c0,%s %s,%s %s,%s c%s,0 %s,%s %s,%s v%s z" % (
        n(cx - larg / 2), n(topo + alt), n(-alt * .55),
        n(-alt * .28), n(larg * .2), n(-alt * .45), n(larg / 2), n(-alt * .45),
        n(larg * .3), n(larg / 2), n(alt * .17), n(larg / 2), n(alt * .45), n(alt * .55))
    return forma(d, cor)


def rosto(cx, cy, r, boca="sorriso"):
    f = [circ(cx - r * .36, cy - r * .08, r * .09, TINTA, None),
         circ(cx + r * .36, cy - r * .08, r * .09, TINTA, None)]
    if boca == "sorriso":
        f.append(linha("M%s,%s q%s,%s %s,0" % (n(cx - r * .38), n(cy + r * .32), n(r * .38), n(r * .36),
                                               n(r * .76)), TINTA, max(1.8, r * .1)))
    return f


def pessoa(cx, cy, r, pele, cabelo, estilo, roupa, base=94):
    """Desenha uma pessoa. estilo: longo, curto, marias, coque, careca."""
    f = []
    if estilo == "longo":
        f.append(forma("M%s,%s c0,%s %s,%s %s,%s c%s,0 %s,%s %s,%s l%s,%s h%s z" % (
            n(cx - r * 1.25), n(cy + r * .1), n(-r * 1.8), n(r * .7), n(-r * 1.5), n(r * 1.25), n(-r * 1.5),
            n(r * .9), n(r * 1.25), n(-r * .1), n(r * 1.25), n(r * 1.5), n(r * .05), n(r * 1.3), n(-r * 2.6)),
            cabelo))
    if estilo == "marias":
        f += [circ(cx - r * 1.12, cy + r * .1, r * .45, cabelo), circ(cx + r * 1.12, cy + r * .1, r * .45, cabelo)]
    if estilo == "coque":
        f.append(circ(cx, cy - r * 1.12, r * .45, cabelo))
    f.append(corpo(cx, cy + r * .92, r * 2.7, base - (cy + r * .92), roupa))
    f.append(circ(cx, cy, r, pele))
    if estilo in ("longo", "curto", "marias", "coque"):
        f.append(forma("M%s,%s c%s,%s %s,%s %s,0 c%s,%s %s,%s %s,%s c%s,%s %s,%s %s,%s z" % (
            n(cx - r), n(cy - r * .1), n(r * .05), n(-r * 1.35), n(r * 1.95), n(-r * 1.35), n(r * 2),
            n(-r * .55), n(r * .05), n(-r * .85), n(-r * .3), n(-r * .9), n(-r * .5),
            n(-r * .2), n(r * .45), n(-r * .8), n(r * .55), n(-r * 1.1), n(r * .5)), cabelo, TINTA, 2.5))
    if estilo == "careca":
        f += [circ(cx - r * .98, cy - r * .05, r * .24, cabelo), circ(cx + r * .98, cy - r * .05, r * .24, cabelo)]
    f += rosto(cx, cy + r * .1, r)
    return f


def oculos(cx, cy, r):
    return [circ(cx - r * .38, cy, r * .27, None, TINTA, 2), circ(cx + r * .38, cy, r * .27, None, TINTA, 2),
            linha("M%s,%s h%s" % (n(cx - r * .12), n(cy), n(r * .24)), TINTA, 2)]


def cabeca(boca, olhos="abertos", cor=AMARELO):
    f = [circ(50, 50, 42, cor, TINTA, 3.5)]
    if olhos == "abertos":
        f += [circ(35, 42, 5, TINTA, None), circ(65, 42, 5, TINTA, None)]
    elif olhos == "fechados":
        f += [linha("M27,42 q8,8 16,0"), linha("M57,42 q8,8 16,0")]
    elif olhos == "grandes":
        f += [circ(35, 41, 10, BRANCO), circ(65, 41, 10, BRANCO),
              circ(35, 41, 3.5, TINTA, None), circ(65, 41, 3.5, TINTA, None)]
    elif olhos == "apertados":
        f += [linha("M28,37 l12,6 l-12,6"), linha("M72,37 l-12,6 l12,6")]
    return f + boca


# ---------------------------------------------------------------- pictogramas

def pictogramas():
    p = {}
    # Pessoas
    p["eu"] = ("Eu", pessoa(50, 30, 19, PELE_M, CABELO_P, "curto", AZUL) + [
        linha("M72,60 Q96,86 64,80", TINTA, 14), linha("M72,60 Q96,86 64,80", AZUL, 9),
        circ(60, 78, 8, PELE_M), linha("M56,76 L46,70", TINTA, 9), linha("M56,76 L46,70", PELE_M, 4.5)])
    p["mamae"] = ("Mamãe", pessoa(50, 33, 20, PELE, CABELO, "longo", ROSA) + [coracao(82, 20, 10)])
    p["papai"] = ("Papai", pessoa(50, 33, 20, PELE_M, CABELO_P, "curto", VERDE) + [
        linha("M40,45 q5,-4 10,0 q5,-4 10,0", CABELO_P, 3.5), coracao(82, 20, 10)])
    p["irmao"] = ("Irmão", pessoa(36, 46, 17, PELE_E, CABELO_P, "curto", LARANJA)
                  + pessoa(74, 56, 12, PELE_E, CABELO_P, "curto", AZUL_C))
    p["irma"] = ("Irmã", pessoa(36, 46, 17, PELE, LOIRO, "marias", ROXO)
                 + pessoa(76, 56, 12, PELE, LOIRO, "curto", AZUL_C))
    p["avo_f"] = ("Avó", pessoa(50, 36, 20, PELE, GRISALHO, "coque", ROXO) + oculos(50, 36.4, 20))
    p["avo_m"] = ("Avô", pessoa(50, 33, 20, PELE_M, GRISALHO, "careca", MARROM) + oculos(50, 33.4, 20)
                  + [linha("M40,46 q10,-5 20,0", GRISALHO, 4)])
    p["professor"] = ("Professor ou professora", [
        ret(40, 10, 56, 44, 3, VERDE), linha("M50,22 h30", BRANCO, 3.5), linha("M50,32 h36", BRANCO, 3.5),
        linha("M50,42 h22", BRANCO, 3.5)] + pessoa(26, 42, 15, PELE_E, CABELO_P, "coque", AMARELO)
                      + [linha("M40,70 L66,46", MARROM, 4)])
    p["amigo"] = ("Amigo ou amiga", pessoa(30, 42, 15, PELE, LOIRO, "curto", AZUL)
                  + pessoa(70, 42, 15, PELE_E, CABELO_P, "marias", LARANJA)
                  + [coracao(50, 17, 10), linha("M42,76 q8,8 16,0", PELE_M, 6)])
    # Sentimentos
    p["feliz"] = ("Feliz", cabeca([forma("M26,58 q24,34 48,0 z", BRANCO)]))
    p["triste"] = ("Triste", cabeca([linha("M30,74 q20,-20 40,0"), gota(30, 50, 6)], cor=AZUL_C))
    p["bravo"] = ("Bravo", cabeca([linha("M24,28 l22,10"), linha("M76,28 l-22,10"),
                                   linha("M32,75 q18,-14 36,0", TINTA, 5)], cor="#F28B7D"))
    p["medo"] = ("Com medo", cabeca([elipse(50, 71, 13, 10, TINTA),
                                     linha("M24,26 q10,-9 20,-2"), linha("M76,26 q-10,-9 -20,-2")],
                                    "grandes", "#CDB9EA"))
    p["calmo"] = ("Calmo", cabeca([linha("M34,66 q16,12 32,0")], "fechados", VERDE_C))
    # Necessidades
    p["agua"] = ("Água", [poli([(26, 18), (74, 18), (66, 90), (34, 90)], BRANCO),
                          poli([(30, 44), (70, 44), (65, 86), (35, 86)], AZUL, None),
                          linha("M31,44 q10,-8 20,0 q10,8 19,0", AZUL, 4), gota(86, 20, 8)])
    p["comida"] = ("Comida", [circ(50, 54, 34, BRANCO), circ(50, 54, 22, CINZA_C, CINZA, 2),
                              circ(42, 50, 10, VERDE), circ(59, 50, 9, LARANJA), elipse(50, 64, 14, 7, MARROM),
                              linha("M8,22 v18 M3,22 v14 q5,8 10,0 v-14 M8,40 v44", TINTA, 3),
                              forma("M92,20 q-9,12 -6,34 h6 v30", None, TINTA, 3.5)])
    p["banheiro"] = ("Banheiro", [ret(20, 10, 22, 40, 4, BRANCO), forma(
        "M22,48 h60 c0,18 -14,28 -26,28 l4,16 h-30 l4,-18 c-8,-6 -12,-14 -12,-26 z", BRANCO),
                                  elipse(52, 49, 30, 6, AZUL_C), linha("M27,20 h8", CINZA, 4)])
    p["sono"] = ("Sono", cabeca([elipse(50, 70, 9, 11, TINTA)], "fechados", "#C9D3F2")[:] + [
        linha("M66,8 h12 l-12,12 h12", AZUL, 3.5), linha("M82,24 h14 l-14,14 h14", AZUL, 4)])
    p["descanso"] = ("Descanso", [ret(16, 26, 68, 40, 12, AZUL), ret(8, 46, 18, 32, 8, AZUL_C),
                                  ret(74, 46, 18, 32, 8, AZUL_C), ret(24, 56, 52, 20, 5, AZUL_C),
                                  linha("M18,78 v10 M82,78 v10", TINTA, 5)])
    p["dor"] = ("Dor", cabeca([linha("M32,74 q9,-10 18,0 q9,10 18,0")], "apertados", PELE)
                + [poli([(80, 4), (68, 24), (78, 24), (70, 42), (96, 18), (84, 18), (94, 4)], VERMELHO)])
    p["ajuda"] = ("Ajuda", [
        forma("M32,92 L28,66 L14,48 q-3,-8 6,-8 l12,12 V20 q5,-8 10,0 v24 h2 V12 q5,-8 10,0 v32 h2 V16 "
              "q5,-8 10,0 v30 h2 V26 q5,-8 10,0 v40 L70,92 z", PELE),
        linha("M84,18 l10,-8 M86,34 h12 M8,18 l8,8", LARANJA, 4)])
    p["calor"] = ("Calor", [circ(36, 38, 19, AMARELO), linha(
        "M36,6 v8 M36,62 v8 M4,38 h8 M60,38 h6 M13,15 l6,6 M53,55 l6,6 M13,61 l6,-6 M53,21 l6,-6", LARANJA, 4.5),
                            ret(72, 14, 14, 56, 7, BRANCO), circ(79, 78, 13, VERMELHO),
                            linha("M79,72 V28", VERMELHO, 6)])
    floco = []
    for i in range(6):
        a = i * math.pi / 3
        x, y = 50 + 40 * math.cos(a), 50 + 40 * math.sin(a)
        floco.append(linha("M50,50 L%s,%s" % (n(x), n(y)), AZUL, 5))
        bx, by = 50 + 26 * math.cos(a), 50 + 26 * math.sin(a)
        for d in (-.75, .75):
            floco.append(linha("M%s,%s L%s,%s" % (n(bx), n(by), n(bx + 14 * math.cos(a + d)),
                                                  n(by + 14 * math.sin(a + d))), AZUL, 4))
    p["frio"] = ("Frio", floco + [circ(50, 50, 7, AZUL_C)])
    # Ações
    p["brincar"] = ("Brincar", [circ(32, 66, 24, VERMELHO), linha("M12,54 q20,10 40,0", BRANCO, 5),
                                ret(60, 58, 32, 32, 3, AZUL), ret(66, 26, 28, 28, 3, AMARELO),
                                estrela(28, 22, 16, VERDE)])

    def andando(cor):
        return [circ(54, 16, 11, PELE_M),
                linha("M52,30 L46,58", cor, 12), linha("M50,36 L30,50", cor, 7), linha("M52,36 L70,48", cor, 7),
                linha("M46,58 L28,88", TINTA, 8), linha("M46,58 L62,70 L64,90", TINTA, 8)]

    p["passear"] = ("Passear", andando(AZUL) + [linha("M6,94 h88", VERDE, 5), linha(
        "M76,22 h18 m-7,-7 l7,7 l-7,7", LARANJA, 4)])
    p["comer"] = ("Comer", cabeca([elipse(50, 69, 15, 13, TINTA)], "fechados", PELE)[:] + [
        linha("M94,92 L66,76", CINZA, 6), elipse(60, 72, 10, 7, CINZA_C), circ(60, 69, 5, VERDE)])
    p["beber"] = ("Beber", [poli([(24, 34), (76, 34), (68, 92), (32, 92)], AZUL_C),
                            poli([(28, 52), (72, 52), (67, 88), (33, 88)], LARANJA, None),
                            linha("M52,76 L66,12 L88,6", VERMELHO, 6), ret(20, 28, 60, 8, 3, BRANCO)])
    p["dormir"] = ("Dormir", [ret(6, 24, 10, 66, 3, MARROM), ret(10, 56, 84, 20, 4, BRANCO),
                              ret(18, 44, 24, 14, 6, AZUL_C), circ(32, 40, 12, PELE_E),
                              linha("M26,40 q3,3 6,0 M35,40 q3,3 6,0", TINTA, 2),
                              forma("M44,56 q4,-16 24,-12 q24,0 26,14 v8 H44 z", AZUL),
                              linha("M92,76 v14", MARROM, 6), linha("M60,10 h12 l-12,12 h12", ROXO, 3.5),
                              linha("M80,18 h10 l-10,10 h10", ROXO, 3)])
    p["assistir"] = ("Assistir", [ret(8, 18, 84, 58, 6, TINTA), ret(15, 25, 70, 44, 2, AZUL_C, None),
                                  poli([(40, 34), (66, 47), (40, 60)], VERMELHO),
                                  linha("M50,76 v10 M30,88 h40", TINTA, 5)])
    p["estudar"] = ("Estudar", [
        forma("M6,34 q22,-10 44,4 q22,-14 44,-4 v48 q-22,-9 -44,4 q-22,-13 -44,-4 z", BRANCO),
        linha("M50,38 v48"), linha("M14,46 q14,-5 28,2 M14,58 q14,-5 28,2 M14,70 q14,-5 28,2", CINZA, 3),
        poli([(60, 56), (86, 14), (96, 20), (70, 62), (58, 68)], AMARELO), poli([(60, 56), (70, 62), (58, 68)], PELE)])
    p["parar"] = ("Parar", [poli([(30, 6), (70, 6), (94, 30), (94, 70), (70, 94), (30, 94), (6, 70), (6, 30)],
                                 VERMELHO),
                            forma("M36,74 V52 l-8,-10 q2,-6 8,-2 l5,6 V26 q4,-5 8,0 v18 h1 V22 q4,-5 8,0 v22 "
                                  "h1 V27 q4,-5 8,0 v22 q0,18 -6,26 z", BRANCO)])
    # Lugares
    p["casa"] = ("Casa", [ret(20, 46, 60, 44, 0, AMARELO), poli([(8, 50), (50, 12), (92, 50)], VERMELHO),
                          ret(42, 62, 18, 28, 2, MARROM), ret(25, 56, 12, 12, 1, AZUL_C),
                          ret(65, 56, 12, 12, 1, AZUL_C)])
    p["escola"] = ("Escola", [linha("M50,30 V4", TINTA, 3), poli([(50, 4), (70, 10), (50, 17)], VERDE),
                              ret(10, 48, 80, 42, 0, LARANJA), poli([(28, 48), (50, 28), (72, 48)], AMARELO),
                              circ(50, 43, 6, BRANCO), ret(42, 66, 16, 24, 2, MARROM),
                              ret(17, 58, 14, 14, 1, AZUL_C), ret(69, 58, 14, 14, 1, AZUL_C)])
    p["parque"] = ("Parque", [linha("M4,90 h92", VERDE, 6), ret(24, 52, 10, 38, 1, MARROM), circ(29, 32, 24, VERDE),
                              circ(20, 26, 5, VERDE_C, None), circ(82, 18, 12, AMARELO),
                              ret(50, 60, 44, 8, 2, LARANJA), ret(50, 72, 44, 8, 2, LARANJA),
                              linha("M56,80 v10 M88,80 v10 M56,60 v-4 M88,60 v-4", TINTA, 4)])
    p["clinica"] = ("Clínica", [ret(18, 22, 64, 68, 3, BRANCO), ret(10, 90, 80, 4, 1, CINZA),
                                poli([(44, 30), (56, 30), (56, 40), (66, 40), (66, 52), (56, 52), (56, 62),
                                      (44, 62), (44, 52), (34, 52), (34, 40), (44, 40)], VERDE),
                                ret(41, 70, 18, 20, 2, AZUL_C)])
    # Respostas
    p["sim"] = ("Sim", [circ(50, 50, 43, VERDE), linha("M27,52 L43,69 L74,34", BRANCO, 11)])
    p["nao"] = ("Não", [circ(50, 50, 43, VERMELHO), linha("M32,32 L68,68 M68,32 L32,68", BRANCO, 11)])

    def maos_estrela():
        return [estrela(50, 30, 25), forma("M10,56 q10,-4 18,8 l16,8 q8,8 -2,10 l-18,-4 l-4,16 l-14,-6 z", PELE),
                forma("M90,56 q-10,-4 -18,8 l-16,8 q-8,8 2,10 l18,-4 l4,16 l14,-6 z", PELE)]

    p["quero"] = ("Quero", maos_estrela())
    p["nao_quero"] = ("Não quero", maos_estrela() + [linha("M16,12 L84,84", BRANCO, 14),
                                                     linha("M16,12 L84,84", VERMELHO, 8),
                                                     circ(50, 48, 46, None, VERMELHO, 5)])
    polegar = ("M28,46 h10 L50,18 q4,-10 12,-5 q6,6 0,22 l-3,9 h22 q10,2 7,12 q6,6 -1,12 q4,8 -4,11 "
               "q2,10 -9,11 H48 l-10,-6 H28 z")
    p["gosto"] = ("Gosto", [forma(polegar, PELE), ret(12, 44, 18, 42, 3, VERDE), coracao(80, 20, 13)])
    p["nao_gosto"] = ("Não gosto", [
        forma("M28,54 h10 L50,82 q4,10 12,5 q6,-6 0,-22 l-3,-9 h22 q10,-2 7,-12 q6,-6 -1,-12 q4,-8 -4,-11 "
              "q2,-10 -9,-11 H48 l-10,6 H28 z", PELE), ret(12, 14, 18, 42, 3, VERMELHO),
        linha("M70,74 L92,96 M92,74 L70,96", VERMELHO, 7)])
    # Extras para o responsável e para sugestões
    p["com"] = ("Com", [circ(36, 50, 26, None, AZUL, 8), circ(64, 50, 26, None, LARANJA, 8)])
    # Palavras de ligação oferecidas como sugestão
    p["e"] = ("E (juntar)", [circ(50, 50, 43, VERDE), linha("M50,28 v44 M28,50 h44", BRANCO, 11)])
    p["para"] = ("Para", [poli([(8, 38), (54, 38), (54, 18), (92, 50), (54, 82), (54, 62), (8, 62)], LARANJA)])
    p["em"] = ("Em (dentro)", [ret(14, 14, 72, 72, 8, BRANCO, AZUL, 8), circ(50, 50, 17, LARANJA)])
    p["de"] = ("De", [circ(26, 50, 17, AZUL), linha("M48,50 h40 M74,34 l16,16 l-16,16", TINTA, 8)])
    p["estou"] = ("Estou", pessoa(50, 48, 20, PELE_M, CABELO_P, "curto", ROXO)
                  + [poli([(36, 6), (64, 6), (50, 22)], LARANJA)])
    p["preciso"] = ("Preciso", [circ(50, 50, 43, LARANJA), linha("M50,24 v32", BRANCO, 12),
                                circ(50, 74, 7, BRANCO, None)])
    p["vou"] = ("Vou", andando(AZUL) + [linha("M72,24 h22 M84,14 l10,10 l-10,10", LARANJA, 6)])
    p["por_favor"] = ("Por favor", [
        coracao(50, 34, 22),
        forma("M12,64 q10,-6 20,6 l14,10 q6,8 -4,9 l-16,-5 l-6,12 l-12,-8 z", PELE),
        forma("M88,64 q-10,-6 -20,6 l-14,10 q-6,8 4,9 l16,-5 l6,12 l12,-8 z", PELE)])
    p["estrela"] = ("Estrela", [estrela(50, 52, 44)])
    p["coracao"] = ("Coração", [coracao(50, 52, 38)])
    p["bola"] = ("Bola", [circ(50, 50, 42, BRANCO), poli([(50, 32), (67, 45), (61, 65), (39, 65), (33, 45)], TINTA),
                          linha("M50,32 V9 M67,45 L89,37 M61,65 L75,85 M39,65 L25,85 M33,45 L11,37")])
    p["musica"] = ("Música", [linha("M36,74 V18 L80,10 V66", TINTA, 6), elipse(26, 76, 14, 11, ROXO),
                              elipse(70, 68, 14, 11, ROXO), linha("M36,32 L80,24", TINTA, 6)])
    p["livro"] = ("Livro", [ret(18, 12, 64, 76, 5, AZUL), ret(28, 12, 8, 76, 0, AZUL_C), estrela(59, 42, 15)])
    p["animal"] = ("Animal de estimação", [
        poli([(18, 12), (40, 30), (18, 50)], MARROM), poli([(82, 12), (60, 30), (82, 50)], MARROM),
        circ(50, 55, 34, LARANJA), circ(38, 48, 5, TINTA, None), circ(62, 48, 5, TINTA, None),
        elipse(50, 64, 8, 5, TINTA), linha("M50,68 q-8,12 -16,2 M50,68 q8,12 16,2", TINTA, 3)])
    p["roupa"] = ("Roupa", [poli([(32, 14), (42, 14), (50, 22), (58, 14), (68, 14), (94, 32), (82, 50), (72, 42),
                                  (72, 90), (28, 90), (28, 42), (18, 50), (6, 32)], VERDE)])
    p["banho"] = ("Banho", [linha("M16,52 V20 q0,-10 12,-10 q10,0 10,10", CINZA, 5), elipse(38, 24, 9, 5, CINZA_C),
                            gota(34, 32, 4), gota(48, 36, 4), forma(
            "M6,54 h88 v6 q-2,24 -26,24 H32 q-24,0 -26,-24 z", AZUL_C), linha("M24,84 l-4,10 M76,84 l4,10", TINTA, 5)])
    p["carro"] = ("Carro", [forma("M8,70 V52 l14,-4 l12,-20 h32 l16,20 l10,6 v16 z", VERMELHO),
                            poli([(38, 34), (50, 34), (50, 48), (29, 48)], AZUL_C),
                            poli([(56, 34), (64, 34), (75, 48), (56, 48)], AZUL_C),
                            circ(28, 72, 12, TINTA), circ(74, 72, 12, TINTA), circ(28, 72, 4, CINZA_C, None),
                            circ(74, 72, 4, CINZA_C, None)])
    p["pergunta"] = ("Pergunta", [circ(50, 50, 43, AZUL),
                                  linha("M36,38 q0,-17 15,-17 q15,0 15,14 q0,9 -9,14 q-7,4 -7,13", BRANCO, 9),
                                  circ(50, 76, 6, BRANCO, None)])
    # Categorias
    p["cat_pessoas"] = ("Pessoas", pessoa(32, 40, 17, PELE, CABELO, "longo", ROSA)
                        + pessoa(70, 40, 17, PELE_E, CABELO_P, "curto", AZUL))
    p["cat_sentimentos"] = ("Sentimentos", [coracao(50, 52, 40, ROSA), circ(36, 42, 5, TINTA, None),
                                            circ(64, 42, 5, TINTA, None), linha("M34,58 q16,18 32,0", TINTA, 5)])
    p["cat_necessidades"] = ("Necessidades", [gota(28, 10, 20), circ(68, 66, 26, BRANCO),
                                              circ(68, 66, 14, LARANJA), coracao(72, 22, 14)])
    p["cat_acoes"] = ("Ações", andando(LARANJA) + [linha("M6,34 h18 M2,50 h20 M8,66 h14", AZUL, 5)])
    p["cat_lugares"] = ("Lugares", [forma(
        "M50,6 C30,6 18,21 18,38 C18,58 50,94 50,94 C50,94 82,58 82,38 C82,21 70,6 50,6 z", VERMELHO),
                                    circ(50, 37, 13, BRANCO)])
    p["cat_respostas"] = ("Respostas", [forma(
        "M10,14 h80 q4,0 4,4 v48 q0,4 -4,4 H48 L24,90 L28,70 H10 q-4,0 -4,-4 V18 q0,-4 4,-4 z", BRANCO),
                                        linha("M20,44 l10,11 l19,-24", VERDE, 7),
                                        linha("M60,32 l22,22 M82,32 l-22,22", VERMELHO, 7)])
    return p


# ---------------------------------------------------------------- ícones de interface (24x24)

def icones():
    def l(d, w=2.2):
        return forma(d, None, "#000000", w)

    def c(d):
        return forma(d, "#000000", None)

    return {
        "ic_falar": [c("M3,9 h4 l5,-5 v16 l-5,-5 H3 z"), l("M15,8.5 q3,3.5 0,7 M17.5,5.5 q6,6.5 0,13")],
        "ic_parar": [c("M6,6 h12 v12 H6 z")],
        "ic_apagar": [l("M8,5 h12 q1,0 1,1 v12 q0,1 -1,1 H8 L2,12 z M10.5,9 l6,6 M16.5,9 l-6,6")],
        "ic_limpar": [l("M4,7 h16 M9,7 V4 h6 v3 M6,7 l1,13 h10 l1,-13 M10,10.5 v6 M14,10.5 v6", 2)],
        "ic_fechar": [l("M6,6 L18,18 M18,6 L6,18", 3)],
        "ic_voltar": [l("M11,5 L4,12 l7,7 M4.5,12 H20", 2.6)],
        "ic_responsavel": [l("M6,11 h12 v9 H6 z M9,11 V8 q0,-4 3,-4 q3,0 3,4 v3")],
        "ic_subir": [l("M12,19 V5 M6,11 l6,-6 l6,6", 2.6)],
        "ic_descer": [l("M12,5 V19 M6,13 l6,6 l6,-6", 2.6)],
        "ic_editar": [l("M4,20 l1,-5 L16,4 l4,4 L9,19 z M14,6 l4,4", 2)],
        "ic_adicionar": [l("M12,5 v14 M5,12 h14", 3)],
        "ic_confirmar": [l("M4,13 l5,5 L20,6", 3)],
        "ic_sugestao": [c("M12,2 l2.5,6.5 L21,11 l-6.5,2.5 L12,20 l-2.5,-6.5 L3,11 l6.5,-2.5 z")],
        "ic_proxima": [l("M9,5 l7,7 l-7,7", 2.8)],
        "ic_anterior": [l("M15,5 l-7,7 l7,7", 2.8)],
        "ic_foto": [l("M3,7 h4 l2,-3 h6 l2,3 h4 v13 H3 z M12,10 a3.5,3.5 0 1,0 0.01,0 z", 2)],
        "ic_alerta": [l("M12,3 L22,20 H2 z M12,9 v5 M12,16.8 v0.4", 2.2)],
        "ic_info": [l("M12,2.5 a9.5,9.5 0 1,0 0.01,0 z M12,11 v6 M12,7.4 v0.4", 2.2)],
    }


# ---------------------------------------------------------------- escrita

CABECALHO = ('<?xml version="1.0" encoding="utf-8"?>\n'
             '<!-- Gerado por tools/gerar_recursos.py. Desenho original do projeto. -->\n')


def vetor(formas, vp, dp, tint=False, transform=None):
    out = [CABECALHO, '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n',
           '    android:width="%sdp" android:height="%sdp"\n' % (dp, dp),
           '    android:viewportWidth="%s" android:viewportHeight="%s">\n' % (vp, vp)]
    if transform:
        out.append('  <group android:scaleX="%s" android:scaleY="%s" android:translateX="%s" '
                   'android:translateY="%s">\n' % transform)
    for f in formas:
        attrs = ['android:pathData="%s"' % f["d"]]
        if f["fill"]:
            attrs.append('android:fillColor="%s"' % f["fill"])
        if f["stroke"]:
            attrs += ['android:strokeColor="%s"' % f["stroke"], 'android:strokeWidth="%s"' % n(f["w"]),
                      'android:strokeLineCap="round"', 'android:strokeLineJoin="round"']
        out.append("  <path\n      " + "\n      ".join(attrs) + " />\n")
    if transform:
        out.append("  </group>\n")
    out.append("</vector>\n")
    return "".join(out)


def salvar(caminho, texto):
    os.makedirs(os.path.dirname(caminho), exist_ok=True)
    with open(caminho, "w", encoding="utf-8", newline="\n") as fh:
        fh.write(texto)


# ---------------------------------------------------------------- ícone do aplicativo
# Conversão de design/eu-comunico-icone.svg (quadro de 1024 x 1024). Ao trocar o SVG,
# atualize os caminhos abaixo e a cor ic_launcher_background em res/values/colors.xml.

def retangulo(x, y, largura, altura, raio=0):
    if not raio:
        return "M%d,%d h%d v%d h%d z" % (x, y, largura, altura, -largura)
    reto_h, reto_v = largura - 2 * raio, altura - 2 * raio
    canto = "a%d,%d 0 0 1 %%d,%%d" % (raio, raio)
    return " ".join([
        "M%d,%d h%d" % (x + raio, y, reto_h), canto % (raio, raio),
        "v%d" % reto_v, canto % (-raio, raio),
        "h%d" % -reto_h, canto % (-raio, -raio),
        "v%d" % -reto_v, canto % (raio, -raio), "z",
    ])


def circulo_svg(cx, cy, r):
    return "M%d,%d a%d,%d 0 1,0 %d,0 a%d,%d 0 1,0 %d,0 z" % (cx - r, cy, r, r, 2 * r, r, r, -2 * r)


ICONE_FUNDO = "#1A3C8F"
ICONE_CORAL = "#FF6B4A"
ICONE_AMARELO = "#FFC23D"
ICONE_VERDE = "#22B8A0"
ICONE_TRACO = "#14234F"
ICONE_CAUDA = "M262,640 L232,842 Q230,866 252,852 L388,700 L388,640 Z"
ICONE_BALAO = retangulo(172, 262, 680, 440, 150)


def caminho_vetor(d, cor, extra=()):
    attrs = ['android:pathData="%s"' % d, 'android:fillColor="%s"' % cor] + list(extra)
    return "<path\n    " + "\n    ".join(attrs) + " />\n"


def desenho_do_icone():
    partes = [caminho_vetor(ICONE_CAUDA, ICONE_CORAL),
              '<group>\n<clip-path android:pathData="%s" />\n' % ICONE_BALAO]
    for x, largura, cor in ((160, 230, ICONE_CORAL), (418, 188, ICONE_AMARELO), (634, 230, ICONE_VERDE)):
        partes.append(caminho_vetor(retangulo(x, 250, largura, 620), cor))
    partes.append("</group>\n")
    for x in (352, 672):
        partes.append(caminho_vetor(circulo_svg(x, 444, 28), ICONE_TRACO))
    partes.append(caminho_vetor("M404,548 Q512,624 620,548", "#00000000",
                                ('android:strokeColor="%s"' % ICONE_TRACO, 'android:strokeWidth="28"',
                                 'android:strokeLineCap="round"')))
    return "".join(partes)


def vetor_do_icone(conteudo, dp, viewport, grupo=None):
    cabecalho = ('<?xml version="1.0" encoding="utf-8"?>\n'
                 '<!-- Gerado por tools/gerar_recursos.py a partir de design/eu-comunico-icone.svg. -->\n'
                 '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
                 '    android:width="%sdp" android:height="%sdp"\n'
                 '    android:viewportWidth="%s" android:viewportHeight="%s">\n' % (dp, dp, viewport, viewport))
    if grupo:
        conteudo = ('<group android:scaleX="%s" android:scaleY="%s" android:translateX="%s" '
                    'android:translateY="%s">\n%s</group>\n' % (grupo + (conteudo,)))
    return cabecalho + conteudo + "</vector>\n"


def icone_do_app():
    # Ícone adaptativo: o quadro de 1024 ocupa os 72dp visíveis, centrado nos 108dp.
    adaptativo = ("0.0703125", "0.0703125", "18", "18")
    # Ícone temático (uma só cor): olhos e boca são recortes no balão.
    boca = ("M404,534 Q512,610 620,534 a14,14 0 0 1 0,28 "
            "Q512,638 404,562 a14,14 0 0 1 0,-28 z")
    recortes = " ".join([ICONE_BALAO, circulo_svg(352, 444, 28), circulo_svg(672, 444, 28), boca])
    monocromatico = (caminho_vetor(ICONE_CAUDA, "#FFFFFF") +
                     caminho_vetor(recortes, "#FFFFFF", ('android:fillType="evenOdd"',)))
    logo = caminho_vetor(retangulo(0, 0, 1024, 1024, 230), ICONE_FUNDO) + desenho_do_icone()
    return {
        "ic_launcher_foreground": vetor_do_icone(desenho_do_icone(), 108, 108, adaptativo),
        "ic_launcher_monochrome": vetor_do_icone(monocromatico, 108, 108, adaptativo),
        "logo": vetor_do_icone(logo, 160, 1024),
    }


def svg(formas):
    partes = ['<svg viewBox="0 0 100 100" width="140" height="140">']
    for f in formas:
        partes.append('<path d="%s" fill="%s" stroke="%s" stroke-width="%s" stroke-linecap="round" '
                      'stroke-linejoin="round"/>' % (f["d"], f["fill"] or "none", f["stroke"] or "none", f["w"]))
    partes.append("</svg>")
    return "".join(partes)


def gerar_som(caminho):
    """Dois tons curtos e suaves (confirmação de seleção)."""
    os.makedirs(os.path.dirname(caminho), exist_ok=True)
    taxa = 22050
    amostras = []
    for freq, dur in ((660, .06), (880, .09)):
        total = int(taxa * dur)
        for i in range(total):
            env = min(1.0, i / (taxa * .008), (total - i) / (taxa * .03))
            amostras.append(int(9000 * env * math.sin(2 * math.pi * freq * i / taxa)))
    with wave.open(caminho, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(taxa)
        w.writeframes(struct.pack("<%dh" % len(amostras), *amostras))


def main():
    pics = pictogramas()
    for nome, (_, formas) in pics.items():
        salvar(os.path.join(RES, "drawable", "pic_%s.xml" % nome), vetor(formas, 100, 96))
    for nome, formas in icones().items():
        salvar(os.path.join(RES, "drawable", "%s.xml" % nome), vetor(formas, 24, 24))

    for nome, texto in icone_do_app().items():
        salvar(os.path.join(RES, "drawable", "%s.xml" % nome), texto)

    linhas = ["// Gerado por tools/gerar_recursos.py. Não edite manualmente.",
              "package br.com.eucomunico.ui.components", "",
              "import br.com.eucomunico.R", "",
              "data class Pictogram(val key: String, val description: String, val resId: Int)", "",
              "/** Pictogramas próprios incluídos no aplicativo (disponíveis offline). */",
              "object PictogramCatalog {", "    val all: List<Pictogram> = listOf("]
    for nome, (desc, _) in pics.items():
        linhas.append('        Pictogram("%s", "%s", R.drawable.pic_%s),' % (nome, desc, nome))
    linhas += ["    )", "", "    private val byKey = all.associateBy { it.key }", "",
               "    fun find(key: String): Pictogram? = byKey[key]", "}", ""]
    salvar(os.path.join(KOTLIN, "PictogramCatalog.kt"), "\n".join(linhas))

    gerar_som(os.path.join(RES, "raw", "selecao.wav"))

    html = ['<meta charset="utf-8"><body style="font-family:sans-serif;background:#FFF8EE;display:flex;'
            'flex-wrap:wrap;gap:12px">']
    for nome, (desc, formas) in pics.items():
        html.append('<figure style="margin:0;background:#fff;padding:8px;text-align:center">%s'
                    '<figcaption>%s</figcaption></figure>' % (svg(formas), desc))
    salvar(os.path.join(RAIZ, "build", "pictogramas.html"), "".join(html))
    print("%d pictogramas e %d ícones gerados." % (len(pics), len(icones())))


if __name__ == "__main__":
    main()
