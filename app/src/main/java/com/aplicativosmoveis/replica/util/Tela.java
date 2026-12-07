package com.aplicativosmoveis.replica.util;

import android.graphics.Color;
import android.view.View;

import androidx.activity.ComponentActivity;
import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/** Ajustes comuns a todas as telas: desenhar de borda a borda sem ficar atrás das barras do sistema. */
public final class Tela {

    private Tela() { }

    /**
     * Prepara a Activity para ocupar a tela inteira. Chamar antes do setContentView.
     * O app é sempre escuro, por isso as barras usam ícones claros mesmo com o aparelho no tema claro.
     */
    public static void ocuparTelaInteira(ComponentActivity activity) {
        SystemBarStyle barrasEscuras = SystemBarStyle.dark(Color.TRANSPARENT);
        EdgeToEdge.enable(activity, barrasEscuras, barrasEscuras);
    }

    /**
     * Mantém o conteúdo fora da área das barras do sistema e do recorte da câmera, somando esse
     * espaço ao padding que a view já tinha no XML.
     */
    public static void afastarDasBarras(View conteudo) {
        afastar(conteudo, true, true);
    }

    /** O mesmo, para uma view que termina antes do rodapé: só precisa do espaço da barra de cima. */
    public static void afastarDaBarraDeCima(View topo) {
        afastar(topo, true, false);
    }

    /** O mesmo, para uma view presa ao rodapé: ela não precisa do espaço da barra de cima. */
    public static void afastarDaBarraDeBaixo(View rodape) {
        afastar(rodape, false, true);
    }

    private static void afastar(View conteudo, boolean emCima, boolean embaixo) {
        final int[] original = {
                conteudo.getPaddingLeft(), conteudo.getPaddingTop(),
                conteudo.getPaddingRight(), conteudo.getPaddingBottom()
        };
        ViewCompat.setOnApplyWindowInsetsListener(conteudo, (view, insets) -> {
            Insets ocupado = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(original[0] + ocupado.left,
                    original[1] + (emCima ? ocupado.top : 0),
                    original[2] + ocupado.right,
                    original[3] + (embaixo ? ocupado.bottom : 0));
            return insets;
        });
    }
}
