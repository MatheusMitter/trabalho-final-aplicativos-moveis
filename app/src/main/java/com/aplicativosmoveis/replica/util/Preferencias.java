package com.aplicativosmoveis.replica.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.aplicativosmoveis.replica.model.Dificuldade;
import com.aplicativosmoveis.replica.model.Vitoria;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tudo o que o app guarda no aparelho com SharedPreferences:
 * o recorde, o perfil do jogador (apelido e avatar), a dificuldade escolhida, o som, as vitórias
 * jogadas aqui e as partidas que ainda não foram enviadas ao WebService (jogadas sem conexão).
 */
public class Preferencias {

    private static final String ARQUIVO = "replica_preferencias";

    private static final String CHAVE_RECORDE = "recorde";
    private static final String CHAVE_RECORDE_DATA = "recorde_data";
    private static final String CHAVE_RECORDE_DIFICULDADE = "recorde_dificuldade";
    private static final String CHAVE_APELIDO = "apelido";
    private static final String CHAVE_AVATAR_TIPO = "avatar_tipo";
    private static final String CHAVE_AVATAR_INDICE = "avatar_indice";
    private static final String CHAVE_PERFIL_OFERECIDO = "perfil_oferecido";
    private static final String CHAVE_VITORIAS = "vitorias";
    private static final String CHAVE_DIFICULDADE = "dificuldade";
    private static final String CHAVE_SOM = "som_ativo";
    private static final String CHAVE_ULTIMA_CENA = "ultima_cena";
    private static final String CHAVE_PENDENTES = "partidas_pendentes";

    /** Só as vitórias mais novas ficam guardadas, para a lista não crescer sem fim. */
    private static final int MAXIMO_DE_VITORIAS = 200;

    private final SharedPreferences prefs;

    public Preferencias(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(ARQUIVO, Context.MODE_PRIVATE);
    }

    // ----- Recorde -----

    public int getRecorde() {
        return prefs.getInt(CHAVE_RECORDE, 0);
    }

    /** Data do recorde no formato aaaa-mm-dd, ou texto vazio se ainda não há recorde. */
    public String getDataDoRecorde() {
        return prefs.getString(CHAVE_RECORDE_DATA, "");
    }

    public Dificuldade getDificuldadeDoRecorde() {
        return Dificuldade.deTexto(prefs.getString(CHAVE_RECORDE_DIFICULDADE, ""));
    }

    /**
     * Atualiza o recorde somente quando a pontuação é maior que a guardada.
     *
     * @return true se a pontuação virou o novo recorde
     */
    public boolean registrarPontuacao(int pontuacao, String data, Dificuldade dificuldade) {
        if (pontuacao <= getRecorde()) {
            return false;
        }
        prefs.edit()
                .putInt(CHAVE_RECORDE, pontuacao)
                .putString(CHAVE_RECORDE_DATA, data)
                .putString(CHAVE_RECORDE_DIFICULDADE, dificuldade.name())
                .apply();
        return true;
    }

    // ----- Jogador e opções -----

    public String getApelido() {
        return prefs.getString(CHAVE_APELIDO, "");
    }

    public void salvarApelido(String apelido) {
        prefs.edit().putString(CHAVE_APELIDO, apelido).apply();
    }

    /** Avatar.TIPO_PRONTO (um dos avatares do jogo) ou Avatar.TIPO_FOTO (foto do próprio jogador). */
    public int getAvatarTipo() {
        return prefs.getInt(CHAVE_AVATAR_TIPO, Avatar.TIPO_PRONTO);
    }

    /** Qual dos avatares prontos foi escolhido, contando a partir de zero. */
    public int getAvatarIndice() {
        return prefs.getInt(CHAVE_AVATAR_INDICE, 0);
    }

    public void salvarAvatar(int tipo, int indice) {
        prefs.edit().putInt(CHAVE_AVATAR_TIPO, tipo).putInt(CHAVE_AVATAR_INDICE, indice).apply();
    }

    /** true depois que a tela de perfil já foi oferecida uma vez, na primeira abertura do app. */
    public boolean isPerfilOferecido() {
        return prefs.getBoolean(CHAVE_PERFIL_OFERECIDO, false);
    }

    public void marcarPerfilOferecido() {
        prefs.edit().putBoolean(CHAVE_PERFIL_OFERECIDO, true).apply();
    }

