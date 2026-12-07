package com.aplicativosmoveis.replica.jogo;

import com.aplicativosmoveis.replica.model.Diferenca;
import com.aplicativosmoveis.replica.model.Dificuldade;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * As regras de uma partida, sem nada de tela: pontuação, sequência de acertos, erros, dicas,
 * relógio e fim de jogo. A tela só avisa o que o jogador fez e pergunta o estado para desenhar.
 *
 * Pontuação:
 *   - cada acerto vale 100 pontos, mais 25 por acerto seguido sem errar, até o teto de 200;
 *   - toque errado não tira pontos: tira segundos do relógio e zera a sequência;
 *   - quem acha as 7 diferenças ganha 10 pontos por segundo que sobrou e 300 se não errou nenhuma vez;
 *   - a dificuldade multiplica todos os pontos (x1, x1,5 ou x2).
 *
 * A partida termina com vitória ao achar a 7ª diferença, ou com derrota quando o relógio zera.
 */
public class Partida {

    public static final int TOTAL_DE_DIFERENCAS = 7;

    public static final int PONTOS_POR_ACERTO = 100;
    public static final int BONUS_POR_SEQUENCIA = 25;
    public static final int TETO_POR_ACERTO = 200;
    public static final int PONTOS_POR_SEGUNDO_RESTANTE = 10;
    public static final int BONUS_SEM_ERROS = 300;
    public static final long CUSTO_DA_DICA_MS = 10_000;

    /** O que aconteceu com um toque na imagem. */
    public enum Toque {
        /** Achou uma diferença nova. */
        ACERTO,
        /** Tocou onde não há diferença. */
        ERRO,
        /** Tocou em uma diferença que já estava marcada: não vale nem pune. */
        REPETIDO,
        /** A partida já tinha acabado. */
        IGNORADO
    }

    private final Dificuldade dificuldade;
    private final List<Diferenca> diferencas;
    private final Set<Integer> encontradas = new LinkedHashSet<>();

    private int pontuacao;
    private int sequencia;
    private int maiorSequencia;
    private int erros;
    private int dicasRestantes;
    private long tempoRestanteMs;
    private long tempoJogadoMs;
    private boolean encerrada;
    private boolean vitoria;

    private Diferenca ultimaEncontrada;
    private int pontosDoUltimoAcerto;
    private int bonusDeTempo;
    private int bonusSemErros;

    /** @param diferencas as diferenças aplicadas à réplica nesta partida */
    public Partida(Dificuldade dificuldade, List<Diferenca> diferencas) {
        this.dificuldade = dificuldade;
        this.diferencas = new ArrayList<>(diferencas);
        this.dicasRestantes = dificuldade.getDicas();
        this.tempoRestanteMs = dificuldade.getTempoSegundos() * 1000L;
    }

    /** O jogador tocou no ponto (x, y), em pixels da imagem. */
    public Toque tocar(float x, float y) {
        if (encerrada) {
            return Toque.IGNORADO;
        }

        // Se dois círculos se sobrepõem, vale a diferença cujo centro está mais perto do toque.
        Diferenca alvo = null;
        float menorDistancia = Float.MAX_VALUE;
        boolean sobreJaEncontrada = false;
        for (Diferenca diferenca : diferencas) {
            if (!diferenca.contem(x, y)) {
                continue;
            }
            if (encontradas.contains(diferenca.getId())) {
                sobreJaEncontrada = true;
                continue;
            }
            float distancia = diferenca.distanciaAoCentro(x, y);
            if (distancia < menorDistancia) {
                menorDistancia = distancia;
                alvo = diferenca;
            }
        }

        if (alvo == null) {
            if (sobreJaEncontrada) {
                return Toque.REPETIDO;
            }
            erros++;
            sequencia = 0;
            descontarTempo(dificuldade.getPenalidadeSegundos() * 1000L);
            return Toque.ERRO;
        }

        encontradas.add(alvo.getId());
        ultimaEncontrada = alvo;
        sequencia++;
        maiorSequencia = Math.max(maiorSequencia, sequencia);

        int pontos = Math.min(TETO_POR_ACERTO, PONTOS_POR_ACERTO + BONUS_POR_SEQUENCIA * (sequencia - 1));
        pontosDoUltimoAcerto = multiplicar(pontos);
        pontuacao += pontosDoUltimoAcerto;

        if (encontradas.size() == diferencas.size()) {
            encerrarComVitoria();
        }
        return Toque.ACERTO;
    }

