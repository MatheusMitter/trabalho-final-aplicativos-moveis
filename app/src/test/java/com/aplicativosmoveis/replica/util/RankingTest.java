package com.aplicativosmoveis.replica.util;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.aplicativosmoveis.replica.model.Dificuldade;
import com.aplicativosmoveis.replica.model.Jogada;
import com.aplicativosmoveis.replica.model.Vitoria;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Confere a ordenação do Top 10, o destaque das três maiores pontuações e as contas por jogador. */
public class RankingTest {

    private static Jogada jogada(int id, int pontuacao, int duracao) {
        return new Jogada(id, "jogador" + id, "replica-7erros", "2026-12-05", pontuacao, duracao);
    }

    @Test
    public void melhoresOrdenaDaMaiorParaAMenorPontuacao() {
        List<Jogada> jogadas = Arrays.asList(jogada(1, 300, 50), jogada(2, 900, 50), jogada(3, 600, 50));

        List<Jogada> melhores = Ranking.melhores(jogadas, 10);

        assertEquals(2, melhores.get(0).getId());
        assertEquals(3, melhores.get(1).getId());
        assertEquals(1, melhores.get(2).getId());
    }

    @Test
    public void noEmpateVenceAPartidaMaisCurtaEDepoisARegistradaAntes() {
        List<Jogada> jogadas = Arrays.asList(jogada(5, 500, 70), jogada(9, 500, 40), jogada(2, 500, 70));

        List<Jogada> melhores = Ranking.melhores(jogadas, 10);

        assertEquals(9, melhores.get(0).getId());
        assertEquals(2, melhores.get(1).getId());
        assertEquals(5, melhores.get(2).getId());
    }

    @Test
    public void melhoresLimitaAQuantidadeENaoMexeNaListaRecebida() {
        List<Jogada> jogadas = new ArrayList<>();
        for (int id = 1; id <= 25; id++) {
            jogadas.add(jogada(id, id * 10, 60));
        }

        List<Jogada> melhores = Ranking.melhores(jogadas, 10);

        assertEquals(10, melhores.size());
        assertEquals(250, melhores.get(0).getPontuacao());
        assertEquals(160, melhores.get(9).getPontuacao());
        assertEquals(25, jogadas.size());
        assertEquals(1, jogadas.get(0).getId());
    }

    @Test
    public void podioMarcaAsTresMaioresPontuacoesNaOrdemEmQueAListaEstaExibida() {
        // Lista por data (como na aba de recentes): as maiores pontuações estão espalhadas.
        List<Jogada> exibidas = Arrays.asList(
                jogada(10, 200, 60), jogada(9, 950, 60), jogada(8, 100, 60),
                jogada(7, 700, 60), jogada(6, 800, 60));

        int[] podio = Ranking.podio(exibidas);

        assertArrayEquals(new int[]{0, 1, 0, 3, 2}, podio);
    }

    @Test
    public void podioComMenosDeTresPartidasMarcaSoAsQueExistem() {
        List<Jogada> exibidas = Arrays.asList(jogada(1, 100, 60), jogada(2, 400, 60));

        assertArrayEquals(new int[]{2, 1}, Ranking.podio(exibidas));
    }

    @Test
    public void podioDeListaVaziaEVazio() {
        assertEquals(0, Ranking.podio(new ArrayList<>()).length);
    }

    // ----- Por jogador -----

    private static Jogada jogadaDe(String jogador, int id, int pontuacao, int duracao) {
        return new Jogada(id, jogador, "replica-7erros", "2026-12-05", pontuacao, duracao);
    }

    /** Quatro jogadores; "Lupa" aparece com grafias diferentes e tem três partidas. */
    private static List<Jogada> variosJogadores() {
        return Arrays.asList(
                jogadaDe("Lupa", 9, 400, 60),
                jogadaDe("Verniz", 8, 900, 50),
                jogadaDe("lupa", 7, 1200, 70),
                jogadaDe("Sépia", 6, 1200, 40),
                jogadaDe(" LUPA ", 5, 100, 30),
                jogadaDe("Croqui", 4, 300, 80));
    }

    @Test
    public void mesmoJogadorIgnoraMaiusculasEEspacosNasPontas() {
        assertTrue(Ranking.mesmoJogador("Lupa", " lupa "));
        assertFalse(Ranking.mesmoJogador("Lupa", "Lupa 2"));
        assertFalse(Ranking.mesmoJogador("", ""));
        assertFalse(Ranking.mesmoJogador(null, "Lupa"));
    }

    @Test
    public void doJogadorSeparaAsPartidasDeleNaOrdemEmQueVieram() {
        List<Jogada> dele = Ranking.doJogador(variosJogadores(), "Lupa");

        assertEquals(3, dele.size());
        assertEquals(9, dele.get(0).getId());
        assertEquals(7, dele.get(1).getId());
        assertEquals(5, dele.get(2).getId());
    }

    @Test
    public void doJogadorSemApelidoNaoDevolveNada() {
        assertEquals(0, Ranking.doJogador(variosJogadores(), "").size());
    }

    @Test
    public void classificacaoUsaAMelhorPartidaDeCadaJogador() {
        List<Jogada> classificacao = Ranking.classificacao(variosJogadores());

        // Sépia e Lupa empatam em 1.200 pontos; Sépia fez em menos tempo e fica na frente.
        assertEquals(4, classificacao.size());
        assertEquals(6, classificacao.get(0).getId());
        assertEquals(7, classificacao.get(1).getId());
        assertEquals(8, classificacao.get(2).getId());
        assertEquals(4, classificacao.get(3).getId());
    }

    @Test
    public void posicaoDoJogadorContaAPartirDeUm() {
        List<Jogada> jogadas = variosJogadores();

        assertEquals(1, Ranking.posicaoDoJogador(jogadas, "Sépia"));
        assertEquals(2, Ranking.posicaoDoJogador(jogadas, "LUPA"));
        assertEquals(4, Ranking.posicaoDoJogador(jogadas, "croqui"));
    }

    @Test
    public void posicaoDeQuemNaoJogouEZero() {
        assertEquals(0, Ranking.posicaoDoJogador(variosJogadores(), "Ateliê"));
        assertEquals(0, Ranking.posicaoDoJogador(new ArrayList<>(), "Lupa"));
    }

    @Test
    public void maisRapidasOrdenaAsVitoriasDoJogadorPeloTempo() {
        List<Vitoria> vitorias = Arrays.asList(
                new Vitoria("Lupa", "2026-12-01", 1500, 70, Dificuldade.CURADOR),
                new Vitoria("Verniz", "2026-12-02", 2500, 20, Dificuldade.PERITO),
                new Vitoria("lupa", "2026-12-03", 1800, 45, Dificuldade.PERITO),
                new Vitoria("Lupa", "2026-12-04", 2000, 45, Dificuldade.PERITO),
                new Vitoria("Lupa", "2026-12-05", 1100, 90, Dificuldade.VISITANTE));

        List<Vitoria> rapidas = Ranking.maisRapidas(vitorias, "Lupa", 3);

        // Só as de Lupa; no empate de 45 s vem primeiro a de maior pontuação.
        assertEquals(3, rapidas.size());
        assertEquals(2000, rapidas.get(0).getPontuacao());
        assertEquals(1800, rapidas.get(1).getPontuacao());
        assertEquals(70, rapidas.get(2).getDuracao());
    }

    @Test
    public void maisRapidasDeQuemNuncaVenceuEVazia() {
        assertEquals(0, Ranking.maisRapidas(new ArrayList<>(), "Lupa", 3).size());
    }
}
