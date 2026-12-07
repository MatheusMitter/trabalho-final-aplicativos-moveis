package com.aplicativosmoveis.replica.model;

import java.util.List;

/** Uma imagem do jogo com todas as diferenças que podem ser aplicadas a ela. */
public class Cena {

    private final String id;
    private final String titulo;
    private final String base;
    private final List<Diferenca> diferencas;

    public Cena(String id, String titulo, String base, List<Diferenca> diferencas) {
        this.id = id;
        this.titulo = titulo;
        this.base = base;
        this.diferencas = diferencas;
    }

    public String getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    /** Caminho, dentro de assets/cenas, da imagem original. */
    public String getBase() {
        return base;
    }

    public List<Diferenca> getDiferencas() {
        return diferencas;
    }

    public Diferenca buscarDiferenca(int idDaDiferenca) {
        for (Diferenca diferenca : diferencas) {
            if (diferenca.getId() == idDaDiferenca) {
                return diferenca;
            }
        }
        return null;
    }
}
