package com.aplicativosmoveis.replica.model;

/** Uma partida registrada no WebService, com os mesmos campos que o servidor devolve no GET. */
public class Jogada {

    private final int id;
    private final String jogador;
    private final String grupo;
    private final String data;
    private final int pontuacao;
    private final int duracao;

    public Jogada(int id, String jogador, String grupo, String data, int pontuacao, int duracao) {
        this.id = id;
        this.jogador = jogador;
        this.grupo = grupo;
        this.data = data;
        this.pontuacao = pontuacao;
        this.duracao = duracao;
    }

    public int getId() {
        return id;
    }

    public String getJogador() {
        return jogador;
    }

    public String getGrupo() {
        return grupo;
    }

    /** Data no formato do servidor: aaaa-mm-dd. */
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
}
