package com.aplicativosmoveis.replica.rede;

import android.net.Uri;

import com.aplicativosmoveis.replica.model.ChamadaHttp;
import com.aplicativosmoveis.replica.model.Jogada;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * As operações do WebService de partidas usadas pelo jogo.
 *
 *   POST .../jogadas.php                         registra uma partida (corpo em JSON)
 *   GET  .../jogadas.php?grupo=...&limite=10     lista as partidas, da mais recente para a mais antiga
 *   GET  .../jogadas.php?grupo=...&jogador=...   lista só as partidas de um jogador
 *
 * O campo "grupo" separa as partidas deste jogo das partidas dos outros trabalhos
 * que usam o mesmo servidor.
 */
public final class ServicoDeJogadas {

    public static final String ENDERECO = "https://ferdinandizdoom.com/trabalho_final/api/jogadas.php";
    public static final String GRUPO = "replica-7erros";

    public static final int QUANTIDADE_EXIBIDA = 10;

    /** O serviço não ordena por pontuação e aceita no máximo 500 registros por consulta. */
    private static final int LIMITE_DO_SERVICO = 500;

    private ServicoDeJogadas() { }

    // ----- POST: registrar -----

    /** Monta o JSON de uma partida finalizada, com os nomes de campo que o servidor espera. */
    public static String montarCorpo(String jogador, String data, int pontuacao, int duracaoSegundos,
                                     boolean novoRecorde) {
        try {
            JSONObject corpo = new JSONObject();
            corpo.put("jogador", jogador);
            corpo.put("grupo", GRUPO);
            corpo.put("data", data);
            corpo.put("pontuacao", pontuacao);
            corpo.put("duracao", duracaoSegundos);
            // O servidor ainda não guarda este campo; ele vai no JSON porque o enunciado pede
            // que a indicação de novo recorde seja enviada.
            corpo.put("novo_recorde", novoRecorde);
            return corpo.toString();
        } catch (JSONException erro) {
            // Só aconteceria com número inválido (NaN), o que não existe aqui.
            throw new IllegalStateException(erro);
        }
    }

    public static void registrar(String corpoJson, ClienteHttp.AoConcluir aoConcluir) {
        ClienteHttp.post(ENDERECO, corpoJson, aoConcluir);
    }

    /** Lê o "id" devolvido pelo servidor depois de cadastrar; 0 se a resposta não trouxer. */
    public static int lerIdCadastrado(ChamadaHttp chamada) {
        try {
            return new JSONObject(chamada.getCorpoRecebido()).optInt("id", 0);
        } catch (JSONException | NullPointerException erro) {
            return 0;
        }
    }

    // ----- GET: consultar -----

    /** As 10 partidas mais recentes deste jogo; o próprio servidor ordena e limita. */
    public static void consultarRecentes(ClienteHttp.AoConcluir aoConcluir) {
        ClienteHttp.get(enderecoDaConsulta(QUANTIDADE_EXIBIDA, null), aoConcluir);
    }

    /** Todas as partidas deste jogo que o serviço entrega de uma vez; o Top 10 é separado no app. */
    public static void consultarParaRanking(ClienteHttp.AoConcluir aoConcluir) {
        ClienteHttp.get(enderecoDaConsulta(LIMITE_DO_SERVICO, null), aoConcluir);
    }

    /** As partidas de um jogador neste jogo, da mais recente para a mais antiga. */
    public static void consultarDoJogador(String apelido, ClienteHttp.AoConcluir aoConcluir) {
        ClienteHttp.get(enderecoDaConsulta(LIMITE_DO_SERVICO, apelido), aoConcluir);
    }

    /** @param jogador apelido para o filtro "jogador" do serviço, ou null para listar o grupo inteiro */
    private static String enderecoDaConsulta(int limite, String jogador) {
        Uri.Builder endereco = Uri.parse(ENDERECO).buildUpon()
                .appendQueryParameter("grupo", GRUPO);
        if (jogador != null) {
            endereco.appendQueryParameter("jogador", jogador);
        }
        return endereco.appendQueryParameter("limite", String.valueOf(limite))
                .build()
                .toString();
    }

    /**
     * Converte a resposta do GET em objetos Jogada.
     * Formato: {"sucesso":true,"jogadas":[{"id":1,"jogador":"...","grupo":"...","data":"2026-12-05","pontuacao":150,"duracao":60}]}
     *
     * @throws JSONException se a resposta não for o JSON esperado ou vier com "sucesso": false
     */
    public static List<Jogada> lerJogadas(ChamadaHttp chamada) throws JSONException {
        JSONObject resposta = new JSONObject(chamada.getCorpoRecebido());
        if (!resposta.optBoolean("sucesso", false)) {
            throw new JSONException(lerMensagemDeErro(chamada));
        }
        JSONArray itens = resposta.getJSONArray("jogadas");
        List<Jogada> jogadas = new ArrayList<>();
        for (int i = 0; i < itens.length(); i++) {
            JSONObject item = itens.getJSONObject(i);
            jogadas.add(new Jogada(
                    item.optInt("id"),
                    item.optString("jogador"),
                    item.optString("grupo"),
                    item.optString("data"),
                    item.optInt("pontuacao"),
                    item.optInt("duracao")));
        }
        return jogadas;
    }

    /**
     * Explica por que a chamada falhou, do jeito mais específico possível:
     * o texto de "erro" que o servidor mandou, o código HTTP ou o motivo de não ter havido resposta.
     */
    public static String lerMensagemDeErro(ChamadaHttp chamada) {
        if (chamada.getErro() != null) {
            return chamada.getErro();
        }
        try {
            String mensagem = new JSONObject(chamada.getCorpoRecebido()).optString("erro", "");
            if (!mensagem.isEmpty()) {
                return "HTTP " + chamada.getCodigo() + ": " + mensagem;
            }
        } catch (JSONException | NullPointerException erro) {
            // A resposta não é JSON; cai no texto genérico abaixo.
        }
        return "HTTP " + chamada.getCodigo();
    }
}
