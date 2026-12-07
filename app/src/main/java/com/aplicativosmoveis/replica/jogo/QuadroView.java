package com.aplicativosmoveis.replica.jogo;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.aplicativosmoveis.replica.R;
import com.aplicativosmoveis.replica.model.Diferenca;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Mostra uma das duas imagens da partida e as marcações feitas sobre ela.
 *
 * A imagem é desenhada inteira dentro da view, sem distorcer. Como o tamanho na tela muda de um
 * aparelho para outro, a view converte cada toque para a posição correspondente em pixels da
 * imagem; assim as regras do jogo trabalham sempre com as mesmas coordenadas do arquivo cenas.json.
 *
 * As marcações são o retorno visual da jogada: anel claro no acerto, X vermelho no erro,
 * anel âmbar pulsando na dica e anel tracejado nas diferenças reveladas no fim.
 */
public class QuadroView extends View {

    /** Avisa a tela de que o jogador tocou na imagem. */
    public interface AoTocarListener {
        void aoTocar(QuadroView quadro, float xImagem, float yImagem);
    }

    /** Onde a imagem fica quando sobra altura na view: no meio, colada em cima ou colada embaixo. */
    public static final int NO_MEIO = 0;
    public static final int EM_CIMA = 1;
    public static final int EMBAIXO = 2;

    private static final int MARCA_ACERTO = 0;
    private static final int MARCA_ERRO = 1;
    private static final int MARCA_DICA = 2;
    private static final int MARCA_REVELADA = 3;

    private static final long DURACAO_DO_ACERTO_MS = 450;
    private static final long DURACAO_DO_ERRO_MS = 700;
    private static final long DURACAO_DA_DICA_MS = 2700;
    private static final long DURACAO_DA_REVELACAO_MS = 500;
    private static final int PULSOS_DA_DICA = 3;

    /** Opacidade da sombra das marcações (a mesma da cor marca_sombra), para quando a marca aparece ou some. */
    private static final int ALFA_DA_SOMBRA = 0xB3;

    /** Uma marcação desenhada sobre a imagem, em coordenadas da imagem. */
    private static final class Marca {
        final int tipo;
        final float x;
        final float y;
        final float raio;
        final long inicio;

        Marca(int tipo, float x, float y, float raio, long inicio) {
            this.tipo = tipo;
            this.x = x;
            this.y = y;
            this.raio = raio;
            this.inicio = inicio;
        }
    }

    private final List<Marca> marcas = new ArrayList<>();

    private final Paint pinturaDaImagem = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint pinturaDaBorda = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pinturaDaMarca = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pinturaDoRotulo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pinturaDoFundoDoRotulo = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF areaDaImagem = new RectF();
    private final RectF areaAuxiliar = new RectF();
    private final Path contorno = new Path();
    private final Matrix matriz = new Matrix();

    private final int corDoAcerto;
    private final int corDaSombra;
    private final int corDoErro;
    private final int corDaDica;
    private final float canto;
    private final float tracoDaMarca;
    private final DashPathEffect tracejado;

    private Bitmap imagem;
    private String rotulo;
    private float escala = 1f;
    private int encosto = NO_MEIO;
    private AoTocarListener aoTocar;

    public QuadroView(Context context) {
        this(context, null);
    }

    public QuadroView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public QuadroView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        corDoAcerto = ContextCompat.getColor(context, R.color.marca_acerto);
        corDaSombra = ContextCompat.getColor(context, R.color.marca_sombra);
        corDoErro = ContextCompat.getColor(context, R.color.marca_erro);
        corDaDica = ContextCompat.getColor(context, R.color.marca_revelada);
        canto = dp(14);
        tracoDaMarca = dp(3);
        tracejado = new DashPathEffect(new float[]{dp(7), dp(5)}, 0);

        pinturaDaBorda.setStyle(Paint.Style.STROKE);
        pinturaDaBorda.setStrokeWidth(dp(1));
        pinturaDaBorda.setColor(ContextCompat.getColor(context, R.color.contorno_forte));

        pinturaDaMarca.setStrokeCap(Paint.Cap.ROUND);

