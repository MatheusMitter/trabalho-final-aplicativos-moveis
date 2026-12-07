package com.aplicativosmoveis.replica.rede;

import android.content.Context;

import com.aplicativosmoveis.replica.model.ChamadaHttp;
import com.aplicativosmoveis.replica.util.Preferencias;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Garante que uma partida finalizada chegue ao WebService mesmo quando não há conexão na hora.
 *
 * Toda partida entra primeiro em uma fila guardada no aparelho e só sai dela quando o servidor
 * confirma o cadastro. Se o envio falhar, a partida continua na fila e é reenviada na próxima
 * vez que a tela inicial ou o histórico forem abertos. O jogo em si nunca depende da rede.
 */
public final class FilaDeEnvio {

    /** O servidor confirmou o cadastro. */
    public static final int REGISTRADA = 1;
    /** Não houve resposta (sem internet, servidor fora do ar): a partida continua na fila. */
    public static final int NA_FILA = 2;
    /** O servidor respondeu recusando os dados; reenviar o mesmo JSON não adiantaria. */
    public static final int RECUSADA = 3;

    /** Avisa a tela sobre o destino de uma partida. Sempre chamado na thread principal. */
    public interface AoEnviar {
        /**
         * @param situacao     REGISTRADA, NA_FILA ou RECUSADA
         * @param idNoServidor número do registro criado, quando REGISTRADA
         * @param motivo       explicação da falha, quando não foi registrada
         */
        void aoEnviar(int situacao, int idNoServidor, String motivo);
    }

    // Partidas com envio em andamento, para a mesma partida não ser enviada duas vezes.
    private static final Set<String> EM_ENVIO = new HashSet<>();

    private FilaDeEnvio() { }

    /** Guarda a partida na fila e tenta enviá-la agora. */
    public static void registrar(Context context, String corpoJson, AoEnviar aoEnviar) {
        Preferencias preferencias = new Preferencias(context);
        String chave = UUID.randomUUID().toString();
        preferencias.adicionarPendente(chave, corpoJson);
        enviar(preferencias, chave, corpoJson, aoEnviar);
    }

    /** Tenta de novo tudo o que ficou na fila. O aviso é chamado uma vez para cada partida tentada. */
    public static void reenviarPendentes(Context context, AoEnviar aoEnviar) {
        Preferencias preferencias = new Preferencias(context);
        for (Map.Entry<String, String> pendente : preferencias.getPendentes().entrySet()) {
            if (!EM_ENVIO.contains(pendente.getKey())) {
                enviar(preferencias, pendente.getKey(), pendente.getValue(), aoEnviar);
            }
        }
    }

    public static int contarPendentes(Context context) {
        return new Preferencias(context).getPendentes().size();
    }

    private static void enviar(Preferencias preferencias, String chave, String corpoJson, AoEnviar aoEnviar) {
        EM_ENVIO.add(chave);
        ServicoDeJogadas.registrar(corpoJson, chamada -> {
            EM_ENVIO.remove(chave);

            int situacao = classificar(chamada);
            if (situacao != NA_FILA) {
                preferencias.removerPendente(chave);
            }
            if (aoEnviar != null) {
                aoEnviar.aoEnviar(situacao,
                        situacao == REGISTRADA ? ServicoDeJogadas.lerIdCadastrado(chamada) : 0,
                        situacao == REGISTRADA ? null : ServicoDeJogadas.lerMensagemDeErro(chamada));
            }
        });
    }

    private static int classificar(ChamadaHttp chamada) {
        if (chamada.deuCerto()) {
            return REGISTRADA;
        }
        // HTTP 4xx é erro nos dados enviados. Sem resposta ou erro 5xx é problema passageiro.
        boolean recusada = chamada.getCodigo() >= 400 && chamada.getCodigo() < 500;
        return recusada ? RECUSADA : NA_FILA;
    }
}