    /** A dica só existe enquanto há dicas, diferenças por achar e tempo suficiente para pagar por ela. */
    public boolean podeUsarDica() {
        return !encerrada && dicasRestantes > 0 && tempoRestanteMs > CUSTO_DA_DICA_MS;
    }

    /**
     * Gasta uma dica e 10 segundos do relógio.
     *
     * @return a diferença que deve ser mostrada ao jogador, ou null se a dica não está disponível
     */
    public Diferenca usarDica() {
        if (!podeUsarDica()) {
            return null;
        }
        for (Diferenca diferenca : diferencas) {
            if (!encontradas.contains(diferenca.getId())) {
                dicasRestantes--;
                descontarTempo(CUSTO_DA_DICA_MS);
                return diferenca;
            }
        }
        return null;
    }

    /** O relógio andou: a tela chama isto várias vezes por segundo enquanto a partida está em andamento. */
    public void avancarTempo(long milissegundos) {
        if (encerrada || milissegundos <= 0) {
            return;
        }
        tempoJogadoMs += Math.min(milissegundos, tempoRestanteMs);
        descontarTempo(milissegundos);
    }

    private void descontarTempo(long milissegundos) {
        tempoRestanteMs = Math.max(0, tempoRestanteMs - milissegundos);
        if (tempoRestanteMs == 0) {
            encerrada = true;
            vitoria = false;
        }
    }

    private void encerrarComVitoria() {
        // Mesma conta do relógio da tela (arredonda para cima): o bônus vale o tempo que o jogador vê.
        int segundosRestantes = (int) ((tempoRestanteMs + 999) / 1000);
        bonusDeTempo = multiplicar(segundosRestantes * PONTOS_POR_SEGUNDO_RESTANTE);
        bonusSemErros = erros == 0 ? multiplicar(BONUS_SEM_ERROS) : 0;
        pontuacao += bonusDeTempo + bonusSemErros;
        encerrada = true;
        vitoria = true;
    }

    private int multiplicar(int pontos) {
        return (int) Math.round(pontos * dificuldade.getMultiplicador());
    }

    /**
     * Recoloca uma partida em andamento no ponto em que estava, depois que o Android recriou a tela.
     */
    public void restaurar(int pontuacao, int sequencia, int maiorSequencia, int erros, int dicasRestantes,
                          long tempoRestanteMs, long tempoJogadoMs, int[] idsEncontradas) {
        this.pontuacao = pontuacao;
        this.sequencia = sequencia;
        this.maiorSequencia = maiorSequencia;
        this.erros = erros;
        this.dicasRestantes = dicasRestantes;
        this.tempoRestanteMs = tempoRestanteMs;
        this.tempoJogadoMs = tempoJogadoMs;
        encontradas.clear();
        for (int id : idsEncontradas) {
            encontradas.add(id);
        }
    }

    public Dificuldade getDificuldade() {
        return dificuldade;
    }

    public List<Diferenca> getDiferencas() {
        return diferencas;
    }

    public boolean foiEncontrada(Diferenca diferenca) {
        return encontradas.contains(diferenca.getId());
    }

    public int getQuantidadeEncontrada() {
        return encontradas.size();
    }

    public int[] getIdsEncontradas() {
        int[] ids = new int[encontradas.size()];
        int indice = 0;
        for (int id : encontradas) {
            ids[indice++] = id;
        }
        return ids;
    }

    public int getPontuacao() {
        return pontuacao;
    }

    public int getSequencia() {
        return sequencia;
    }

    public int getMaiorSequencia() {
        return maiorSequencia;
    }

    public int getErros() {
        return erros;
    }

    public int getDicasRestantes() {
        return dicasRestantes;
    }

    public long getTempoRestanteMs() {
        return tempoRestanteMs;
    }

    public long getTempoJogadoMs() {
        return tempoJogadoMs;
    }

    /** Duração enviada ao WebService: segundos de jogo, sem contar pausas nem os segundos perdidos em punições. */
    public int getDuracaoSegundos() {
        return (int) Math.round(tempoJogadoMs / 1000.0);
    }

    public boolean isEncerrada() {
        return encerrada;
    }

    public boolean isVitoria() {
        return vitoria;
    }

    /** A diferença achada no último toque que deu ACERTO. */
    public Diferenca getUltimaEncontrada() {
        return ultimaEncontrada;
    }

    public int getPontosDoUltimoAcerto() {
        return pontosDoUltimoAcerto;
    }

    public int getBonusDeTempo() {
        return bonusDeTempo;
    }

    public int getBonusSemErros() {
        return bonusSemErros;
    }
}
