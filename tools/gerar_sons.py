#!/usr/bin/env python3
"""Gera os efeitos sonoros do jogo por síntese, sem usar gravações de terceiros.

Cada som é uma ou mais notas de timbre parecido com o de um sino pequeno: a nota fundamental,
alguns harmônicos mais fracos e um volume que cai rápido. Os arquivos saem em WAV mono de 16 bits.

Saída: app/src/main/res/raw/som_acerto.wav, som_erro.wav, som_dica.wav, som_vitoria.wav, som_derrota.wav
Requisitos: Python 3 com numpy.
Uso: python3 tools/gerar_sons.py
"""

import wave
from pathlib import Path

import numpy as np

TAXA = 44100
PASTA = Path(__file__).resolve().parent.parent / "app" / "src" / "main" / "res" / "raw"

# Frequências das notas usadas, em hertz.
NOTAS = {
    "F4": 349.23, "A4": 440.00, "C5": 523.25, "E5": 659.25, "G5": 783.99,
    "A5": 880.00, "C6": 1046.50, "E6": 1318.51, "G6": 1567.98,
}


def sino(frequencia, duracao, queda=6.0, brilho=0.35):
    """Uma nota: fundamental mais dois harmônicos, com ataque curto e queda exponencial."""
    t = np.arange(int(TAXA * duracao)) / TAXA
    onda = np.sin(2 * np.pi * frequencia * t)
    onda += brilho * np.sin(2 * np.pi * frequencia * 2.0 * t) * np.exp(-t * queda * 1.6)
    onda += brilho * 0.5 * np.sin(2 * np.pi * frequencia * 3.01 * t) * np.exp(-t * queda * 2.4)
    envelope = np.exp(-t * queda)
    ataque = np.minimum(1.0, t / 0.004)      # 4 ms de subida, para não estalar
    return onda * envelope * ataque


def misturar(duracao_total, partes):
    """Soma várias notas, cada uma começando em um instante (em segundos)."""
    saida = np.zeros(int(TAXA * duracao_total))
    for inicio, nota in partes:
        primeiro = int(TAXA * inicio)
        trecho = nota[: len(saida) - primeiro]
        saida[primeiro: primeiro + len(trecho)] += trecho
    return saida


def baque(duracao=0.28):
    """Som grave e curto para o toque errado: a frequência desce enquanto o volume some."""
    t = np.arange(int(TAXA * duracao)) / TAXA
    frequencia = 190 - 80 * (t / duracao)
    fase = 2 * np.pi * np.cumsum(frequencia) / TAXA
    onda = np.sin(fase) + 0.3 * np.sin(2 * fase)
    return onda * np.exp(-t * 16) * np.minimum(1.0, t / 0.003)


def salvar(nome, onda, volume=0.5):
    """Normaliza, aplica um fim suave e grava o WAV."""
    onda = onda / np.max(np.abs(onda)) * volume
    final = int(TAXA * 0.02)
    onda[-final:] *= np.linspace(1.0, 0.0, final)
    amostras = (onda * 32767).astype("<i2")
    destino = PASTA / f"{nome}.wav"
    with wave.open(str(destino), "wb") as arquivo:
        arquivo.setnchannels(1)
        arquivo.setsampwidth(2)
        arquivo.setframerate(TAXA)
        arquivo.writeframes(amostras.tobytes())
    print(f"{destino.name}: {len(onda) / TAXA:.2f} s, {destino.stat().st_size // 1024} KB")


def main():
    PASTA.mkdir(parents=True, exist_ok=True)

    # Acerto: duas notas rápidas subindo.
    salvar("som_acerto", misturar(0.55, [
        (0.00, sino(NOTAS["E6"], 0.30, queda=11)),
        (0.08, sino(NOTAS["G6"], 0.45, queda=9)),
    ]))

    # Erro: um baque grave e seco.
    salvar("som_erro", baque(), volume=0.6)

    # Dica: uma nota só, mais longa e com um leve eco.
    salvar("som_dica", misturar(0.9, [
        (0.00, sino(NOTAS["A5"], 0.8, queda=5)),
        (0.16, 0.35 * sino(NOTAS["A5"], 0.7, queda=6)),
    ]), volume=0.42)

    # Vitória: acorde de dó maior tocado nota por nota, subindo.
    salvar("som_vitoria", misturar(1.7, [
        (0.00, sino(NOTAS["C5"], 1.2, queda=3.2)),
        (0.11, sino(NOTAS["E5"], 1.2, queda=3.2)),
        (0.22, sino(NOTAS["G5"], 1.2, queda=3.2)),
        (0.33, sino(NOTAS["C6"], 1.3, queda=2.6)),
        (0.50, 0.6 * sino(NOTAS["E6"], 1.1, queda=3.0)),
    ]))

    # Tempo esgotado: duas notas descendo, mais lentas.
    salvar("som_derrota", misturar(1.2, [
        (0.00, sino(NOTAS["A4"], 0.7, queda=4.5, brilho=0.2)),
        (0.24, sino(NOTAS["F4"], 0.95, queda=3.6, brilho=0.2)),
    ]), volume=0.45)


if __name__ == "__main__":
    main()
