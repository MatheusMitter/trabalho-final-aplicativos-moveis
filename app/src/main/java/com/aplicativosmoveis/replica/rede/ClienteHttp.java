package com.aplicativosmoveis.replica.rede;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import com.aplicativosmoveis.replica.model.ChamadaHttp;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Faz as requisições HTTP do app com HttpURLConnection.
 *
 * O Android não deixa acessar a rede na thread da tela, então cada requisição roda em uma thread
 * de apoio e o resultado é entregue de volta na thread principal, pronto para atualizar a tela.
 * O resultado é sempre um objeto ChamadaHttp, com o que foi enviado e o que foi recebido,
 * tenha a chamada dado certo ou não.
 */
public final class ClienteHttp {

    /** Quem pede a requisição recebe o resultado por aqui, já na thread principal. */
    public interface AoConcluir {
        void aoConcluir(ChamadaHttp chamada);
    }

    private static final int TEMPO_LIMITE_MS = 10_000;

    // Uma única thread de apoio: as requisições saem uma de cada vez, na ordem em que foram pedidas.
    private static final ExecutorService FILA = Executors.newSingleThreadExecutor();
    private static final Handler THREAD_PRINCIPAL = new Handler(Looper.getMainLooper());

    private ClienteHttp() { }

    /** Consulta: os filtros já vêm escritos no endereço. */
    public static void get(String endereco, AoConcluir aoConcluir) {
        FILA.execute(() -> entregar(executar("GET", endereco, null), aoConcluir));
    }

    /** Envio: o corpo é um texto JSON. */
    public static void post(String endereco, String corpoJson, AoConcluir aoConcluir) {
        FILA.execute(() -> entregar(executar("POST", endereco, corpoJson), aoConcluir));
    }

    private static void entregar(ChamadaHttp chamada, AoConcluir aoConcluir) {
        RegistroHttp.registrar(chamada);
        THREAD_PRINCIPAL.post(() -> aoConcluir.aoConcluir(chamada));
    }

    /** Abre a conexão, envia o corpo (se houver) e lê a resposta. Nunca lança exceção: a falha vai no resultado. */
    private static ChamadaHttp executar(String metodo, String endereco, String corpoJson) {
        long horario = System.currentTimeMillis();
        long inicio = SystemClock.elapsedRealtime();
        int codigo = 0;
        String recebido = null;
        String erro = null;
        HttpURLConnection conexao = null;
        try {
            conexao = (HttpURLConnection) new URL(endereco).openConnection();
            conexao.setRequestMethod(metodo);
            conexao.setConnectTimeout(TEMPO_LIMITE_MS);
            conexao.setReadTimeout(TEMPO_LIMITE_MS);
            conexao.setRequestProperty("Accept", "application/json");

            if (corpoJson != null) {
                byte[] bytes = corpoJson.getBytes(StandardCharsets.UTF_8);
                conexao.setDoOutput(true);
                conexao.setRequestProperty("Content-Type", "application/json");
                conexao.setFixedLengthStreamingMode(bytes.length);
                try (OutputStream saida = conexao.getOutputStream()) {
                    saida.write(bytes);
                }
            }

            codigo = conexao.getResponseCode();
            // Em respostas de erro (4xx e 5xx) o texto vem pelo getErrorStream.
            boolean sucesso = codigo >= 200 && codigo < 300;
            recebido = lerTudo(sucesso ? conexao.getInputStream() : conexao.getErrorStream());
        } catch (IOException falha) {
            // Sem internet, servidor fora do ar ou tempo esgotado: não existe resposta.
            erro = falha.getClass().getSimpleName()
                    + (falha.getMessage() == null ? "" : ": " + falha.getMessage());
        } finally {
            if (conexao != null) {
                conexao.disconnect();
            }
        }
        long duracao = SystemClock.elapsedRealtime() - inicio;
        return new ChamadaHttp(metodo, endereco, corpoJson, codigo, recebido, erro, duracao, horario);
    }

    private static String lerTudo(InputStream entrada) throws IOException {
        if (entrada == null) {
            return "";
        }
        try (InputStream fluxo = entrada; ByteArrayOutputStream acumulado = new ByteArrayOutputStream()) {
            byte[] bloco = new byte[4096];
            int lidos;
            while ((lidos = fluxo.read(bloco)) != -1) {
                acumulado.write(bloco, 0, lidos);
            }
            return new String(acumulado.toByteArray(), StandardCharsets.UTF_8).trim();
        }
    }
}
