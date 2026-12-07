package com.aplicativosmoveis.replica.util;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Desenha um círculo em degradê com uma letra no meio: o avatar de quem não tem imagem. */
public class Monograma extends Drawable {

    private static final int COR_DA_LETRA = 0xFFFFFDF6;

    private final String letra;
    private final int corDeCima;
    private final int corDeBaixo;
    private final Paint tintaDoFundo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tintaDaLetra = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect medidaDaLetra = new Rect();

    public Monograma(String letra, int corDeCima, int corDeBaixo, Typeface fonte) {
        this.letra = letra;
        this.corDeCima = corDeCima;
        this.corDeBaixo = corDeBaixo;
        tintaDaLetra.setColor(COR_DA_LETRA);
        tintaDaLetra.setTextAlign(Paint.Align.CENTER);
        tintaDaLetra.setTypeface(fonte);
        tintaDaLetra.setShadowLayer(4f, 0f, 2f, 0x55000000);
    }

    @Override
    protected void onBoundsChange(@NonNull Rect limites) {
        // O degradê vai do canto de cima à esquerda até o de baixo à direita.
        tintaDoFundo.setShader(new LinearGradient(limites.left, limites.top, limites.right, limites.bottom,
                corDeCima, corDeBaixo, Shader.TileMode.CLAMP));
        tintaDaLetra.setTextSize(Math.min(limites.width(), limites.height()) * 0.5f);
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        Rect limites = getBounds();
        float raio = Math.min(limites.width(), limites.height()) / 2f;
        canvas.drawCircle(limites.exactCenterX(), limites.exactCenterY(), raio, tintaDoFundo);

        // Centraliza pela altura real da letra, e não pela linha de base.
        tintaDaLetra.getTextBounds(letra, 0, letra.length(), medidaDaLetra);
        float base = limites.exactCenterY() - medidaDaLetra.exactCenterY();
        canvas.drawText(letra, limites.exactCenterX(), base, tintaDaLetra);
    }

    @Override
    public void setAlpha(int alpha) {
        tintaDoFundo.setAlpha(alpha);
        tintaDaLetra.setAlpha(alpha);
        invalidateSelf();
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter filtro) {
        tintaDoFundo.setColorFilter(filtro);
        invalidateSelf();
    }

    // O Android marcou getOpacity como obsoleto, mas ele continua abstrato em Drawable:
    // toda classe filha ainda precisa escrevê-lo.
    @SuppressWarnings("deprecation")
    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
