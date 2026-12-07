package com.aplicativosmoveis.replica.util;

import com.aplicativosmoveis.replica.model.Jogada;
import com.aplicativosmoveis.replica.model.Vitoria;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Ordenação das partidas por pontuação.
 * O WebService só devolve as partidas da mais recente para a mais antiga, então o "Top 10" e o
 * destaque das três maiores pontuações são calculados aqui, sobre os dados que vieram do servidor.
 */
public final class Ranking {

    public static final int TAMANHO_DO_PODIO = 3;

    /** Maior pontuação primeiro. No empate vence a partida mais curta e, depois, a registrada antes. */
    public static final Comparator<Jogada> POR_PONTUACAO = (primeira, segunda) -> {
        if (primeira.getPontuacao() != segunda.getPontuacao()) {
            return Integer.compare(segunda.getPontuacao(), primeira.getPontuacao());
        }
        if (primeira.getDuracao() != segunda.getDuracao()) {
            return Integer.compare(primeira.getDuracao(), segunda.getDuracao());
        }
        return Integer.compare(primeira.getId(), segunda.getId());
    };

    private Ranking() { }

    /** Devolve as melhores pontuações da lista, já em ordem, sem alterar a lista recebida. */
    public static List<Jogada> melhores(List<Jogada> jogadas, int quantidade) {
        List<Jogada> ordenadas = new ArrayList<>(jogadas);
        Collections.sort(ordenadas, POR_PONTUACAO);
        return new ArrayList<>(ordenadas.subList(0, Math.min(quantidade, ordenadas.size())));
    }

    /**
     * Descobre quais partidas da lista exibida têm as três maiores pontuações.
     *
     * @return para cada posição da lista: 1, 2 ou 3 (lugar no pódio) ou 0 (fora do pódio)
     */
    public static int[] podio(List<Jogada> exibidas) {
        int[] lugares = new int[exibidas.size()];
        List<Jogada> melhores = melhores(exibidas, TAMANHO_DO_PODIO);
        for (int lugar = 0; lugar < melhores.size(); lugar++) {
            // indexOf compara a referência do objeto, então duas partidas iguais não se confundem.
            lugares[exibidas.indexOf(melhores.get(lugar))] = lugar + 1;
        }
        return lugares;
    }

    // ----- Por jogador -----

    /** Dois apelidos são do mesmo jogador quando só mudam as maiúsculas ou os espaços nas pontas. */
    public static boolean mesmoJogador(String apelido, String outroApelido) {
        return apelido != null && outroApelido != null
                && !apelido.trim().isEmpty()
                && apelido.trim().equalsIgnoreCase(outroApelido.trim());
    }

    /** Separa as partidas de um jogador, mantendo a ordem em que elas estavam na lista. */
    public static List<Jogada> doJogador(List<Jogada> jogadas, String apelido) {
        List<Jogada> dele = new ArrayList<>();
        for (Jogada jogada : jogadas) {
            if (mesmoJogador(jogada.getJogador(), apelido)) {
                dele.add(jogada);
            }
        }
        return dele;
    }

    /**
     * Classificação dos jogadores: a melhor partida de cada um, da maior pontuação para a menor.
     * É por ela que a tela inicial mostra "Posição #3 de 12".
     */
    public static List<Jogada> classificacao(List<Jogada> jogadas) {
        Map<String, Jogada> melhorDeCadaUm = new LinkedHashMap<>();
        for (Jogada jogada : jogadas) {
            String chave = jogada.getJogador().trim().toLowerCase(Locale.ROOT);
            Jogada melhor = melhorDeCadaUm.get(chave);
            if (melhor == null || POR_PONTUACAO.compare(jogada, melhor) < 0) {
                melhorDeCadaUm.put(chave, jogada);
            }
        }
        List<Jogada> classificacao = new ArrayList<>(melhorDeCadaUm.values());
        Collections.sort(classificacao, POR_PONTUACAO);
        return classificacao;
    }

    /** Posição do jogador na classificação (1 é o primeiro), ou 0 se ele ainda não tem partida. */
    public static int posicaoDoJogador(List<Jogada> jogadas, String apelido) {
        List<Jogada> classificacao = classificacao(jogadas);
        for (int i = 0; i < classificacao.size(); i++) {
            if (mesmoJogador(classificacao.get(i).getJogador(), apelido)) {
                return i + 1;
            }
        }
        return 0;
    }

    /**
     * As vitórias mais rápidas de um jogador, da mais curta para a mais longa.
     * No empate de tempo vem primeiro a de maior pontuação.
     */
    public static List<Vitoria> maisRapidas(List<Vitoria> vitorias, String apelido, int quantidade) {
        List<Vitoria> dele = new ArrayList<>();
        for (Vitoria vitoria : vitorias) {
            if (mesmoJogador(vitoria.getJogador(), apelido)) {
                dele.add(vitoria);
            }
        }
        Collections.sort(dele, (primeira, segunda) -> {
            if (primeira.getDuracao() != segunda.getDuracao()) {
                return Integer.compare(primeira.getDuracao(), segunda.getDuracao());
            }
            return Integer.compare(segunda.getPontuacao(), primeira.getPontuacao());
        });
        return new ArrayList<>(dele.subList(0, Math.min(quantidade, dele.size())));
    }
}
