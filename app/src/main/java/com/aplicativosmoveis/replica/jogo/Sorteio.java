package com.aplicativosmoveis.replica.jogo;

import com.aplicativosmoveis.replica.model.Diferenca;
import com.aplicativosmoveis.replica.model.Dificuldade;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Escolhe quais diferenças entram em uma partida.
 * Cada cena tem mais diferenças do que as 7 usadas, então a mesma imagem rende partidas diferentes.
 */
public final class Sorteio {

    private Sorteio() { }

    /**
     * Sorteia sem repetição, dando mais chance às diferenças cujo nível combina com a dificuldade:
     * as fáceis de ver aparecem mais para o Visitante e as sutis aparecem mais para o Perito.
     *
     * Cada candidata recebe uma nota aleatória elevada a (1 / peso); ficam as de maior nota.
     * Com peso maior a nota tende a ficar mais perto de 1, e por isso a candidata é escolhida mais vezes.
     */
    public static List<Diferenca> sortear(List<Diferenca> candidatas, Dificuldade dificuldade,
                                          int quantidade, Random acaso) {
        List<Diferenca> restantes = new ArrayList<>(candidatas);
        List<Double> notas = new ArrayList<>();
        for (Diferenca candidata : restantes) {
            int peso = dificuldade.getPeso(candidata.getNivel());
            notas.add(Math.pow(acaso.nextDouble(), 1.0 / peso));
        }

        List<Diferenca> escolhidas = new ArrayList<>();
        while (escolhidas.size() < quantidade && !restantes.isEmpty()) {
            int melhor = notas.indexOf(Collections.max(notas));
            escolhidas.add(restantes.remove(melhor));
            notas.remove(melhor);
        }
        return escolhidas;
    }
}