        pinturaDoRotulo.setColor(ContextCompat.getColor(context, R.color.texto));
        pinturaDoRotulo.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 10,
                getResources().getDisplayMetrics()));
        pinturaDoRotulo.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        pinturaDoRotulo.setLetterSpacing(0.16f);
        pinturaDoFundoDoRotulo.setColor(corDaSombra);
    }

    // ----- O que a tela pede -----

    public void setImagem(Bitmap novaImagem) {
        imagem = novaImagem;
        ajustarImagem();
        invalidate();
    }

    /** Texto pequeno no canto da imagem ("ORIGINAL" ou "RÉPLICA"). */
    public void setRotulo(String texto) {
        rotulo = texto;
        invalidate();
    }

    /**
     * Escolhe para que lado a imagem encosta quando sobra altura (NO_MEIO, EM_CIMA ou EMBAIXO).
     * A tela de jogo usa isso para deixar a original e a réplica juntas, uma logo acima da outra.
     */
    public void setEncosto(int novoEncosto) {
        encosto = novoEncosto;
        ajustarImagem();
        invalidate();
    }

    public void setAoTocar(AoTocarListener ouvinte) {
        aoTocar = ouvinte;
    }

    /** Circula uma diferença encontrada. Sem animação quando a tela está sendo restaurada. */
    public void marcarAcerto(Diferenca diferenca, boolean animar) {
        long inicio = animar ? SystemClock.uptimeMillis() : 0;
        marcas.add(new Marca(MARCA_ACERTO, diferenca.getCentroX(), diferenca.getCentroY(),
                diferenca.getRaio(), inicio));
        invalidate();
    }

    /** Mostra por um instante um X no ponto tocado por engano. */
    public void marcarErro(float xImagem, float yImagem) {
        marcas.add(new Marca(MARCA_ERRO, xImagem, yImagem, 0, SystemClock.uptimeMillis()));
        invalidate();
    }

    /** Faz um anel pulsar sobre uma diferença ainda não encontrada. */
    public void mostrarDica(Diferenca diferenca) {
        marcas.add(new Marca(MARCA_DICA, diferenca.getCentroX(), diferenca.getCentroY(),
                diferenca.getRaio(), SystemClock.uptimeMillis()));
        invalidate();
    }

    /** No fim da partida, mostra onde estava uma diferença que o jogador não achou. */
    public void revelar(Diferenca diferenca) {
        marcas.add(new Marca(MARCA_REVELADA, diferenca.getCentroX(), diferenca.getCentroY(),
                diferenca.getRaio(), SystemClock.uptimeMillis()));
        invalidate();
    }

    public void limparMarcas() {
        marcas.clear();
        invalidate();
    }

    // ----- Tamanho e toque -----

    @Override
    protected void onSizeChanged(int largura, int altura, int larguraAntiga, int alturaAntiga) {
        super.onSizeChanged(largura, altura, larguraAntiga, alturaAntiga);
        ajustarImagem();
    }

    /** Calcula onde a imagem cabe inteira dentro da view, sem distorcer. */
    private void ajustarImagem() {
        if (imagem == null || getWidth() == 0 || getHeight() == 0) {
            return;
        }
        escala = Math.min((float) getWidth() / imagem.getWidth(), (float) getHeight() / imagem.getHeight());
        float largura = imagem.getWidth() * escala;
        float altura = imagem.getHeight() * escala;
        float esquerda = (getWidth() - largura) / 2f;
        float sobra = getHeight() - altura;
        float topo = encosto == EM_CIMA ? 0 : encosto == EMBAIXO ? sobra : sobra / 2f;
        areaDaImagem.set(esquerda, topo, esquerda + largura, topo + altura);

        // O shader deixa desenhar a imagem com os cantos arredondados e bem acabados.
        BitmapShader shader = new BitmapShader(imagem, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        matriz.reset();
        matriz.setScale(escala, escala);
        matriz.postTranslate(esquerda, topo);
        shader.setLocalMatrix(matriz);
        pinturaDaImagem.setShader(shader);

        contorno.reset();
        contorno.addRoundRect(areaDaImagem, canto, canto, Path.Direction.CW);
    }

    @Override
    public boolean onTouchEvent(MotionEvent evento) {
        if (!isEnabled() || imagem == null) {
            return false;
        }
        int acao = evento.getActionMasked();
        if (acao == MotionEvent.ACTION_DOWN) {
            // Responde já no encostar do dedo: em jogo com relógio, esperar o dedo levantar parece lento.
            if (aoTocar != null && areaDaImagem.contains(evento.getX(), evento.getY())) {
                float xImagem = (evento.getX() - areaDaImagem.left) / escala;
                float yImagem = (evento.getY() - areaDaImagem.top) / escala;
                aoTocar.aoTocar(this, xImagem, yImagem);
            }
        } else if (acao == MotionEvent.ACTION_UP) {
            performClick();
        }
        return true;
    }

    @Override
    public boolean performClick() {
        // Mantém o comportamento padrão de clique para os serviços de acessibilidade.
        return super.performClick();
    }

    // ----- Desenho -----

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (imagem == null) {
            return;
        }
        canvas.drawRoundRect(areaDaImagem, canto, canto, pinturaDaImagem);

        // As marcações não podem vazar para fora da imagem.
        int estado = canvas.save();
        canvas.clipPath(contorno);
        long agora = SystemClock.uptimeMillis();
        boolean animando = false;
        Iterator<Marca> iterador = marcas.iterator();
        while (iterador.hasNext()) {
            Marca marca = iterador.next();
            float progresso = (agora - marca.inicio) / (float) duracaoDe(marca.tipo);
            boolean temporaria = marca.tipo == MARCA_ERRO || marca.tipo == MARCA_DICA;
            if (progresso >= 1f && temporaria) {
                iterador.remove();
                continue;
            }
            if (progresso < 1f) {
                animando = true;
            }
            desenharMarca(canvas, marca, Math.max(0f, Math.min(1f, progresso)));
        }
        canvas.restoreToCount(estado);

        canvas.drawRoundRect(areaDaImagem, canto, canto, pinturaDaBorda);
        desenharRotulo(canvas);

        if (animando) {
            // Pede o próximo quadro da animação; quando nada mais se move, a view para de redesenhar.
            postInvalidateOnAnimation();
        }
    }

    private long duracaoDe(int tipo) {
        switch (tipo) {
            case MARCA_ACERTO:
                return DURACAO_DO_ACERTO_MS;
            case MARCA_ERRO:
                return DURACAO_DO_ERRO_MS;
            case MARCA_DICA:
                return DURACAO_DA_DICA_MS;
            default:
                return DURACAO_DA_REVELACAO_MS;
        }
    }

    private void desenharMarca(Canvas canvas, Marca marca, float progresso) {
        float x = areaDaImagem.left + marca.x * escala;
        float y = areaDaImagem.top + marca.y * escala;
        float raio = marca.raio * escala;
        pinturaDaMarca.setPathEffect(null);

        switch (marca.tipo) {
            case MARCA_ACERTO:
                desenharAcerto(canvas, x, y, raio, progresso);
                break;
            case MARCA_ERRO:
                desenharErro(canvas, x, y, progresso);
                break;
            case MARCA_DICA:
                desenharDica(canvas, x, y, raio, progresso);
                break;
            default:
                desenharRevelada(canvas, x, y, raio, progresso);
                break;
        }
    }

    /** O anel é traçado como se fosse desenhado à mão, enquanto um clarão se abre e some. */
    private void desenharAcerto(Canvas canvas, float x, float y, float raio, float progresso) {
        float avanco = 1f - (1f - progresso) * (1f - progresso) * (1f - progresso);

        pinturaDaMarca.setStyle(Paint.Style.FILL);
        pinturaDaMarca.setColor(corDoAcerto);
        pinturaDaMarca.setAlpha((int) (90 * (1f - progresso)));
        canvas.drawCircle(x, y, raio * (0.5f + 0.6f * avanco), pinturaDaMarca);

        areaAuxiliar.set(x - raio, y - raio, x + raio, y + raio);
        pinturaDaMarca.setStyle(Paint.Style.STROKE);
        pinturaDaMarca.setStrokeWidth(tracoDaMarca + dp(3));
        pinturaDaMarca.setColor(corDaSombra);
        canvas.drawArc(areaAuxiliar, -90, 360 * avanco, false, pinturaDaMarca);
        pinturaDaMarca.setStrokeWidth(tracoDaMarca);
        pinturaDaMarca.setColor(corDoAcerto);
        canvas.drawArc(areaAuxiliar, -90, 360 * avanco, false, pinturaDaMarca);
    }

    private void desenharErro(Canvas canvas, float x, float y, float progresso) {
        float opacidade = progresso < 0.55f ? 1f : 1f - (progresso - 0.55f) / 0.45f;
        float braco = dp(9) * (0.5f + 0.5f * Math.min(1f, progresso * 5f));

        pinturaDaMarca.setStyle(Paint.Style.STROKE);
        pinturaDaMarca.setStrokeWidth(tracoDaMarca + dp(3));
        pinturaDaMarca.setColor(corDaSombra);
        pinturaDaMarca.setAlpha((int) (ALFA_DA_SOMBRA * opacidade));
        canvas.drawLine(x - braco, y - braco, x + braco, y + braco, pinturaDaMarca);
        canvas.drawLine(x - braco, y + braco, x + braco, y - braco, pinturaDaMarca);

        pinturaDaMarca.setStrokeWidth(tracoDaMarca);
        pinturaDaMarca.setColor(corDoErro);
        pinturaDaMarca.setAlpha((int) (255 * opacidade));
        canvas.drawLine(x - braco, y - braco, x + braco, y + braco, pinturaDaMarca);
        canvas.drawLine(x - braco, y + braco, x + braco, y - braco, pinturaDaMarca);

        pinturaDaMarca.setStrokeWidth(dp(1.5f));
        pinturaDaMarca.setAlpha((int) (200 * (1f - progresso)));
        canvas.drawCircle(x, y, dp(14) + dp(16) * progresso, pinturaDaMarca);
    }

    private void desenharDica(Canvas canvas, float x, float y, float raio, float progresso) {
        float fase = (progresso * PULSOS_DA_DICA) % 1f;
        float apagando = progresso < 0.85f ? 1f : (1f - progresso) / 0.15f;

        pinturaDaMarca.setStyle(Paint.Style.STROKE);
        pinturaDaMarca.setColor(corDaDica);
        pinturaDaMarca.setStrokeWidth(tracoDaMarca);
        pinturaDaMarca.setAlpha((int) (255 * apagando));
        canvas.drawCircle(x, y, raio, pinturaDaMarca);

        pinturaDaMarca.setStrokeWidth(dp(2));
        pinturaDaMarca.setAlpha((int) (210 * (1f - fase) * apagando));
        canvas.drawCircle(x, y, raio * (1f + 0.5f * fase), pinturaDaMarca);
    }

    private void desenharRevelada(Canvas canvas, float x, float y, float raio, float progresso) {
        pinturaDaMarca.setStyle(Paint.Style.STROKE);
        pinturaDaMarca.setPathEffect(tracejado);
        pinturaDaMarca.setStrokeWidth(tracoDaMarca + dp(3));
        pinturaDaMarca.setColor(corDaSombra);
        pinturaDaMarca.setAlpha((int) (ALFA_DA_SOMBRA * progresso));
        canvas.drawCircle(x, y, raio, pinturaDaMarca);
        pinturaDaMarca.setStrokeWidth(tracoDaMarca);
        pinturaDaMarca.setColor(corDaDica);
        pinturaDaMarca.setAlpha((int) (255 * progresso));
        canvas.drawCircle(x, y, raio, pinturaDaMarca);
    }

    private void desenharRotulo(Canvas canvas) {
        if (rotulo == null || rotulo.isEmpty()) {
            return;
        }
        float margem = dp(10);
        float respiroHorizontal = dp(9);
        float alturaDaEtiqueta = dp(22);
        float larguraDoTexto = pinturaDoRotulo.measureText(rotulo);
        areaAuxiliar.set(areaDaImagem.left + margem, areaDaImagem.top + margem,
                areaDaImagem.left + margem + larguraDoTexto + 2 * respiroHorizontal,
                areaDaImagem.top + margem + alturaDaEtiqueta);
        canvas.drawRoundRect(areaAuxiliar, dp(6), dp(6), pinturaDoFundoDoRotulo);

        Paint.FontMetrics medidas = pinturaDoRotulo.getFontMetrics();
        float linhaDeBase = areaAuxiliar.centerY() - (medidas.ascent + medidas.descent) / 2f;
        canvas.drawText(rotulo, areaAuxiliar.left + respiroHorizontal, linhaDeBase, pinturaDoRotulo);
    }

    private float dp(float valor) {
        return valor * getResources().getDisplayMetrics().density;
    }
}
