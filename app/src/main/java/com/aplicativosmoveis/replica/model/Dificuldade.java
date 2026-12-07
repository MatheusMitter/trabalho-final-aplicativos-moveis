package com.aplicativosmoveis.replica.model;

import androidx.annotation.StringRes;

import com.aplicativosmoveis.replica.R;

/**
 * Níveis de dificuldade da partida.
 * Cada nível muda o tempo do relógio, o valor dos pontos, o custo de um toque errado,
 * a quantidade de dicas e a chance de cair uma diferença sutil.
 */
public enum Dificuldade {

    //        nome                            tempo  pontos  erro  dicas  peso das diferenças de nível 1, 2 e 3
    VISITANTE(R.string.dificuldade_visitante, 120,   1.0,    3,    3,     new int[]{5, 3, 1}),
    CURADOR(R.string.dificuldade_curador,     90,    1.5,    5,    2,     new int[]{2, 3, 2}),
    PERITO(R.string.dificuldade_perito,       60,    2.0,    8,    1,     new int[]{1, 3, 5});

    private final int nome;
    private final int tempoSegundos;
    private final double multiplicador;
    private final int penalidadeSegundos;
    private final int dicas;
    private final int[] pesoPorNivel;

    Dificuldade(@StringRes int nome, int tempoSegundos, double multiplicador, int penalidadeSegundos,
                int dicas, int[] pesoPorNivel) {
        this.nome = nome;
        this.tempoSegundos = tempoSegundos;
        this.multiplicador = multiplicador;
        this.penalidadeSegundos = penalidadeSegundos;
        this.dicas = dicas;
        this.pesoPorNivel = pesoPorNivel;
    }

    @StringRes
    public int getNome() {
        return nome;
    }

    public int getTempoSegundos() {
        return tempoSegundos;
    }

    public double getMultiplicador() {
        return multiplicador;
    }

    public int getPenalidadeSegundos() {
        return penalidadeSegundos;
    }

    public int getDicas() {
        return dicas;
    }

    /** Quanto maior o peso, maior a chance de uma diferença daquele nível (1 a 3) entrar na partida. */
    public int getPeso(int nivelDaDiferenca) {
        int indice = Math.max(1, Math.min(3, nivelDaDiferenca)) - 1;
        return pesoPorNivel[indice];
    }

    /** Converte o texto guardado nas preferências; qualquer valor desconhecido vira o nível do meio. */
    public static Dificuldade deTexto(String texto) {
        for (Dificuldade dificuldade : values()) {
            if (dificuldade.name().equals(texto)) {
                return dificuldade;
            }
        }
        return CURADOR;
    }
}
