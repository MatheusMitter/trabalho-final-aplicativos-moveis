package com.aplicativosmoveis.replica.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Confere os textos de pontos, tempo e data que aparecem na tela. */
public class FormatadorTest {

    @Test
    public void pontosUsamPontoComoSeparadorDeMilhar() {
        assertEquals("0", Formatador.pontos(0));
        assertEquals("950", Formatador.pontos(950));
        assertEquals("1.250", Formatador.pontos(1250));
        assertEquals("12.345", Formatador.pontos(12345));
    }

    @Test
    public void relogioMostraMinutosESegundosArredondandoParaCima() {
        assertEquals("2:00", Formatador.relogio(120_000));
        assertEquals("1:05", Formatador.relogio(65_000));
        assertEquals("1:00", Formatador.relogio(59_100));
        assertEquals("0:01", Formatador.relogio(1));
        assertEquals("0:00", Formatador.relogio(0));
        assertEquals("0:00", Formatador.relogio(-500));
    }

    @Test
    public void duracaoCurtaFicaEmSegundosELongaEmMinutos() {
        assertEquals("48 s", Formatador.duracao(48));
        assertEquals("1 min 00 s", Formatador.duracao(60));
        assertEquals("1 min 15 s", Formatador.duracao(75));
    }

    @Test
    public void dataDoServidorViraDiaMesAno() {
        assertEquals("05/12/2026", Formatador.dataBrasileira("2026-12-05"));
        assertEquals("24/11/2026", Formatador.dataBrasileira("2026-11-24"));
    }

    @Test
    public void textoQueNaoEDataVoltaComoVeio() {
        assertEquals("ontem", Formatador.dataBrasileira("ontem"));
        assertEquals("2026-13-45", Formatador.dataBrasileira("2026-13-45"));
        assertEquals("", Formatador.dataBrasileira(""));
        assertEquals("", Formatador.dataBrasileira(null));
    }

    @Test
    public void dataDeHojeSaiNoFormatoDoServidor() {
        String hoje = Formatador.dataDeHoje();

        assertEquals(10, hoje.length());
        assertEquals(hoje, hoje.replaceAll("[^0-9-]", ""));
        assertEquals('-', hoje.charAt(4));
        assertEquals('-', hoje.charAt(7));
    }

    @Test
    public void diaRelativoDizHojeOntemEHaQuantosDias() {
        assertEquals("hoje", Formatador.diaRelativo("2026-12-06", "2026-12-06"));
        assertEquals("ontem", Formatador.diaRelativo("2026-12-05", "2026-12-06"));
        assertEquals("há 2 dias", Formatador.diaRelativo("2026-12-04", "2026-12-06"));
        // Atravessa a virada do mês e a do ano.
        assertEquals("há 6 dias", Formatador.diaRelativo("2026-11-30", "2026-12-06"));
        assertEquals("há 7 dias", Formatador.diaRelativo("2026-12-28", "2027-01-04"));
    }

    @Test
    public void diaRelativoFicaVazioQuandoNaoDaParaCalcular() {
        assertEquals("", Formatador.diaRelativo("2026-12-07", "2026-12-06"));
        assertEquals("", Formatador.diaRelativo("ontem", "2026-12-06"));
        assertEquals("", Formatador.diaRelativo("", "2026-12-06"));
        assertEquals("", Formatador.diaRelativo(null, "2026-12-06"));
    }

    @Test
    public void multiplicadorUsaVirgulaSoQuandoPrecisa() {
        assertEquals("1", Formatador.multiplicador(1.0));
        assertEquals("1,5", Formatador.multiplicador(1.5));
        assertEquals("2", Formatador.multiplicador(2.0));
    }
}
