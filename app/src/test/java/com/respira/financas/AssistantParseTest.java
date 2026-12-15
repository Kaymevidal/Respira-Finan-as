package com.respira.financas;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import java.util.List;

import org.junit.Test;

/** Interpretação de frases do chat: números, valores, parcelas, juros e categorias. */
public class AssistantParseTest {

    private static List<Assistant.Num> nums(String frase) {
        return Assistant.numbers(Assistant.norm(frase));
    }

    private static double amount(String frase) {
        Assistant.Num n = Assistant.first(nums(frase), "amount");
        assertNotNull("sem valor em: " + frase, n);
        return n.v;
    }

    @Test
    public void valoresSimples() {
        assertEquals(32, amount("gastei 32 no almoço"), 0.001);
        assertEquals(86.40, amount("gastei 86,40 no mercado São Judas"), 0.001);
        assertEquals(99.90, amount("conta fixa internet 99,90 vence dia 10"), 0.001);
        assertEquals(1500, amount("recebi 1500 do freela"), 0.001);
    }

    @Test
    public void valoresPorExtenso() {
        assertEquals(2500, amount("gastei dois mil e quinhentos"), 0.001);
        assertEquals(50, amount("paguei cinquenta reais de uber"), 0.001);
    }

    @Test
    public void milDepoisDeNumero() {
        // regressão: "3 mil" era lido como 3 e 1000
        assertEquals(3000, amount("comprei uma geladeira de 3 mil em 10x"), 0.001);
    }

    @Test
    public void parcelas() {
        List<Assistant.Num> l = nums("comprei uma TV de 2400 em 12x");
        assertEquals(2400, Assistant.first(l, "amount").v, 0.001);
        assertEquals(12, Assistant.first(l, "count").v, 0.001);
    }

    @Test
    public void jurosPorCento() {
        // regressão: "por cento" virava o número 100 e os juros eram ignorados
        List<Assistant.Num> l = nums("vale a pena parcelar um celular de 2400 em 12x com juros de 2 por cento?");
        assertEquals(2400, Assistant.first(l, "amount").v, 0.001);
        assertEquals(12, Assistant.first(l, "count").v, 0.001);
        assertEquals(2, Assistant.first(l, "rate").v, 0.001);
        assertEquals(1, countKind(l, "amount"));
    }

    @Test
    public void jurosComSimbolo() {
        assertEquals(2, Assistant.first(nums("celular de 2400 em 12x com juros de 2%"), "rate").v, 0.001);
    }

    @Test
    public void diaDoVencimento() {
        assertEquals(10, Assistant.first(nums("conta fixa internet 99,90 vence dia 10"), "day").v, 0.001);
    }

    @Test
    public void semNumero() {
        assertNull(Assistant.first(nums("quanto posso gastar hoje?"), "amount"));
    }

    @Test
    public void valorGiganteEDetectavel() {
        // F-01: o assistente recusa valores acima do limite
        double v = amount("gastei 50000000000000000 no mercado");
        assertEquals(true, Money.tooBig(Money.cents(v)));
    }

    @Test
    public void categorias() {
        assertEquals("Transporte", Assistant.guessCategory(Assistant.norm("paguei 23,50 de uber")));
        assertEquals("Mercado", Assistant.guessCategory(Assistant.norm("gastei 86 no mercado")));
    }

    private static int countKind(List<Assistant.Num> l, String kind) {
        int c = 0;
        for (Assistant.Num n : l) if (n.kind.equals(kind)) c++;
        return c;
    }
}
