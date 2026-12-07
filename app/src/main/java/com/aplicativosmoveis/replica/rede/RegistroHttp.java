package com.aplicativosmoveis.replica.rede;

import android.util.Log;

import com.aplicativosmoveis.replica.model.ChamadaHttp;

import java.util.ArrayList;
import java.util.List;

/**
 * Guarda as últimas requisições feitas pelo app, para que as chamadas HTTP e os JSON
 * enviados e recebidos possam ser conferidos de dois jeitos:
 * na tela "Chamadas HTTP" do próprio app e no Logcat, filtrando pela tag ReplicaHTTP.
 */
public final class RegistroHttp {

    public static final String TAG = "ReplicaHTTP";

    private static final int LIMITE = 40;
    private static final List<ChamadaHttp> CHAMADAS = new ArrayList<>();

    private RegistroHttp() { }

    /** Chamado pela thread de rede; por isso os métodos são synchronized. */
    public static synchronized void registrar(ChamadaHttp chamada) {
        CHAMADAS.add(0, chamada);
        if (CHAMADAS.size() > LIMITE) {
            CHAMADAS.remove(CHAMADAS.size() - 1);
        }

        String resultado = chamada.getErro() != null ? "sem resposta" : "HTTP " + chamada.getCodigo();
        Log.d(TAG, chamada.getMetodo() + " " + chamada.getEndereco()
                + " -> " + resultado + " em " + chamada.getDuracaoMs() + " ms");
        if (chamada.getCorpoEnviado() != null) {
            escreverNoLog("JSON enviado: ", chamada.getCorpoEnviado());
        }
        if (chamada.getErro() != null) {
            escreverNoLog("Falha: ", chamada.getErro());
        } else {
            escreverNoLog("JSON recebido: ", chamada.getCorpoRecebido());
        }
    }

    /** O Logcat corta linhas muito longas, então um texto grande é escrito em pedaços. */
    private static void escreverNoLog(String rotulo, String texto) {
        final int pedaco = 3000;
        for (int inicio = 0; inicio < texto.length(); inicio += pedaco) {
            String parte = texto.substring(inicio, Math.min(texto.length(), inicio + pedaco));
            Log.d(TAG, (inicio == 0 ? rotulo : "(continuação) ") + parte);
        }
        if (texto.isEmpty()) {
            Log.d(TAG, rotulo + "(vazio)");
        }
    }

    /** Devolve uma cópia, da chamada mais recente para a mais antiga. */
    public static synchronized List<ChamadaHttp> listar() {
        return new ArrayList<>(CHAMADAS);
    }

    public static synchronized void limpar() {
        CHAMADAS.clear();
    }
}
