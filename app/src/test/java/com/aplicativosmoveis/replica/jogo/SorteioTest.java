package com.aplicativosmoveis.replica.jogo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.aplicativosmoveis.replica.model.Diferenca;
import com.aplicativosmoveis.replica.model.Dificuldade;

import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Confere o sorteio das diferenças que entram em cada partida. */
public class SorteioTest {

    /** Doze candidatas: quatro de cada nível (1 = fácil, 3 = sutil). */
    private static List<Diferenca> dozeCandidatas() {
        List<Diferenca> candidatas = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            int nivel = i % 3 + 1;
            candidatas.add(new Diferenca(i + 1, "diferença " + (i + 1), nivel, "cena/dif.webp",
                    0, 0, 100 * i, 100, 60));
        }
        return candidatas;
    }

    @Test
    public void sorteiaAQuantidadePedidaSemRepetir() {
        List<Diferenca> sorteadas = Sorteio.sortear(dozeCandidatas(), Dificuldade.CURADOR, 7, new Random(1));

        Set<Integer> ids = new HashSet<>();
        for (Diferenca diferenca : sorteadas) {
            ids.add(diferenca.getId());
        }
        assertEquals(7, sorteadas.size());
        assertEquals(7, ids.size());
    }

    @Test
    public void comPoucasCandidatasDevolveTodas() {
        List<Diferenca> candidatas = dozeCandidatas().subList(0, 5);

        List<Diferenca> sorteadas = Sorteio.sortear(candidatas, Dificuldade.CURADOR, 7, new Random(1));

        assertEquals(5, sorteadas.size());
    }

    @Test
    public void naoAlteraAListaDeCandidatas() {
        List<Diferenca> candidatas = dozeCandidatas();

        Sorteio.sortear(candidatas, Dificuldade.PERITO, 7, new Random(1));

        assertEquals(12, candidatas.size());
    }

    @Test
    public void partidasDiferentesRecebemConjuntosDiferentes() {
        Set<String> conjuntos = new HashSet<>();
        Random acaso = new Random(7);
        for (int partida = 0; partida < 30; partida++) {
            Set<Integer> ids = new HashSet<>();
            for (Diferenca diferenca : Sorteio.sortear(dozeCandidatas(), Dificuldade.CURADOR, 7, acaso)) {
                ids.add(diferenca.getId());
            }
            conjuntos.add(ids.toString());
        }
        assertTrue("O sorteio deveria variar de uma partida para outra", conjuntos.size() > 10);
    }

    @Test
    public void visitanteRecebeMaisDiferencasFaceisEPeritoMaisSutis() {
        int faceisDoVisitante = contarPorNivel(Dificuldade.VISITANTE, 1);
        int sutisDoVisitante = contarPorNivel(Dificuldade.VISITANTE, 3);
        int faceisDoPerito = contarPorNivel(Dificuldade.PERITO, 1);
        int sutisDoPerito = contarPorNivel(Dificuldade.PERITO, 3);

        assertTrue(faceisDoVisitante > sutisDoVisitante);
        assertTrue(sutisDoPerito > faceisDoPerito);
    }

    /** Soma, em 500 sorteios, quantas diferenças do nível pedido foram escolhidas. */
    private static int contarPorNivel(Dificuldade dificuldade, int nivel) {
        Random acaso = new Random(42);
        int total = 0;
        for (int sorteio = 0; sorteio < 500; sorteio++) {
            for (Diferenca diferenca : Sorteio.sortear(dozeCandidatas(), dificuldade, 7, acaso)) {
                if (diferenca.getNivel() == nivel) {
                    total++;
                }
            }
        }
        return total;
    }
}
