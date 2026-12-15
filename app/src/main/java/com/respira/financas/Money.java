package com.respira.financas;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Locale;

/** Valores em centavos (long) e formatação em reais. */
final class Money {
    static final Locale BR = new Locale("pt", "BR");
    private static final DecimalFormat F;
    private static final String[] MONTHS = {"janeiro", "fevereiro", "março", "abril", "maio", "junho",
            "julho", "agosto", "setembro", "outubro", "novembro", "dezembro"};
    private static final String[] MONTHS_SHORT = {"jan", "fev", "mar", "abr", "mai", "jun",
            "jul", "ago", "set", "out", "nov", "dez"};
    private static final String[] WEEKDAYS = {"Segunda", "Terça", "Quarta", "Quinta", "Sexta", "Sábado", "Domingo"};

    static {
        DecimalFormatSymbols s = new DecimalFormatSymbols(BR);
        s.setDecimalSeparator(',');
        s.setGroupingSeparator('.');
        F = new DecimalFormat("#,##0.00", s);
    }

    private Money() {}

    /** Maior valor aceito num lançamento: R$ 999.999.999,99. Evita estouro nas somas. */
    static final long MAX = 99_999_999_999L;
    /** Retorno de {@link #parse} quando o valor passa de {@link #MAX}. */
    static final long TOO_BIG = -2;
    static final String MAX_LABEL = "R$ 999.999.999,99";

    /** 284760 -> "2.847,60" (sem sinal). Exato para qualquer long. */
    static String num(long cents) {
        BigDecimal v = BigDecimal.valueOf(cents).abs().movePointLeft(2);
        synchronized (F) {
            return F.format(v);
        }
    }

    /** 284760 -> "R$ 2.847,60"; negativo -> "− R$ 2.847,60". */
    static String brl(long cents) {
        return (cents < 0 ? "− " : "") + "R$ " + num(cents);
    }

    static String signed(long cents, boolean in) {
        return (in ? "+ " : "− ") + num(cents);
    }

    /** Valor para campo de edição: 8640 -> "86,40". */
    static String plain(long cents) {
        if (cents <= 0) return "";
        return num(cents).replace(".", "");
    }

    /**
     * Aceita "86,40", "1.200", "1.200,50", "86.40", "R$ 50".
     * Retorna -1 se inválido (inclui sinal de menos) e {@link #TOO_BIG} se passar de {@link #MAX}.
     */
    static long parse(String raw) {
        if (raw == null) return -1;
        if (raw.trim().startsWith("-") || raw.trim().startsWith("−")) return -1;
        String s = raw.replaceAll("[^0-9,.]", "");
        if (s.isEmpty()) return -1;
        if (s.contains(",")) {
            s = s.replace(".", "").replace(',', '.');
            if (s.indexOf('.') != s.lastIndexOf('.')) return -1;
        } else {
            int dot = s.lastIndexOf('.');
            if (dot >= 0 && (s.length() - dot - 1 == 3 || s.indexOf('.') != dot)) s = s.replace(".", "");
        }
        try {
            BigDecimal v = new BigDecimal(s).multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP);
            if (v.compareTo(BigDecimal.valueOf(MAX)) > 0) return TOO_BIG;
            return v.longValueExact();
        } catch (Exception e) {
            return -1;
        }
    }

    static boolean tooBig(long cents) {
        return cents > MAX;
    }

    static long cents(double reais) {
        return Math.round(reais * 100);
    }

    static String ddMM(LocalDate d) {
        return String.format(BR, "%02d/%02d", d.getDayOfMonth(), d.getMonthValue());
    }

    static String monthName(YearMonth ym) {
        return MONTHS[ym.getMonthValue() - 1];
    }

    static String monthYear(YearMonth ym) {
        String m = MONTHS[ym.getMonthValue() - 1];
        return Character.toUpperCase(m.charAt(0)) + m.substring(1) + " " + ym.getYear();
    }

    static String mmYYYY(YearMonth ym) {
        return String.format(BR, "%02d/%d", ym.getMonthValue(), ym.getYear());
    }

    /** "Segunda, 28 set" */
    static String weekdayLabel(LocalDate d) {
        return WEEKDAYS[d.getDayOfWeek().getValue() - 1] + ", " + d.getDayOfMonth() + " " + MONTHS_SHORT[d.getMonthValue() - 1];
    }

    /** "Hoje", "Ontem" ou "Seg, 07 dez" */
    static String dayLabel(LocalDate d) {
        LocalDate today = LocalDate.now();
        if (d.equals(today)) return "Hoje";
        if (d.equals(today.minusDays(1))) return "Ontem";
        if (d.equals(today.plusDays(1))) return "Amanhã";
        String w = WEEKDAYS[d.getDayOfWeek().getValue() - 1].substring(0, 3);
        return w + ", " + String.format(BR, "%02d", d.getDayOfMonth()) + " " + MONTHS_SHORT[d.getMonthValue() - 1];
    }

    static String longDate(LocalDate d) {
        String p = d.equals(LocalDate.now()) ? "Hoje, " : d.equals(LocalDate.now().minusDays(1)) ? "Ontem, " : "";
        return p + d.getDayOfMonth() + " de " + MONTHS[d.getMonthValue() - 1] + (d.getYear() != LocalDate.now().getYear() ? " de " + d.getYear() : "");
    }

    static int monthIndex(String word) {
        for (int i = 0; i < MONTHS.length; i++) {
            String m = MONTHS[i].replace("ç", "c");
            if (m.equals(word)) return i + 1;
        }
        return -1;
    }
}
