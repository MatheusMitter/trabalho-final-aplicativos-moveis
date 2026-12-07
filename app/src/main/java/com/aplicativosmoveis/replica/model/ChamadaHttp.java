package com.aplicativosmoveis.replica.model;

/**
 * Registro de uma requisição feita ao WebService.
 * Serve para a tela "Chamadas HTTP", que mostra o que foi enviado e o que voltou em JSON.
 */
public class ChamadaHttp {

    private final String metodo;
    private final String endereco;
    private final String corpoEnviado;
    private final int codigo;
    private final String corpoRecebido;
    private final String erro;
    private final long duracaoMs;
    private final long horario;

    public ChamadaHttp(String metodo, String endereco, String corpoEnviado, int codigo,
                       String corpoRecebido, String erro, long duracaoMs, long horario) {
        this.metodo = metodo;
        this.endereco = endereco;
        this.corpoEnviado = corpoEnviado;
        this.codigo = codigo;
        this.corpoRecebido = corpoRecebido;
        this.erro = erro;
        this.duracaoMs = duracaoMs;
        this.horario = horario;
    }

    /** GET ou POST. */
    public String getMetodo() {
        return metodo;
    }

    public String getEndereco() {
        return endereco;
    }

    /** JSON enviado no corpo; null nas consultas GET. */
    public String getCorpoEnviado() {
        return corpoEnviado;
    }

    /** Código HTTP da resposta; 0 quando o servidor nem chegou a responder. */
    public int getCodigo() {
        return codigo;
    }

    public String getCorpoRecebido() {
        return corpoRecebido;
    }

    /** Motivo da falha quando não houve resposta (sem internet, tempo esgotado); null se respondeu. */
    public String getErro() {
        return erro;
    }

    public long getDuracaoMs() {
        return duracaoMs;
    }

    /** Momento da chamada, em milissegundos desde 1970. */
    public long getHorario() {
        return horario;
    }

    public boolean deuCerto() {
        return codigo >= 200 && codigo < 300;
    }
}