    public Dificuldade getDificuldade() {
        return Dificuldade.deTexto(prefs.getString(CHAVE_DIFICULDADE, ""));
    }

    public void salvarDificuldade(Dificuldade dificuldade) {
        prefs.edit().putString(CHAVE_DIFICULDADE, dificuldade.name()).apply();
    }

    public boolean isSomAtivo() {
        return prefs.getBoolean(CHAVE_SOM, true);
    }

    public void salvarSomAtivo(boolean ativo) {
        prefs.edit().putBoolean(CHAVE_SOM, ativo).apply();
    }

    /** Última cena jogada, para a próxima partida não repetir a mesma imagem. */
    public String getUltimaCena() {
        return prefs.getString(CHAVE_ULTIMA_CENA, "");
    }

    public void salvarUltimaCena(String idDaCena) {
        prefs.edit().putString(CHAVE_ULTIMA_CENA, idDaCena).apply();
    }

    // ----- Vitórias jogadas neste aparelho -----

    /** Devolve as vitórias guardadas, da mais antiga para a mais nova. */
    public List<Vitoria> getVitorias() {
        List<Vitoria> vitorias = new ArrayList<>();
        try {
            JSONArray lista = new JSONArray(prefs.getString(CHAVE_VITORIAS, "[]"));
            for (int i = 0; i < lista.length(); i++) {
                JSONObject item = lista.getJSONObject(i);
                vitorias.add(new Vitoria(
                        item.getString("jogador"),
                        item.getString("data"),
                        item.getInt("pontuacao"),
                        item.getInt("duracao"),
                        Dificuldade.deTexto(item.optString("dificuldade"))));
            }
        } catch (JSONException erro) {
            // Conteúdo ilegível: trata como lista vazia em vez de travar o app.
            vitorias.clear();
        }
        return vitorias;
    }

    public void adicionarVitoria(Vitoria nova) {
        List<Vitoria> vitorias = getVitorias();
        vitorias.add(nova);
        int primeira = Math.max(0, vitorias.size() - MAXIMO_DE_VITORIAS);

        JSONArray lista = new JSONArray();
        try {
            for (Vitoria vitoria : vitorias.subList(primeira, vitorias.size())) {
                JSONObject item = new JSONObject();
                item.put("jogador", vitoria.getJogador());
                item.put("data", vitoria.getData());
                item.put("pontuacao", vitoria.getPontuacao());
                item.put("duracao", vitoria.getDuracao());
                item.put("dificuldade", vitoria.getDificuldade().name());
                lista.put(item);
            }
        } catch (JSONException erro) {
            return;
        }
        prefs.edit().putString(CHAVE_VITORIAS, lista.toString()).apply();
    }

    // ----- Partidas aguardando envio ao WebService -----

    /** Devolve as partidas ainda não confirmadas pelo servidor: chave local -> JSON do POST. */
    public Map<String, String> getPendentes() {
        Map<String, String> pendentes = new LinkedHashMap<>();
        try {
            JSONArray lista = new JSONArray(prefs.getString(CHAVE_PENDENTES, "[]"));
            for (int i = 0; i < lista.length(); i++) {
                JSONObject item = lista.getJSONObject(i);
                pendentes.put(item.getString("chave"), item.getString("corpo"));
            }
        } catch (JSONException erro) {
            // Conteúdo ilegível: trata como fila vazia em vez de travar o app.
            pendentes.clear();
        }
        return pendentes;
    }

    public void adicionarPendente(String chave, String corpoJson) {
        Map<String, String> pendentes = getPendentes();
        pendentes.put(chave, corpoJson);
        gravarPendentes(pendentes);
    }

    public void removerPendente(String chave) {
        Map<String, String> pendentes = getPendentes();
        pendentes.remove(chave);
        gravarPendentes(pendentes);
    }

    private void gravarPendentes(Map<String, String> pendentes) {
        JSONArray lista = new JSONArray();
        try {
            for (Map.Entry<String, String> item : pendentes.entrySet()) {
                JSONObject registro = new JSONObject();
                registro.put("chave", item.getKey());
                registro.put("corpo", item.getValue());
                lista.put(registro);
            }
        } catch (JSONException erro) {
            return;
        }
        prefs.edit().putString(CHAVE_PENDENTES, lista.toString()).apply();
    }
}
