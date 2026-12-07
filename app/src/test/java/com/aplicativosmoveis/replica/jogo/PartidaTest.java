package com.aplicativosmoveis.replica.jogo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.aplicativosmoveis.replica.model.Diferenca;
import com.aplicativosmoveis.replica.model.Dificuldade;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/** Confere as regras da partida: pontos, sequência, erros, dicas, relógio e fim de jogo. */
public class PartidaTest {

    /** Ponto da imagem onde não existe nenhuma diferença. */
    private static final float X_VAZIO = 1150;
    private static final float Y_VAZIO = 850;

    /** Sete diferenças em fila, bem separadas: centros em x = 100, 250, 400... e y = 200, raio 60. */
    private static List<Diferenca> seteDiferencas() {
        List<Diferenca> diferencas = new ArrayList<>();
        for (int i = 0; i < Partida.TOTAL_DE_DIFERENCAS; i++) {
            int centroX = 100 + 150 * i;
            diferencas.add(new Diferenca(i + 1, "diferença " + (i + 1), 2, "cena/dif.webp",
                    centroX - 30, 170, centroX, 200, 60));
        }
        return diferencas;
    }

    private static Partida.Toque acertar(Partida partida, int indice) {
        return partida.tocar(100 + 150 * indice, 200);
    }

    @Test
    public void acertoValeCemPontosNoNivelVisitante() {
        Partida partida = new Partida(Dificuldade.VISITANTE, seteDiferencas());

        assertEquals(Partida.Toque.ACERTO, acertar(partida, 0));

        assertEquals(100, partida.getPontuacao());
        assertEquals(100, partida.getPontosDoUltimoAcerto());
        assertEquals(1, partida.getQuantidadeEncontrada());
        assertEquals(1, partida.getUltimaEncontrada().getId());
    }

    @Test
    public void acertosSeguidosValemMaisAteOTeto() {
        Partida partida = new Partida(Dificuldade.VISITANTE, seteDiferencas());
        int[] esperado = {100, 125, 150, 175, 200, 200};

        for (int i = 0; i < esperado.length; i++) {
            acertar(partida, i);
            assertEquals(esperado[i], partida.getPontosDoUltimoAcerto());
        }
        assertEquals(6, partida.getSequencia());
    }

    @Test
    public void dificuldadeMultiplicaOsPontos() {
        Partida curador = new Partida(Dificuldade.CURADOR, seteDiferencas());
        Partida perito = new Partida(Dificuldade.PERITO, seteDiferencas());

        acertar(curador, 0);
        acertar(perito, 0);

        assertEquals(150, curador.getPontuacao());
        assertEquals(200, perito.getPontuacao());
    }

    @Test
    public void toqueErradoTiraTempoZeraASequenciaENaoTiraPontos() {
        Partida partida = new Partida(Dificuldade.CURADOR, seteDiferencas());
        acertar(partida, 0);
        acertar(partida, 1);
        int pontosAntes = partida.getPontuacao();
        long tempoAntes = partida.getTempoRestanteMs();

        assertEquals(Partida.Toque.ERRO, partida.tocar(X_VAZIO, Y_VAZIO));

        assertEquals(pontosAntes, partida.getPontuacao());
        assertEquals(0, partida.getSequencia());
        assertEquals(2, partida.getMaiorSequencia());
        assertEquals(1, partida.getErros());
        assertEquals(tempoAntes - 5_000, partida.getTempoRestanteMs());
    }

    @Test
    public void depoisDeUmErroOProximoAcertoVoltaAValerOValorBase() {
        Partida partida = new Partida(Dificuldade.VISITANTE, seteDiferencas());
        acertar(partida, 0);
        acertar(partida, 1);
        partida.tocar(X_VAZIO, Y_VAZIO);

        acertar(partida, 2);

        assertEquals(100, partida.getPontosDoUltimoAcerto());
    }

    @Test
    public void tocarEmDiferencaJaEncontradaNaoValeNemPune() {
        Partida partida = new Partida(Dificuldade.VISITANTE, seteDiferencas());
        acertar(partida, 0);
        long tempoAntes = partida.getTempoRestanteMs();

        assertEquals(Partida.Toque.REPETIDO, acertar(partida, 0));

        assertEquals(100, partida.getPontuacao());
        assertEquals(0, partida.getErros());
        assertEquals(1, partida.getSequencia());
        assertEquals(tempoAntes, partida.getTempoRestanteMs());
    }

    @Test
    public void toqueNaBordaDoCirculoValeEForaDeleNao() {
        Partida partida = new Partida(Dificuldade.VISITANTE, seteDiferencas());

        assertEquals(Partida.Toque.ERRO, partida.tocar(100, 200 + 61));
        assertEquals(Partida.Toque.ACERTO, partida.tocar(100, 200 + 60));
    }

    @Test
    public void acharAsSeteDiferencasEncerraComVitoriaEBonus() {
        Partida partida = new Partida(Dificuldade.VISITANTE, seteDiferencas());
        partida.avancarTempo(30_500);   // sobram 89,5 s: o relógio mostra 1:30 e o bônus conta 90 s

        for (int i = 0; i < 7; i++) {
            acertar(partida, i);
        }

        assertTrue(partida.isEncerrada());
        assertTrue(partida.isVitoria());
        assertEquals(900, partida.getBonusDeTempo());
        assertEquals(300, partida.getBonusSemErros());
        // 100 + 125 + 150 + 175 + 200 + 200 + 200 = 1150 pelos acertos
        assertEquals(1150 + 900 + 300, partida.getPontuacao());
    }

