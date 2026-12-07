package com.aplicativosmoveis.replica.util;

import java.text.NumberFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Locale;

/** Converte números, tempos e datas para o texto que aparece na tela. */
public final class Formatador {

    private static final Locale BRASIL = Locale.forLanguageTag("pt-BR");
    private static final String FORMATO_DO_SERVIDOR = "yyyy-MM-dd";
    private static final String FORMATO_DA_TELA = "dd/MM/yyyy";

    private Formatador() { }

    /** 1250 vira "1.250". */
    public static String pontos(int valor) {
        return NumberFormat.getIntegerInstance(BRASIL).format(valor);
    }

    /** Tempo do relógio da partida: 65.000 ms vira "1:05". Arredonda para cima, então só mostra 0:00 no fim. */
    public static String relogio(long milissegundos) {
        long segundos = Math.max(0, (milissegundos + 999) / 1000);
        return String.format(BRASIL, "%d:%02d", segundos / 60, segundos % 60);
    }

    /** Duração de uma partida: 48 vira "48 s" e 75 vira "1 min 15 s". */
    public static String duracao(int segundos) {
        if (segundos < 60) {
            return segundos + " s";
        }
        return String.format(BRASIL, "%d min %02d s", segundos / 60, segundos % 60);
    }

    /** Data de hoje no formato que o WebService espera: aaaa-mm-dd. */
    public static String dataDeHoje() {
        return new SimpleDateFormat(FORMATO_DO_SERVIDOR, Locale.US).format(new Date());
    }

    /** "2026-12-05" vira "05/12/2026". Se o texto não for uma data, devolve o próprio texto. */
    public static String dataBrasileira(String dataDoServidor) {
        if (dataDoServidor == null || dataDoServidor.isEmpty()) {
            return "";
        }
        try {
            SimpleDateFormat leitor = new SimpleDateFormat(FORMATO_DO_SERVIDOR, Locale.US);
            leitor.setLenient(false);
            Date data = leitor.parse(dataDoServidor);
            return data == null ? dataDoServidor : new SimpleDateFormat(FORMATO_DA_TELA, BRASIL).format(data);
        } catch (ParseException erro) {
            return dataDoServidor;
        }
    }

    /**
     * Diz há quantos dias foi uma data: "hoje", "ontem" ou "há 3 dias".
     * O WebService guarda só o dia da partida, sem a hora, então esta é a precisão possível.
     *
     * @param dataDoServidor data da partida, no formato aaaa-mm-dd
     * @param hoje           data de hoje, no mesmo formato
     * @return texto vazio se alguma das datas for inválida ou se a partida estiver no futuro
     */
    public static String diaRelativo(String dataDoServidor, String hoje) {
        long dias;
        try {
            dias = ChronoUnit.DAYS.between(LocalDate.parse(dataDoServidor), LocalDate.parse(hoje));
        } catch (DateTimeParseException | NullPointerException erro) {
            return "";
        }
        if (dias < 0) {
            return "";
        }
        if (dias == 0) {
            return "hoje";
        }
        if (dias == 1) {
            return "ontem";
        }
        return "há " + dias + " dias";
    }

    /** 1.5 vira "1,5" e 2.0 vira "2": usado para mostrar o multiplicador de pontos. */
    public static String multiplicador(double valor) {
        NumberFormat formato = NumberFormat.getNumberInstance(BRASIL);
        formato.setMaximumFractionDigits(1);
        return formato.format(valor);
    }
}
