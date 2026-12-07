package com.aplicativosmoveis.replica.util;

import android.content.Context;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;

import com.aplicativosmoveis.replica.R;

/** Cores e textos do pódio (ouro, prata e bronze) e o degradê dourado dos números em destaque. */
public final class Metal {

    private Metal() { }

    /** Cor do metal de um lugar do pódio: 1 é ouro, 2 é prata e 3 é bronze. */
    @ColorRes
    public static int cor(int lugarNoPodio) {
        if (lugarNoPodio == 1) {
            return R.color.ouro;
        }
        return lugarNoPodio == 2 ? R.color.prata : R.color.bronze;
    }

    /** Versão escura do metal, para o fundo dos cartões em destaque. */
    @ColorRes
    public static int fundo(int lugarNoPodio) {
        if (lugarNoPodio == 1) {
            return R.color.ouro_fundo;
        }
        return lugarNoPodio == 2 ? R.color.prata_fundo : R.color.bronze_fundo;
    }

    @StringRes
    public static int texto(int lugarNoPodio) {
        if (lugarNoPodio == 1) {
            return R.string.podio_primeiro;
        }
        return lugarNoPodio == 2 ? R.string.podio_segundo : R.string.podio_terceiro;
    }

    /** Pinta o texto com um degradê de ouro, mais claro em cima e mais escuro embaixo. */
    public static void dourar(TextView texto) {
        Context context = texto.getContext();
        int[] cores = {
                ContextCompat.getColor(context, R.color.ouro_claro),
                ContextCompat.getColor(context, R.color.ouro),
                ContextCompat.getColor(context, R.color.ouro_escuro)
        };
        texto.getPaint().setShader(new LinearGradient(0f, 0f, 0f, texto.getLineHeight(),
                cores, new float[]{0.15f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        texto.invalidate();
    }
}
