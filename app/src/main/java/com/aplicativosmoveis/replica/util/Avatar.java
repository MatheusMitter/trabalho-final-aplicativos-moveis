package com.aplicativosmoveis.replica.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.net.Uri;

import androidx.core.content.res.ResourcesCompat;
import androidx.core.graphics.drawable.RoundedBitmapDrawable;
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory;

import com.aplicativosmoveis.replica.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

/**
 * A imagem redonda que representa um jogador.
 *
 * O jogador deste aparelho escolhe entre uma foto (tirada com a câmera ou vinda da galeria) e um
 * dos avatares prontos do jogo. Os outros jogadores do histórico aparecem com a inicial do
 * apelido sobre uma cor, porque o WebService só guarda o apelido deles.
 */
public final class Avatar {

    public static final int TIPO_PRONTO = 0;
    public static final int TIPO_FOTO = 1;

    public static final int QUANTIDADE_DE_PRONTOS = 8;

    /** A foto do perfil fica guardada na pasta particular do app, já recortada. */
    private static final String ARQUIVO_DA_FOTO = "foto_do_perfil.jpg";
    private static final int LADO_DA_FOTO = 320;

    /** Imagens dos avatares prontos: assets/avatares/avatar_1.webp até avatar_8.webp. */
    private static final String PASTA_DOS_PRONTOS = "avatares/avatar_";

    /** Duas cores de cada avatar pronto, usadas enquanto o desenho dele não existe nos assets. */
    private static final int[][] CORES = {
            {0xFFEFCB7A, 0xFFA8742A},   // ouro
            {0xFFE8695A, 0xFF8E2433},   // rubi
            {0xFF6C9BF2, 0xFF2B3F9E},   // safira
            {0xFF5ACFA2, 0xFF1B6E5A},   // esmeralda
            {0xFFB08AF2, 0xFF5A2FA0},   // ametista
            {0xFFF5A75A, 0xFFB4521E},   // cobre
            {0xFF5CCBE0, 0xFF1A6A86},   // turquesa
            {0xFF9AA4BA, 0xFF3C4660},   // grafite
    };

    // Guardados na memória para as listas não lerem o mesmo arquivo a cada linha.
    private static Bitmap fotoEmMemoria;
    private static boolean fotoJaProcurada;
    private static final Bitmap[] PRONTOS_EM_MEMORIA = new Bitmap[QUANTIDADE_DE_PRONTOS];
    private static final boolean[] PRONTO_JA_PROCURADO = new boolean[QUANTIDADE_DE_PRONTOS];

    private Avatar() { }

    // ----- O que mostrar -----

    /** O avatar que o jogador deste aparelho escolheu no perfil. */
    public static Drawable doJogador(Context context) {
        Preferencias preferencias = new Preferencias(context);
        if (preferencias.getAvatarTipo() == TIPO_FOTO) {
            Bitmap foto = lerFoto(context);
            if (foto != null) {
                return redondo(context, foto);
            }
        }
        return pronto(context, preferencias.getAvatarIndice(), preferencias.getApelido());
    }

    /** Um dos avatares prontos. Sem o desenho nos assets, mostra a inicial do apelido sobre a cor dele. */
    public static Drawable pronto(Context context, int indice, String apelido) {
        int posicao = Math.floorMod(indice, QUANTIDADE_DE_PRONTOS);
        Bitmap desenho = lerPronto(context, posicao);
        if (desenho != null) {
            return redondo(context, desenho);
        }
        return new Monograma(inicial(apelido), CORES[posicao][0], CORES[posicao][1], fonte(context));
    }

    /** Avatar de outro jogador do histórico: a inicial sobre uma cor que depende do apelido. */
    public static Drawable deOutroJogador(Context context, String apelido) {
        String chave = apelido == null ? "" : apelido.trim().toLowerCase(Locale.ROOT);
        int posicao = Math.floorMod(chave.hashCode(), CORES.length);
        return new Monograma(inicial(apelido), CORES[posicao][0], CORES[posicao][1], fonte(context));
    }

