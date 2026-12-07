package com.aplicativosmoveis.replica.util;

import android.content.Context;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;

import com.aplicativosmoveis.replica.databinding.TituloDoAlertaBinding;

/** A aparência comum dos AlertDialog do jogo: título centralizado com o filete dourado embaixo. */
public final class Alertas {

    private Alertas() { }

    /** Monta o título para ser entregue a AlertDialog.Builder.setCustomTitle. */
    public static View titulo(Context context, @StringRes int texto) {
        TituloDoAlertaBinding titulo = TituloDoAlertaBinding.inflate(LayoutInflater.from(context));
        titulo.textTituloDoAlerta.setText(texto);
        return titulo.getRoot();
    }

    /** Centraliza o texto de setMessage, para combinar com o título. Chamar depois de show(). */
    public static void centralizarMensagem(AlertDialog dialogo) {
        TextView mensagem = dialogo.findViewById(android.R.id.message);
        if (mensagem != null) {
            mensagem.setGravity(Gravity.CENTER_HORIZONTAL);
        }
    }
}
