package com.respira.financas;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Cálculos sobre os dados: saldo livre, vencimentos, médias mensais e dicas. */
final class Finance {
    final Db db;
    final LocalDate today;

    Finance(Db db) {
        this.db = db;
        this.today = LocalDate.now();
    }

    static final class Due implements Comparable<Due> {
        String name;
        long amount;
        LocalDate date;
        Db.Bill bill;
        Db.Purchase purchase;

        long daysFrom(LocalDate t) {
            return ChronoUnit.DAYS.between(t, date);
        }

        @Override
        public int compareTo(Due o) {
            return date.compareTo(o.date);
        }
    }

    static LocalDate atDay(YearMonth ym, int d) {
        return ym.atDay(Math.max(1, Math.min(d, ym.lengthOfMonth())));
    }

    /** Próximo vencimento ainda não pago (pode estar no passado = atrasada). */
    static LocalDate billNextDue(Db.Bill b, LocalDate today) {
        YearMonth ym = YearMonth.from(today);
        if (b.lastPaid != null && b.lastPaid.compareTo(ym.toString()) >= 0) ym = YearMonth.parse(b.lastPaid).plusMonths(1);
        return atDay(ym, b.dueDay);
    }

    static boolean paidThisMonth(Db.Bill b, LocalDate today) {
        return b.lastPaid != null && b.lastPaid.compareTo(YearMonth.from(today).toString()) >= 0;
    }

    static LocalDate purchaseNextDue(Db.Purchase p) {
        return atDay(YearMonth.parse(p.firstMonth).plusMonths(p.paidCount), p.dueDay);
    }

    static YearMonth purchaseLastMonth(Db.Purchase p) {
        return YearMonth.parse(p.firstMonth).plusMonths(p.n - 1);
    }

    /** Contas e parcelas a pagar até a data (inclui atrasadas). */
    List<Due> dues(LocalDate until) {
        List<Due> l = new ArrayList<>();
        for (Db.Bill b : db.bills()) {
            LocalDate d = billNextDue(b, today);
            if (!d.isAfter(until)) {
                Due x = new Due();
                x.name = b.name;
                x.amount = b.amount;
                x.date = d;
                x.bill = b;
                l.add(x);
            }
        }
        for (Db.Purchase p : db.purchases(true)) {
            LocalDate d = purchaseNextDue(p);
            if (!d.isAfter(until)) {
                Due x = new Due();
                x.name = p.description + " (" + (p.paidCount + 1) + "/" + p.n + ")";
                x.amount = p.instValue;
                x.date = d;
                x.purchase = p;
                l.add(x);
            }
        }
        Collections.sort(l);
        return l;
    }

