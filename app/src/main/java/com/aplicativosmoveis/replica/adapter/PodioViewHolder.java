package com.aplicativosmoveis.replica.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.RecyclerView;

import com.aplicativosmoveis.replica.R;
import com.aplicativosmoveis.replica.databinding.ColunaPodioBinding;
import com.aplicativosmoveis.replica.databinding.ItemPodioBinding;
import com.aplicativosmoveis.replica.model.Jogada;
import com.aplicativosmoveis.replica.util.Avatar;
import com.aplicativosmoveis.replica.util.Formatador;
import com.aplicativosmoveis.replica.util.Metal;
import com.aplicativosmoveis.replica.util.Ranking;

import java.util.List;

/**
 * O pódio no alto do Top 10: o 1º lugar no meio e mais alto, o 2º à esquerda e o 3º à direita.
 * Cada lugar mostra o avatar, o jogador, a pontuação, a data e a duração da partida.
 */
public class PodioViewHolder extends RecyclerView.ViewHolder {

    // Tamanho do avatar e altura do degrau de cada lugar, em dp: o 1º é o maior.
    private static final int[] AVATAR_DP = {84, 66, 60};
    private static final int[] DEGRAU_DP = {96, 68, 50};

    private final ItemPodioBinding binding;

    public PodioViewHolder(ItemPodioBinding binding) {
        super(binding.getRoot());
        this.binding = binding;
    }

    /** @param melhores as partidas do pódio, da maior pontuação para a menor (de uma a três) */
    public void mostrar(List<Jogada> melhores, String apelidoDoJogador) {
        ColunaPodioBinding[] colunas = {binding.colunaPrimeiro, binding.colunaSegundo, binding.colunaTerceiro};
        for (int i = 0; i < colunas.length; i++) {
            if (i < melhores.size()) {
                colunas[i].getRoot().setVisibility(View.VISIBLE);
                preencher(colunas[i], melhores.get(i), i + 1, apelidoDoJogador);
            } else {
                // Com menos de três partidas o lugar fica vazio, mas continua ocupando o espaço dele.
                colunas[i].getRoot().setVisibility(View.INVISIBLE);
            }
        }
    }

    private void preencher(ColunaPodioBinding coluna, Jogada jogada, int lugar, String apelidoDoJogador) {
        Context context = itemView.getContext();
        float densidade = context.getResources().getDisplayMetrics().density;
        int metal = ContextCompat.getColor(context, Metal.cor(lugar));
        boolean doJogador = Ranking.mesmoJogador(jogada.getJogador(), apelidoDoJogador);

        coluna.imageCoroa.setVisibility(lugar == 1 ? View.VISIBLE : View.INVISIBLE);

        int ladoDoAvatar = Math.round(AVATAR_DP[lugar - 1] * densidade);
        ViewGroup.LayoutParams medidaDoAvatar = coluna.imageAvatar.getLayoutParams();
        medidaDoAvatar.width = ladoDoAvatar;
        medidaDoAvatar.height = ladoDoAvatar;
        coluna.imageAvatar.setLayoutParams(medidaDoAvatar);
        coluna.imageAvatar.setBackgroundTintList(ColorStateList.valueOf(metal));
        coluna.imageAvatar.setImageDrawable(doJogador
                ? Avatar.doJogador(context)
                : Avatar.deOutroJogador(context, jogada.getJogador()));

        coluna.textNome.setText(jogada.getJogador());
        coluna.textNome.setTextColor(doJogador ? metal : ContextCompat.getColor(context, R.color.texto));
        coluna.textPontuacao.setText(Formatador.pontos(jogada.getPontuacao()));
        coluna.textPontuacao.setTextColor(metal);
        coluna.textPontuacao.setTextSize(lugar == 1 ? 30 : 24);
        coluna.textDetalhe.setText(context.getString(R.string.podio_detalhe,
                Formatador.dataBrasileira(jogada.getData()), Formatador.duracao(jogada.getDuracao())));

        // Degrau: um bloco na cor do metal que clareia para baixo, com o número do lugar.
        GradientDrawable degrau = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{ColorUtils.setAlphaComponent(metal, 120), ColorUtils.setAlphaComponent(metal, 18)});
        float canto = 14 * densidade;
        degrau.setCornerRadii(new float[]{canto, canto, canto, canto, 0, 0, 0, 0});
        coluna.textDegrau.setBackground(degrau);
        coluna.textDegrau.setText(String.valueOf(lugar));
        coluna.textDegrau.setTextColor(metal);
        ViewGroup.LayoutParams medidaDoDegrau = coluna.textDegrau.getLayoutParams();
        medidaDoDegrau.height = Math.round(DEGRAU_DP[lugar - 1] * densidade);
        coluna.textDegrau.setLayoutParams(medidaDoDegrau);
    }
}
