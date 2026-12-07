package com.aplicativosmoveis.replica.adapter;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.aplicativosmoveis.replica.R;
import com.aplicativosmoveis.replica.databinding.ItemPartidaRecenteBinding;
import com.aplicativosmoveis.replica.model.Jogada;
import com.aplicativosmoveis.replica.util.Formatador;
import com.aplicativosmoveis.replica.util.Ranking;

import java.util.ArrayList;
import java.util.List;

/**
 * Liga as últimas partidas do jogador à faixa horizontal da tela inicial.
 * A de maior pontuação entre as exibidas ganha o contorno e o número dourados.
 */
public class PartidaRecenteAdapter extends RecyclerView.Adapter<PartidaRecenteAdapter.PartidaViewHolder> {

    private final List<Jogada> partidas = new ArrayList<>();
    private int[] podio = new int[0];
    private String hoje = "";

    // A consulta devolve uma lista nova de cada vez, então todos os cartões mudam juntos.
    @SuppressLint("NotifyDataSetChanged")
    public void mostrar(List<Jogada> novasPartidas) {
        partidas.clear();
        partidas.addAll(novasPartidas);
        podio = Ranking.podio(partidas);
        hoje = Formatador.dataDeHoje();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PartidaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        return new PartidaViewHolder(ItemPartidaRecenteBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull PartidaViewHolder holder, int position) {
        holder.mostrar(partidas.get(position), podio[position] == 1, hoje);
    }

    @Override
    public int getItemCount() {
        return partidas.size();
    }

    /** Um cartão da faixa: quando foi a partida, a pontuação e a duração. */
    public static class PartidaViewHolder extends RecyclerView.ViewHolder {

        private final ItemPartidaRecenteBinding binding;

        PartidaViewHolder(ItemPartidaRecenteBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void mostrar(Jogada partida, boolean melhorDaFaixa, String hoje) {
            Context context = itemView.getContext();
            String dias = Formatador.diaRelativo(partida.getData(), hoje);
            binding.textQuando.setText(dias.isEmpty() ? Formatador.dataBrasileira(partida.getData()) : dias);
            binding.textPontuacao.setText(Formatador.pontos(partida.getPontuacao()));
            binding.textDuracao.setText(Formatador.duracao(partida.getDuracao()));

            // Os cartões são reaproveitados, então o destaque é ligado ou desligado a cada uso.
            float densidade = context.getResources().getDisplayMetrics().density;
            binding.cardPartida.setStrokeColor(ContextCompat.getColor(context,
                    melhorDaFaixa ? R.color.ouro : R.color.contorno));
            binding.cardPartida.setStrokeWidth(Math.round((melhorDaFaixa ? 2f : 1f) * densidade));
            binding.cardPartida.setCardBackgroundColor(ContextCompat.getColor(context,
                    melhorDaFaixa ? R.color.ouro_fundo : R.color.superficie));
            binding.textPontuacao.setTextColor(ContextCompat.getColor(context,
                    melhorDaFaixa ? R.color.ouro : R.color.texto));
            binding.textQuando.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    melhorDaFaixa ? R.drawable.ic_coroa_pequena : 0, 0, 0, 0);
            binding.textQuando.setTextColor(ContextCompat.getColor(context,
                    melhorDaFaixa ? R.color.ouro : R.color.texto_suave));
        }
    }
}
