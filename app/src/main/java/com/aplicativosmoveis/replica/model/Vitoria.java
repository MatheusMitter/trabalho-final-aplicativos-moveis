package com.aplicativosmoveis.replica.model;

/**
 * Uma partida vencida neste aparelho (as sete diferenças achadas antes de o relógio zerar).
 *
 * O WebService não informa se a partida foi vencida nem em que nível, então as vitórias são
 * anotadas também no aparelho. É delas que sai a lista "Vitórias mais rápidas" do jogador.
 */
public class Vitoria {

    private final String jogador;
    private final String data;
    private final int pontuacao;
    private final int duracao;
    private final Dificuldade dificuldade;

    public Vitoria(String jogador, String data, int pontuacao, int duracao, Dificuldade dificuldade) {
        this.jogador = jogador;
        this.data = data;
        this.pontuacao = pontuacao;
        this.duracao = duracao;
        this.dificuldade = dificuldade;
    }

    public String getJogador() {
        return jogador;
    }

    /** Data no formato aaaa-mm-dd. */
    public String getData() {
        return data;
    }

    public int getPontuacao() {
        return pontuacao;
    }

    /** Duração da partida em segundos. */
    public int getDuracao() {
        return duracao;
    }

    public Dificuldade getDificuldade() {
        return dificuldade;
    }
}