    Integer payday() {
        String v = db.mem("dia_pagamento");
        try {
            int d = v == null ? 0 : Integer.parseInt(v);
            return d >= 1 && d <= 31 ? d : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Até quando o dinheiro de hoje precisa durar: próximo pagamento ou fim do mês. */
    LocalDate horizon() {
        Integer p = payday();
        if (p == null) return today.withDayOfMonth(today.lengthOfMonth());
        LocalDate d = atDay(YearMonth.from(today), p);
        if (!d.isAfter(today)) d = atDay(YearMonth.from(today).plusMonths(1), p);
        return d;
    }

    String horizonLabel() {
        return payday() != null ? "seu próximo pagamento" : "o fim do mês";
    }

    long committed(LocalDate until) {
        long s = 0;
        for (Due d : dues(until)) s += d.amount;
        return s;
    }

    long balance() {
        return db.totalBalance();
    }

    long available() {
        return minus(balance(), committed(horizon()));
    }

    /** a - b sem dar a volta no limite do long (dados antigos podem ter valores enormes). */
    static long minus(long a, long b) {
        try {
            return Math.subtractExact(a, b);
        } catch (ArithmeticException e) {
            return b > 0 ? Long.MIN_VALUE : Long.MAX_VALUE;
        }
    }

    long daysToHorizon() {
        return Math.max(1, ChronoUnit.DAYS.between(today, horizon()));
    }

    // ------------------------------------------------------------ médias mensais

    long salary() {
        String s = db.mem("salario");
        try {
            return s == null ? -1 : Long.parseLong(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** Média dos últimos 3 meses fechados que tiveram movimento. -1 se não houver histórico. */
    long avgMonthly(String type, String kind, String category) {
        long total = 0;
        int count = 0;
        YearMonth cur = YearMonth.from(today);
        for (int i = 1; i <= 3; i++) {
            YearMonth ym = cur.minusMonths(i);
            long s = db.sum(type, kind, category, ym.atDay(1), ym.atEndOfMonth());
            if (s > 0) {
                total += s;
                count++;
            }
        }
        return count == 0 ? -1 : total / count;
    }

    boolean incomeKnown() {
        return salary() > 0 || avgMonthly("in", null, null) > 0;
    }

    long monthlyIncome() {
        long s = salary();
        if (s > 0) return s;
        long a = avgMonthly("in", null, null);
        if (a > 0) return a;
        return db.sum("in", null, null, today.withDayOfMonth(1), today);
    }

    long monthlyFixed() {
        long s = 0;
        for (Db.Bill b : db.bills()) s += b.amount;
        return s;
    }

    long monthlyInstallments() {
        long s = 0;
        for (Db.Purchase p : db.purchases(true)) s += p.instValue;
        return s;
    }

    /** Gastos do dia a dia por mês (média ou projeção do mês atual). */
    long monthlyVariable() {
        long a = avgMonthly("out", "diaria", null);
        if (a > 0) return a;
        long spent = db.sum("out", "diaria", null, today.withDayOfMonth(1), today);
        int d = today.getDayOfMonth();
        if (d < 7) return spent;
        return spent * today.lengthOfMonth() / d;
    }

    long freeMargin() {
        return monthlyIncome() - monthlyFixed() - monthlyInstallments() - monthlyVariable();
    }

    // ------------------------------------------------------------ dicas

    List<String> tips() {
        List<String> out = new ArrayList<>();
        long income = monthlyIncome(), fixed = monthlyFixed(), inst = monthlyInstallments(), var = monthlyVariable();
        long margin = income - fixed - inst - var;
        LocalDate monthStart = today.withDayOfMonth(1);

        if (!incomeKnown()) {
            out.add("Me conta quanto você ganha por mês (ex.: \"meu salário é 3000\") pra eu calcular quanto sobra de verdade.");
        } else if (margin < 0) {
            out.add("Pelo seu histórico, os gastos passam da renda em **" + Money.brl(-margin) + "** por mês. O primeiro passo é cortar pelo menos isso nos gastos do dia a dia.");
        } else {
            long g = Math.min(income / 10, margin);
            if (g > 0)
                out.add("Sobra cerca de **" + Money.brl(margin) + "** por mês. Se você separar **" + Money.brl(g) + "** assim que o pagamento cair, junta " + Money.brl(g * 12) + " em um ano.");
        }

        // categoria que cresceu
        if (today.getDayOfMonth() >= 10) {
            Map<String, Long> now = db.outByCategory(monthStart, today);
            for (Map.Entry<String, Long> e : now.entrySet()) {
                long avg = avgMonthly("out", null, e.getKey());
                if (avg <= 0) continue;
                long projected = e.getValue() * today.lengthOfMonth() / today.getDayOfMonth();
                if (projected > avg * 125 / 100) {
                    long pct = (projected - avg) * 100 / avg;
                    out.add("Os gastos com **" + e.getKey() + "** estão no ritmo de " + Money.brl(projected) + " este mês, " + pct + "% acima da sua média (" + Money.brl(avg) + ").");
                    break;
                }
            }
        }

        long subs = 0;
        for (Db.Bill b : db.bills()) if ("Assinaturas".equals(b.category)) subs += b.amount;
        if (subs > 0)
            out.add("Suas assinaturas somam **" + Money.brl(subs) + "** por mês (" + Money.brl(subs * 12) + " por ano). Vale cancelar as que você quase não usa.");

        if (income > 0 && inst * 100 / income > 30)
            out.add("As parcelas levam " + (inst * 100 / income) + "% da sua renda. Evite novas compras parceladas até algumas terminarem.");

        long[] small = db.smallExpenses(monthStart, today, 3000);
        if (small[0] >= 10)
            out.add("Você fez " + small[0] + " gastos pequenos (abaixo de R$ 30) este mês, somando **" + Money.brl(small[1]) + "**. São os que mais escapam.");

        long cost = fixed + inst + var;
        long bal = balance();
        if (cost > 0 && bal < cost * 3) {
            String months = String.format(Money.BR, "%.1f", Math.max(0, bal) / (double) cost);
            out.add("O ideal é ter uma reserva de 3 a 6 meses de custo (" + Money.brl(cost * 3) + " a " + Money.brl(cost * 6) + "). Hoje seu saldo cobre " + months + " mês(es).");
        }

        String goal = goalStatus();
        if (goal != null) out.add(goal);

        if (out.isEmpty())
            out.add("Ainda tenho pouca informação. Lance seus gastos por alguns dias que eu começo a achar padrões.");
        return out;
    }

    String goalStatus() {
        String v = db.mem("meta_valor");
        if (v == null) return null;
        long goal;
        try {
            goal = Long.parseLong(v);
        } catch (NumberFormatException e) {
            return null;
        }
        String desc = db.mem("meta_desc");
        String prazo = db.mem("meta_prazo");
        StringBuilder sb = new StringBuilder("Sua meta: juntar **" + Money.brl(goal) + "**" + (desc != null ? " para " + desc : ""));
        if (prazo != null) {
            YearMonth end = YearMonth.parse(prazo);
            long months = Math.max(1, ChronoUnit.MONTHS.between(YearMonth.from(today), end));
            sb.append(" até ").append(Money.monthName(end)).append(". Isso pede ").append(Money.brl(goal / months)).append(" por mês");
            long margin = freeMargin();
            if (incomeKnown()) sb.append(margin >= goal / months ? ", e cabe no que sobra hoje." : ", mais do que sobra hoje (" + Money.brl(Math.max(0, margin)) + ").");
            else sb.append(".");
        } else sb.append(".");
        return sb.toString();
    }
}
