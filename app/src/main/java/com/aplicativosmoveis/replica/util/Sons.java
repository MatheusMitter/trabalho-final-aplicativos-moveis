package com.aplicativosmoveis.replica.util;

import android.content.Context;
import android.media.MediaPlayer;

import com.aplicativosmoveis.replica.R;

/** Efeitos sonoros da partida, tocados com MediaPlayer a partir de res/raw. */
public class Sons {

    public static final int ACERTO = 0;
    public static final int ERRO = 1;
    public static final int DICA = 2;
    public static final int VITORIA = 3;
    public static final int DERROTA = 4;

    private final Preferencias preferencias;
    private final MediaPlayer[] tocadores;

    public Sons(Context context) {
        preferencias = new Preferencias(context);
        // A ordem segue as constantes acima.
        tocadores = new MediaPlayer[]{
                MediaPlayer.create(context, R.raw.som_acerto),
                MediaPlayer.create(context, R.raw.som_erro),
                MediaPlayer.create(context, R.raw.som_dica),
                MediaPlayer.create(context, R.raw.som_vitoria),
                MediaPlayer.create(context, R.raw.som_derrota),
        };
    }

    public void tocar(int som) {
        if (!preferencias.isSomAtivo()) {
            return;
        }
        MediaPlayer tocador = tocadores[som];
        if (tocador == null) {
            // MediaPlayer.create devolve null quando o aparelho não consegue abrir o áudio.
            return;
        }
        if (tocador.isPlaying()) {
            // Dois acertos seguidos: recomeça o som em vez de esperar o anterior terminar.
            tocador.seekTo(0);
        } else {
            tocador.start();
        }
    }

    /** Libera os tocadores; chamar no onDestroy da tela. */
    public void liberar() {
        for (int i = 0; i < tocadores.length; i++) {
            if (tocadores[i] != null) {
                tocadores[i].release();
                tocadores[i] = null;
            }
        }
    }
}