    /** Mostra uma imagem quadrada dentro de um círculo. */
    public static Drawable redondo(Context context, Bitmap imagem) {
        RoundedBitmapDrawable redondo = RoundedBitmapDrawableFactory.create(context.getResources(), imagem);
        redondo.setCircular(true);
        return redondo;
    }

    /** Primeira letra do apelido, em maiúscula; "?" enquanto não há apelido. */
    static String inicial(String apelido) {
        String texto = apelido == null ? "" : apelido.trim();
        if (texto.isEmpty()) {
            return "?";
        }
        return new String(Character.toChars(Character.toUpperCase(texto.codePointAt(0))));
    }

    private static Typeface fonte(Context context) {
        return ResourcesCompat.getFont(context, R.font.gloock);
    }

    // ----- Foto do perfil -----

    /** Recorta o meio da imagem em um quadrado e reduz para o tamanho usado no perfil. */
    public static Bitmap recortar(Bitmap imagem) {
        int lado = Math.min(imagem.getWidth(), imagem.getHeight());
        int x = (imagem.getWidth() - lado) / 2;
        int y = (imagem.getHeight() - lado) / 2;
        Bitmap quadrado = Bitmap.createBitmap(imagem, x, y, lado, lado);
        return Bitmap.createScaledBitmap(quadrado, LADO_DA_FOTO, LADO_DA_FOTO, true);
    }

    /** Abre a imagem escolhida na galeria já reduzida, para não ocupar memória à toa. */
    public static Bitmap abrirDaGaleria(Context context, Uri endereco) throws IOException {
        ImageDecoder.Source origem = ImageDecoder.createSource(context.getContentResolver(), endereco);
        Bitmap imagem = ImageDecoder.decodeBitmap(origem, (decodificador, informacoes, fonte) -> {
            // Bitmap comum (não o de placa de vídeo), para poder ser recortado e gravado.
            decodificador.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            int maiorLado = Math.max(informacoes.getSize().getWidth(), informacoes.getSize().getHeight());
            decodificador.setTargetSampleSize(Math.max(1, maiorLado / (LADO_DA_FOTO * 2)));
        });
        return recortar(imagem);
    }

    public static void salvarFoto(Context context, Bitmap foto) throws IOException {
        File arquivo = new File(context.getFilesDir(), ARQUIVO_DA_FOTO);
        try (FileOutputStream saida = new FileOutputStream(arquivo)) {
            foto.compress(Bitmap.CompressFormat.JPEG, 90, saida);
        }
        fotoEmMemoria = foto;
        fotoJaProcurada = true;
    }

    /** Tira do aparelho a foto guardada: o jogador trocou a foto por um dos avatares prontos. */
    public static void apagarFoto(Context context) {
        // deleteFile devolve false quando não havia foto guardada, o que aqui não é um erro.
        context.deleteFile(ARQUIVO_DA_FOTO);
        fotoEmMemoria = null;
        fotoJaProcurada = true;
    }

    /** Devolve a foto guardada, ou null se o jogador nunca escolheu uma. */
    public static Bitmap lerFoto(Context context) {
        if (!fotoJaProcurada) {
            File arquivo = new File(context.getFilesDir(), ARQUIVO_DA_FOTO);
            fotoEmMemoria = arquivo.exists() ? BitmapFactory.decodeFile(arquivo.getPath()) : null;
            fotoJaProcurada = true;
        }
        return fotoEmMemoria;
    }

    private static Bitmap lerPronto(Context context, int posicao) {
        if (!PRONTO_JA_PROCURADO[posicao]) {
            PRONTO_JA_PROCURADO[posicao] = true;
            String caminho = PASTA_DOS_PRONTOS + (posicao + 1) + ".webp";
            try (InputStream entrada = context.getAssets().open(caminho)) {
                PRONTOS_EM_MEMORIA[posicao] = BitmapFactory.decodeStream(entrada);
            } catch (IOException erro) {
                // O desenho deste avatar não está nos assets: fica a inicial sobre a cor.
                PRONTOS_EM_MEMORIA[posicao] = null;
            }
        }
        return PRONTOS_EM_MEMORIA[posicao];
    }
}