    @Test
    public void vitoriaComErroNaoGanhaOBonusSemErros() {
        Partida partida = new Partida(Dificuldade.VISITANTE, seteDiferencas());
        partida.tocar(X_VAZIO, Y_VAZIO);

        for (int i = 0; i < 7; i++) {
            acertar(partida, i);
        }

        assertTrue(partida.isVitoria());
        assertEquals(0, partida.getBonusSemErros());
        // 120 s menos 3 s do erro = 117 s restantes
        assertEquals(1170, partida.getBonusDeTempo());
    }

    @Test
    public void bonusTambemSaoMultiplicadosPelaDificuldade() {
        Partida partida = new Partida(Dificuldade.PERITO, seteDiferencas());
        partida.avancarTempo(20_000);   // sobram 40 s

        for (int i = 0; i < 7; i++) {
            acertar(partida, i);
        }

        assertEquals(800, partida.getBonusDeTempo());
        assertEquals(600, partida.getBonusSemErros());
        assertEquals(2300 + 800 + 600, partida.getPontuacao());
    }

    @Test
    public void relogioZeradoEncerraSemVitoriaEIgnoraNovosToques() {
        Partida partida = new Partida(Dificuldade.PERITO, seteDiferencas());
        acertar(partida, 0);

        partida.avancarTempo(60_000);

        assertTrue(partida.isEncerrada());
        assertFalse(partida.isVitoria());
        assertEquals(0, partida.getTempoRestanteMs());
        assertEquals(Partida.Toque.IGNORADO, acertar(partida, 1));
        assertEquals(200, partida.getPontuacao());
        assertEquals(0, partida.getBonusDeTempo());
    }

    @Test
    public void erroQueConsomeOUltimoTempoEncerraAPartida() {
        Partida partida = new Partida(Dificuldade.PERITO, seteDiferencas());
        partida.avancarTempo(55_000);   // sobram 5 s; o erro do Perito custa 8 s

        partida.tocar(X_VAZIO, Y_VAZIO);

        assertTrue(partida.isEncerrada());
        assertFalse(partida.isVitoria());
    }

    @Test
    public void dicaGastaDezSegundosEApontaUmaDiferencaAindaNaoEncontrada() {
        Partida partida = new Partida(Dificuldade.CURADOR, seteDiferencas());
        acertar(partida, 0);
        long tempoAntes = partida.getTempoRestanteMs();

        Diferenca dica = partida.usarDica();

        assertNotNull(dica);
        assertFalse(partida.foiEncontrada(dica));
        assertEquals(1, partida.getDicasRestantes());
        assertEquals(tempoAntes - Partida.CUSTO_DA_DICA_MS, partida.getTempoRestanteMs());
        assertEquals(1, partida.getSequencia());
    }

    @Test
    public void dicaAcabaQuandoAsDicasDoNivelSaoUsadas() {
        Partida partida = new Partida(Dificuldade.PERITO, seteDiferencas());

        assertNotNull(partida.usarDica());

        assertFalse(partida.podeUsarDica());
        assertNull(partida.usarDica());
    }

    @Test
    public void dicaNaoPodeSerUsadaQuandoFaltaTempoParaPagarPorEla() {
        Partida partida = new Partida(Dificuldade.VISITANTE, seteDiferencas());
        partida.avancarTempo(111_000);   // sobram 9 s, menos que os 10 s da dica

        assertFalse(partida.podeUsarDica());
        assertNull(partida.usarDica());
        assertEquals(3, partida.getDicasRestantes());
        assertFalse(partida.isEncerrada());
    }

    @Test
    public void duracaoContaSoOTempoJogadoSemOsSegundosPerdidosEmPunicoes() {
        Partida partida = new Partida(Dificuldade.CURADOR, seteDiferencas());

        partida.avancarTempo(12_400);
        partida.tocar(X_VAZIO, Y_VAZIO);
        partida.usarDica();
        partida.avancarTempo(8_000);

        assertEquals(20, partida.getDuracaoSegundos());
        assertEquals(90_000 - 12_400 - 5_000 - 10_000 - 8_000, partida.getTempoRestanteMs());
    }

    @Test
    public void restaurarRecolocaAPartidaNoPontoEmQueEstava() {
        Partida partida = new Partida(Dificuldade.CURADOR, seteDiferencas());

        partida.restaurar(450, 2, 3, 1, 1, 42_000, 30_000, new int[]{1, 2, 5});

        assertEquals(450, partida.getPontuacao());
        assertEquals(3, partida.getQuantidadeEncontrada());
        assertEquals(42_000, partida.getTempoRestanteMs());
        assertEquals(30, partida.getDuracaoSegundos());
        assertEquals(Partida.Toque.REPETIDO, acertar(partida, 0));
        // Terceiro acerto seguido: (100 + 25 * 2) x 1,5 = 225
        assertEquals(Partida.Toque.ACERTO, acertar(partida, 2));
        assertEquals(225, partida.getPontosDoUltimoAcerto());
    }
}
