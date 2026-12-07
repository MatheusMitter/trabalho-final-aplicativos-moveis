package com.aplicativosmoveis.replica.model;

/**
 * Uma diferença possível de uma cena.
 * As medidas estão em pixels da imagem original (e não da tela), como vêm do arquivo cenas.json.
 */
public class Diferenca {

    private final int id;
    private final String nome;
    private final int nivel;
    private final String recorte;
    private final int x;
    private final int y;
    private final int centroX;
    private final int centroY;
    private final int raio;

    public Diferenca(int id, String nome, int nivel, String recorte, int x, int y,
                     int centroX, int centroY, int raio) {
        this.id = id;
        this.nome = nome;
        this.nivel = nivel;
        this.recorte = recorte;
        this.x = x;
        this.y = y;
        this.centroX = centroX;
        this.centroY = centroY;
        this.raio = raio;
    }

    /** Distância, em pixels da imagem, entre um ponto tocado e o centro da diferença. */
    public float distanciaAoCentro(float xImagem, float yImagem) {
        float dx = xImagem - centroX;
        float dy = yImagem - centroY;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    /** O toque vale quando cai dentro do círculo da diferença. */
    public boolean contem(float xImagem, float yImagem) {
        return distanciaAoCentro(xImagem, yImagem) <= raio;
    }

    public int getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    /** 1 = fácil de ver, 3 = sutil. */
    public int getNivel() {
        return nivel;
    }

    /** Caminho, dentro de assets/cenas, do pedaço de imagem que transforma o original em réplica. */
    public String getRecorte() {
        return recorte;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getCentroX() {
        return centroX;
    }

    public int getCentroY() {
        return centroY;
    }

    public int getRaio() {
        return raio;
    }
}
