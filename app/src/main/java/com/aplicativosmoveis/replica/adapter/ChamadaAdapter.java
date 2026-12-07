package com.aplicativosmoveis.replica.adapter;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.aplicativosmoveis.replica.R;
import com.aplicativosmoveis.replica.databinding.ItemChamadaBinding;
import com.aplicativosmoveis.replica.model.ChamadaHttp;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Lista das requisições feitas ao WebService, com o JSON enviado e o recebido em cada uma. */
public class ChamadaAdapter extends RecyclerView.Adapter<ChamadaAdapter.ChamadaViewHolder> {

    /** A consulta do Top 10 traz muitas partidas; na tela aparece só o começo da resposta. */
    private static final int MAXIMO_DE_CARACTERES = 1400;

    private final List<ChamadaHttp> chamadas = new ArrayList<>();

    @SuppressLint("NotifyDataSetChanged")
    public void mostrar(List<ChamadaHttp> novasChamadas) {
        chamadas.clear();
        chamadas.addAll(novasChamadas);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ChamadaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        return new ChamadaViewHolder(ItemChamadaBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ChamadaViewHolder holder, int position) {
        holder.mostrar(chamadas.get(position));
    }

    @Override
    public int getItemCount() {
        return chamadas.size();
    }

    static class ChamadaViewHolder extends RecyclerView.ViewHolder {

        private final ItemChamadaBinding binding;
        private final SimpleDateFormat formatoDaHora = new SimpleDateFormat("HH:mm:ss", Locale.US);

        ChamadaViewHolder(ItemChamadaBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void mostrar(ChamadaHttp chamada) {
            Context context = itemView.getContext();
            boolean semResposta = chamada.getErro() != null;

            binding.textMetodo.setText(chamada.getMetodo());
            binding.textCodigo.setText(semResposta
                    ? context.getString(R.string.chamada_sem_codigo)
                    : context.getString(R.string.chamada_codigo, chamada.getCodigo()));
            int corDoTexto = chamada.deuCerto() ? R.color.verde : R.color.vermelhao_texto;
            int corDoFundo = chamada.deuCerto() ? R.color.verde_fundo : R.color.vermelhao_fundo;
            binding.textCodigo.setTextColor(ContextCompat.getColor(context, corDoTexto));
            binding.textCodigo.setBackgroundTintList(
                    ColorStateList.valueOf(ContextCompat.getColor(context, corDoFundo)));

            binding.textHorario.setText(context.getString(R.string.chamada_tempo,
                    formatoDaHora.format(new Date(chamada.getHorario())), chamada.getDuracaoMs()));
            binding.textEndereco.setText(chamada.getEndereco());

            // Só o POST tem corpo enviado.
            int visibilidadeDoEnvio = chamada.getCorpoEnviado() == null ? View.GONE : View.VISIBLE;
            binding.textRotuloEnviado.setVisibility(visibilidadeDoEnvio);
            binding.textEnviado.setVisibility(visibilidadeDoEnvio);
            binding.textEnviado.setText(arrumarJson(context, chamada.getCorpoEnviado()));

            if (semResposta) {
                binding.textRotuloRecebido.setText(R.string.chamada_falha);
                binding.textRecebido.setText(chamada.getErro());
            } else {
                binding.textRotuloRecebido.setText(R.string.chamada_recebido);
                binding.textRecebido.setText(arrumarJson(context, chamada.getCorpoRecebido()));
            }
        }

        /** Devolve o JSON com recuo de 2 espaços; texto que não é JSON aparece como veio. */
        private static String arrumarJson(Context context, String texto) {
            if (texto == null || texto.isEmpty()) {
                return context.getString(R.string.chamada_vazia);
            }
            String arrumado;
            try {
                arrumado = new JSONObject(texto).toString(2);
            } catch (JSONException erro) {
                arrumado = texto;
            }
            if (arrumado.length() > MAXIMO_DE_CARACTERES) {
                arrumado = arrumado.substring(0, MAXIMO_DE_CARACTERES)
                        + "\n" + context.getString(R.string.chamada_cortada);
            }
            return arrumado;
        }
    }
}
