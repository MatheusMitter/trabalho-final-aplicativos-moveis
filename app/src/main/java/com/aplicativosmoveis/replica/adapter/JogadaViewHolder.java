package com.aplicativosmoveis.replica.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.View;

import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.aplicativosmoveis.replica.R;
import com.aplicativosmoveis.replica.databinding.ItemJogadaBinding;
import com.aplicativosmoveis.replica.model.Jogada;
import com.aplicativosmoveis.replica.util.Avatar;
import com.aplicativosmoveis.replica.util.Formatador;
import com.aplicativosmoveis.replica.util.Metal;

/** Uma linha do Histórico de Jogadas: avatar, jogador, data, duração e pontuação. */
public class JogadaViewHolder extends RecyclerView.ViewHolder {

    private final ItemJogadaBinding binding;

    public JogadaViewHolder(ItemJogadaBinding binding) {
        super(binding.getRoot());
        this.binding = binding;
    }

    /**
     * @param colocacao    número mostrado antes do avatar (linhas do Top 10); 0 esconde o número
     * @param lugarNoPodio 1, 2 ou 3 se a partida tem uma das três maiores pontuações da lista; 0 se não
     * @param doJogador    true quando a partida foi registrada com o apelido usado neste aparelho
     * @param hoje         data de hoje (aaaa-mm-dd), para dizer há quantos dias foi a partida
     */
    public void mostrar(Jogada jogada, int colocacao, int lugarNoPodio, boolean doJogador, String hoje) {
        Context context = itemView.getContext();

        binding.textPosicao.setVisibility(colocacao > 0 ? View.VISIBLE : View.GONE);
        binding.textPosicao.setText(String.valueOf(colocacao));
        binding.imageAvatar.setImageDrawable(doJogador
                ? Avatar.doJogador(context)
                : Avatar.deOutroJogador(context, jogada.getJogador()));
        binding.textJogador.setText(jogada.getJogador());
        binding.textVoce.setVisibility(doJogador ? View.VISIBLE : View.GONE);
        binding.textDetalhe.setText(quando(context, jogada, hoje));
        binding.textPontuacao.setText(Formatador.pontos(jogada.getPontuacao()));
        binding.textDuracao.setText(Formatador.duracao(jogada.getDuracao()));

        // As linhas são reaproveitadas pelo RecyclerView, então tudo o que muda é definido a cada uso.
        if (lugarNoPodio == 0) {
            pintar(context, R.color.superficie, R.color.contorno, 1, R.color.contorno_forte, R.color.texto);
            binding.textMedalha.setVisibility(View.GONE);
            binding.textPodio.setVisibility(View.GONE);
            return;
        }

        // Destaque das três maiores pontuações: fundo, contorno, medalha e números na cor do metal.
        int metal = Metal.cor(lugarNoPodio);
        ColorStateList corDoMetal = ColorStateList.valueOf(ContextCompat.getColor(context, metal));
        pintar(context, Metal.fundo(lugarNoPodio), metal, 2, metal, metal);
        binding.textMedalha.setText(String.valueOf(lugarNoPodio));
        binding.textMedalha.setBackgroundTintList(corDoMetal);
        binding.textMedalha.setVisibility(View.VISIBLE);
        binding.textPodio.setText(Metal.texto(lugarNoPodio));
        binding.textPodio.setTextColor(corDoMetal);
        TextViewCompat.setCompoundDrawableTintList(binding.textPodio, corDoMetal);
        binding.textPodio.setVisibility(View.VISIBLE);
    }

    /** "hoje, 06/12/2026": há quantos dias foi a partida, seguido da data. */
    static String quando(Context context, Jogada jogada, String hoje) {
        String data = Formatador.dataBrasileira(jogada.getData());
        String dias = Formatador.diaRelativo(jogada.getData(), hoje);
        return dias.isEmpty() ? data : context.getString(R.string.jogada_quando, dias, data);
    }

    private void pintar(Context context, int fundoDoCartao, int contornoDoCartao, int larguraDoContornoDp,
                        int aroDoAvatar, int textoDaPontuacao) {
        float densidade = context.getResources().getDisplayMetrics().density;
        binding.cardJogada.setCardBackgroundColor(ContextCompat.getColor(context, fundoDoCartao));
        binding.cardJogada.setStrokeColor(ContextCompat.getColor(context, contornoDoCartao));
        binding.cardJogada.setStrokeWidth(Math.round(larguraDoContornoDp * densidade));
        binding.imageAvatar.setBackgroundTintList(
                ColorStateList.valueOf(ContextCompat.getColor(context, aroDoAvatar)));
        binding.textPontuacao.setTextColor(ContextCompat.getColor(context, textoDaPontuacao));
    }
}
