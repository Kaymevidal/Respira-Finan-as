package com.respira.financas;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class MoneyTest {

    @Test
    public void parseAceitaFormatosBrasileiros() {
        assertEquals(8640, Money.parse("86,40"));
        assertEquals(8640, Money.parse("86.40"));
        assertEquals(120000, Money.parse("1.200"));
        assertEquals(120050, Money.parse("1.200,50"));
        assertEquals(5000, Money.parse("R$ 50"));
        assertEquals(150, Money.parse("1,5"));
        assertEquals(123456789, Money.parse("1.234.567,89"));
    }

    @Test
    public void parseRecusaEntradasInvalidas() {
        assertEquals(-1, Money.parse(null));
        assertEquals(-1, Money.parse(""));
        assertEquals(-1, Money.parse("abc"));
        assertEquals(-1, Money.parse("1,234,56"));
    }

    @Test
    public void parseRecusaSinalNegativo() {
        assertEquals(-1, Money.parse("-50"));
        assertEquals(-1, Money.parse("−50"));
    }

    @Test
    public void parseAceitaOLimiteExato() {
        assertEquals(Money.MAX, Money.parse("999.999.999,99"));
    }

    @Test
    public void parseRecusaValorAcimaDoLimite() {
        // F-01: estes valores travavam o app ao estourar a soma do saldo
        assertEquals(Money.TOO_BIG, Money.parse("1.000.000.000,00"));
        assertEquals(Money.TOO_BIG, Money.parse("50000000000000000"));
        assertEquals(Money.TOO_BIG, Money.parse("92233720368547758"));
        assertEquals(Money.TOO_BIG, Money.parse("999999999999999999999999"));
    }

    @Test
    public void tooBig() {
        assertFalse(Money.tooBig(Money.MAX));
        assertTrue(Money.tooBig(Money.MAX + 1));
        assertTrue(Money.tooBig(Money.cents(1e20)));
    }

    @Test
    public void formataEmReais() {
        assertEquals("R$ 0,00", Money.brl(0));
        assertEquals("R$ 2.847,60", Money.brl(284760));
        assertEquals("− R$ 2.847,60", Money.brl(-284760));
        assertEquals("+ 1.200,00", Money.signed(120000, true));
        assertEquals("− 86,40", Money.signed(8640, false));
        assertEquals("86,40", Money.plain(8640));
        assertEquals("1200,00", Money.plain(120000));
    }

    @Test
    public void formataValoresGrandesSemPerderPrecisao() {
        // F-14: antes, a conversão para double mostrava "…999.352,00"
        assertEquals("R$ 49.999.999.999.999.999,99", Money.brl(4_999_999_999_999_999_999L));
        assertEquals("− R$ 92.233.720.368.547.758,08", Money.brl(Long.MIN_VALUE));
    }

    @Test
    public void centavosDeDouble() {
        assertEquals(29, Money.cents(0.29));
        assertEquals(1999, Money.cents(19.99));
        assertEquals(250000, Money.cents(2500));
    }
}
