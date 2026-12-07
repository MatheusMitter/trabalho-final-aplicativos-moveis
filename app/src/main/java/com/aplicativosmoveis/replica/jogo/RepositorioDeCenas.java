package com.aplicativosmoveis.replica.jogo;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;

import com.aplicativosmoveis.replica.model.Cena;
import com.aplicativosmoveis.replica.model.Diferenca;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Lê as cenas do jogo, que ficam na pasta assets/cenas do app:
 *   cenas.json            catálogo com o título de cada cena e a posição de cada diferença
 *   <cena>/base.webp      imagem original
 *   <cena>/dif_NN.webp    pedaço de imagem que, colado sobre a original, cria uma diferença
 *
 * A réplica não existe como arquivo: ela é montada na hora, colando sobre a original os pedaços
 * das diferenças sorteadas. Por isso original e réplica são idênticas em todo o resto da imagem.
 */
public class RepositorioDeCenas {

    private static final String PASTA = "cenas/";
    private static final String CATALOGO = PASTA + "cenas.json";

    private final AssetManager assets;

    public RepositorioDeCenas(Context context) {
        assets = context.getAssets();
    }

    public List<Cena> listar() throws IOException, JSONException {
        JSONArray itens = new JSONObject(lerTexto(CATALOGO)).getJSONArray("cenas");
        List<Cena> cenas = new ArrayList<>();
        for (int i = 0; i < itens.length(); i++) {
            cenas.add(lerCena(itens.getJSONObject(i)));
        }
        return cenas;
    }

    /** Procura uma cena pelo id; devolve null se ela não existir mais no catálogo. */
    public Cena buscar(String id) throws IOException, JSONException {
        for (Cena cena : listar()) {
            if (cena.getId().equals(id)) {
                return cena;
            }
        }
        return null;
    }

    /** Sorteia uma cena, evitando repetir a da partida anterior quando há mais de uma. */
    public Cena sortear(String idDaAnterior, Random acaso) throws IOException, JSONException {
        List<Cena> cenas = listar();
        if (cenas.size() > 1) {
            for (int i = cenas.size() - 1; i >= 0; i--) {
                if (cenas.get(i).getId().equals(idDaAnterior)) {
                    cenas.remove(i);
                }
            }
        }
        return cenas.get(acaso.nextInt(cenas.size()));
    }

    public Bitmap abrirOriginal(Cena cena) throws IOException {
        return abrirImagem(cena.getBase());
    }

    /** Monta a réplica: uma cópia da original com o recorte de cada diferença colado no lugar certo. */
    public Bitmap montarReplica(Bitmap original, List<Diferenca> diferencas) throws IOException {
        Bitmap replica = original.copy(Bitmap.Config.ARGB_8888, true);
        Canvas tela = new Canvas(replica);
        for (Diferenca diferenca : diferencas) {
            Bitmap recorte = abrirImagem(diferenca.getRecorte());
            tela.drawBitmap(recorte, diferenca.getX(), diferenca.getY(), null);
            recorte.recycle();
        }
        return replica;
    }

    private Bitmap abrirImagem(String caminho) throws IOException {
        try (InputStream entrada = assets.open(PASTA + caminho)) {
            Bitmap imagem = BitmapFactory.decodeStream(entrada);
            if (imagem == null) {
                throw new IOException("Imagem ilegível: " + caminho);
            }
            return imagem;
        }
    }

    private Cena lerCena(JSONObject json) throws JSONException {
        JSONArray itens = json.getJSONArray("diferencas");
        List<Diferenca> diferencas = new ArrayList<>();
        for (int i = 0; i < itens.length(); i++) {
            JSONObject item = itens.getJSONObject(i);
            diferencas.add(new Diferenca(
                    item.getInt("id"),
                    item.getString("nome"),
                    item.getInt("nivel"),
                    item.getString("recorte"),
                    item.getInt("x"),
                    item.getInt("y"),
                    item.getInt("centroX"),
                    item.getInt("centroY"),
                    item.getInt("raio")));
        }
        return new Cena(json.getString("id"), json.getString("titulo"), json.getString("base"), diferencas);
    }

    private String lerTexto(String caminho) throws IOException {
        try (InputStream entrada = assets.open(caminho);
             ByteArrayOutputStream acumulado = new ByteArrayOutputStream()) {
            byte[] bloco = new byte[4096];
            int lidos;
            while ((lidos = entrada.read(bloco)) != -1) {
                acumulado.write(bloco, 0, lidos);
            }
            return new String(acumulado.toByteArray(), StandardCharsets.UTF_8);
        }
    }
}
