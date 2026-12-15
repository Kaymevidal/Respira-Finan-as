package com.respira.financas;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.time.YearMonth;

import org.junit.Test;

/** Datas de vencimento de contas fixas e parcelas. */
public class FinanceDatesTest {

    private static Db.Bill bill(int dueDay, String lastPaid) {
        Db.Bill b = new Db.Bill();
        b.dueDay = dueDay;
        b.lastPaid = lastPaid;
        return b;
    }

    @Test
    public void contaNaoPagaVenceNesteMes() {
        LocalDate hoje = LocalDate.of(2026, 12, 14);
        assertEquals(LocalDate.of(2026, 12, 20), Finance.billNextDue(bill(20, "2026-11"), hoje));
        assertFalse(Finance.paidThisMonth(bill(20, "2026-11"), hoje));
    }

    @Test
    public void contaPagaVaiParaOProximoMes() {
        LocalDate hoje = LocalDate.of(2026, 12, 14);
        assertEquals(LocalDate.of(2027, 1, 10), Finance.billNextDue(bill(10, "2026-12"), hoje));
        assertTrue(Finance.paidThisMonth(bill(10, "2026-12"), hoje));
    }

    @Test
    public void contaAtrasadaNesteMesFicaNoPassado() {
        LocalDate hoje = LocalDate.of(2026, 12, 14);
        assertEquals(LocalDate.of(2026, 12, 5), Finance.billNextDue(bill(5, "2026-11"), hoje));
    }

    @Test
    public void dia31EmFevereiroCaiNoUltimoDia() {
        assertEquals(LocalDate.of(2027, 2, 28), Finance.atDay(YearMonth.of(2027, 2), 31));
        assertEquals(LocalDate.of(2028, 2, 29), Finance.atDay(YearMonth.of(2028, 2), 31));
        assertEquals(LocalDate.of(2026, 4, 30), Finance.billNextDue(bill(31, "2026-03"), LocalDate.of(2026, 4, 2)));
    }

    @Test
    public void proximaParcela() {
        Db.Purchase p = new Db.Purchase();
        p.firstMonth = "2026-08";
        p.n = 10;
        p.dueDay = 17;
        p.paidCount = 4;
        assertEquals(LocalDate.of(2026, 12, 17), Finance.purchaseNextDue(p));
        assertEquals(YearMonth.of(2027, 5), Finance.purchaseLastMonth(p));
        assertEquals(6 * p.instValue, p.remaining());
    }

    @Test
    public void subtracaoNaoDaAVolta() {
        assertEquals(500, Finance.minus(1000, 500));
        assertEquals(-500, Finance.minus(0, 500));
        assertEquals(Long.MIN_VALUE, Finance.minus(Long.MIN_VALUE, 193480));
        assertEquals(Long.MAX_VALUE, Finance.minus(Long.MAX_VALUE, -1));
    }

    @Test
    public void compraQuitada() {
        Db.Purchase p = new Db.Purchase();
        p.n = 3;
        p.paidCount = 3;
        p.instValue = 10000;
        assertTrue(p.done());
        assertEquals(0, p.remaining());
    }
}
