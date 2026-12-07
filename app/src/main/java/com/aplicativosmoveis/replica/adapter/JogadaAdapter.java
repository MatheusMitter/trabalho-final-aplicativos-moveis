package com.aplicativosmoveis.replica.adapter;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.aplicativosmoveis.replica.databinding.ItemJogadaBinding;
import com.aplicativosmoveis.replica.databinding.ItemPodioBinding;
import com.aplicativosmoveis.replica.model.Jogada;
import com.aplicativosmoveis.replica.util.Formatador;
import com.aplicativosmoveis.replica.util.Ranking;

import java.util.ArrayList;
import java.util.List;

/**
 * Liga a lista de partidas vinda do WebService ao RecyclerView do Histórico de Jogadas.
 *
 * A lista aparece de dois jeitos:
 *  - em ordem de data (abas "Recentes" e "Minhas"): uma linha por partida, e as três maiores
 *    pontuações entre as exibidas ganham a medalha e as cores de ouro, prata e bronze;
 *  - em ordem de pontuação (aba "Top 10"): as três primeiras sobem em um pódio, que é o primeiro
 *    item da lista, e as demais vêm em linhas numeradas a partir do 4º lugar.
 */
public class JogadaAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TIPO_LINHA = 0;
    private static final int TIPO_PODIO = 1;

    private final List<Jogada> jogadas = new ArrayList<>();
    private int[] podio = new int[0];
    private String apelidoDoJogador = "";
    private boolean emOrdemDePontuacao;
    private String hoje = "";

    /**
     * Troca a lista inteira pelo resultado de uma nova consulta.
     *
     * @param emOrdemDePontuacao true no Top 10; false nas listas que estão em ordem de data
     */
    // A consulta devolve uma lista nova de cada vez, então todas as linhas mudam juntas.
    @SuppressLint("NotifyDataSetChanged")
    public void mostrar(List<Jogada> novasJogadas, String apelidoDoJogador, boolean emOrdemDePontuacao) {
        jogadas.clear();
        jogadas.addAll(novasJogadas);
        podio = Ranking.podio(jogadas);
        this.apelidoDoJogador = apelidoDoJogador == null ? "" : apelidoDoJogador;
        this.emOrdemDePontuacao = emOrdemDePontuacao;
        hoje = Formatador.dataDeHoje();
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return emOrdemDePontuacao && position == 0 ? TIPO_PODIO : TIPO_LINHA;
    }

    @Override
    public int getItemCount() {
        if (!emOrdemDePontuacao || jogadas.isEmpty()) {
            return jogadas.size();
        }
        // O pódio ocupa um item e mostra até três partidas; as outras ficam uma por linha.
        return 1 + Math.max(0, jogadas.size() - Ranking.TAMANHO_DO_PODIO);
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TIPO_PODIO) {
            return new PodioViewHolder(ItemPodioBinding.inflate(inflater, parent, false));
        }
        return new JogadaViewHolder(ItemJogadaBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof PodioViewHolder) {
            int quantidade = Math.min(Ranking.TAMANHO_DO_PODIO, jogadas.size());
            ((PodioViewHolder) holder).mostrar(jogadas.subList(0, quantidade), apelidoDoJogador);
            return;
        }
        JogadaViewHolder linha = (JogadaViewHolder) holder;
        if (emOrdemDePontuacao) {
            // Depois do pódio (item 0) vêm o 4º lugar, o 5º e assim por diante.
            int indice = position - 1 + Ranking.TAMANHO_DO_PODIO;
            Jogada jogada = jogadas.get(indice);
            linha.mostrar(jogada, indice + 1, 0, doJogador(jogada), hoje);
        } else {
            Jogada jogada = jogadas.get(position);
            linha.mostrar(jogada, 0, podio[position], doJogador(jogada), hoje);
        }
    }

    /** true quando a partida foi registrada com o apelido usado neste aparelho. */
    private boolean doJogador(Jogada jogada) {
        return Ranking.mesmoJogador(jogada.getJogador(), apelidoDoJogador);
    }
}
