package com.respira.financas;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Assistente local (sem internet, sem API). Entende frases em português por regras,
 * propõe lançamentos para o usuário confirmar e usa os dados do app como memória.
 */
final class Assistant {

    static final class Proposal {
        static final int TX = 1, BILL = 2, PURCHASE = 3, PAY_BILL = 4, PAY_INST = 5;
        int kind;
        Db.Tx tx;
        Db.Bill bill;
        Db.Purchase purchase;
        String title;
        String subtitle;
        long amount;
        String category;
        boolean income;
    }

    static final class Reply {
        final List<String> texts = new ArrayList<>();
        Proposal proposal;

        Reply say(String s) {
            texts.add(s);
            return this;
        }
    }

    static final String[] OUT_CATS = {"Mercado", "Alimentação", "Transporte", "Casa", "Saúde", "Assinaturas",
            "Lazer", "Compras", "Educação", "Dívidas", "Outros"};
    static final String[] IN_CATS = {"Salário", "Trabalho extra", "Vendas", "Transferência", "Reembolso", "Entrada"};

    private static final String[][] CAT_WORDS = {
            {"Mercado", "mercado", "supermercado", "feira", "hortifruti", "acougue", "padaria", "atacadao", "assai", "carrefour", "sacolao", "atacado"},
            {"Alimentação", "ifood", "lanche", "almoco", "jantar", "restaurante", "pizza", "hamburguer", "cafe", "comida", "delivery", "marmita", "sorvete", "acai", "bar", "cerveja", "lanchonete", "pastel", "salgado"},
            {"Transporte", "uber", "99", "taxi", "gasolina", "combustivel", "etanol", "alcool", "posto", "onibus", "metro", "trem", "estacionamento", "pedagio", "passagem", "oficina", "mecanico", "bilhete", "moto", "carro"},
            {"Casa", "aluguel", "condominio", "luz", "energia", "agua", "gas", "internet", "iptu", "faxina", "diarista", "moveis", "reforma", "enel", "sabesp", "cemig", "copel", "light", "casa"},
            {"Saúde", "farmacia", "remedio", "remedios", "medico", "consulta", "dentista", "exame", "hospital", "drogaria", "psicologo", "terapia", "plano de saude", "saude"},
            {"Assinaturas", "netflix", "spotify", "amazon prime", "prime video", "disney", "hbo", "youtube premium", "deezer", "globoplay", "icloud", "google one", "assinatura", "academia", "smartfit", "plano de celular", "streaming"},
            {"Lazer", "cinema", "show", "viagem", "passeio", "jogo", "game", "steam", "balada", "ingresso", "festa", "hotel", "lazer"},
            {"Compras", "roupa", "roupas", "tenis", "sapato", "shopping", "presente", "eletronico", "celular", "geladeira", "tv", "televisao", "notebook", "shein", "shopee", "mercado livre", "magalu", "amazon", "fogao", "maquina de lavar", "sofa", "cama", "computador"},
            {"Educação", "curso", "faculdade", "escola", "livro", "livros", "material escolar", "apostila", "mensalidade escolar"},
            {"Dívidas", "fatura", "cartao", "emprestimo", "financiamento", "boleto", "parcela", "divida"},
    };

    private static final Map<String, Integer> NUM = new HashMap<>();

    static {
        String[] w = {"um:1", "uma:1", "dois:2", "duas:2", "tres:3", "quatro:4", "cinco:5", "seis:6", "sete:7", "oito:8",
                "nove:9", "dez:10", "onze:11", "doze:12", "treze:13", "quatorze:14", "catorze:14", "quinze:15", "dezesseis:16",
                "dezessete:17", "dezoito:18", "dezenove:19", "vinte:20", "trinta:30", "quarenta:40", "cinquenta:50",
                "sessenta:60", "setenta:70", "oitenta:80", "noventa:90", "cem:100", "cento:100", "duzentos:200", "duzentas:200",
                "trezentos:300", "trezentas:300", "quatrocentos:400", "quinhentos:500", "seiscentos:600", "setecentos:700",
                "oitocentos:800", "novecentos:900", "mil:1000"};
        for (String s : w) {
            String[] p = s.split(":");
            NUM.put(p[0], Integer.parseInt(p[1]));
        }
    }

    private static final Set<String> VERBS = set("gastei", "gasto", "gastar", "paguei", "pago", "pagar", "comprei", "compro", "comprar",
            "torrei", "saiu", "debitou", "transferi", "mandei", "fiz", "recebi", "ganhei", "entrou", "caiu", "depositaram",
            "depositei", "vendi", "cadastra", "cadastrar", "cadastre", "adiciona", "adicionar", "adicione", "coloca", "colocar",
            "coloque", "anota", "anotar", "anote", "registra", "registrar", "registre", "lanca", "lancar", "lance", "parcelei",
            "quitei", "foi", "peguei", "parcelar", "parcelo", "financiar", "comprando", "financiei", "botei", "inclui", "incluir");
    private static final Set<String> PREPS = set("no", "na", "nos", "nas", "em", "com", "de", "do", "da", "dos", "das", "pro", "pra", "para", "pelo", "pela");
    private static final Set<String> ARTICLES = set("o", "a", "os", "as", "um", "uma", "uns", "umas", "meu", "minha", "meus", "minhas", "esse", "essa", "aquele", "aquela");
    private static final Set<String> FILLER = set("agora", "hoje", "ontem", "anteontem", "reais", "real", "centavos", "centavo",
            "conto", "contos", "pila", "mais", "ai", "aqui", "entao", "tipo", "so", "ja", "e", "eu", "que", "valor", "total",
            "gasto", "gastos", "conta", "fixa", "fixo", "mensal", "todo", "toda", "mes", "vence", "vencimento", "dia", "dias",
            "parcela", "parcelas", "parcelado", "parcelada", "vezes", "vez", "x", "sem", "juros", "nova", "novo", "por",
            "favor", "acabei", "mim", "pra", "isso", "#n");
    private static final Set<String> STOP = set("agora", "hoje", "ontem", "anteontem", "vence", "vencimento", "todo", "toda",
            "que", "porque", "pois", "e", "mas", "dia");

    private final Db db;
    private Db.Bill pendingBill;

    Assistant(Db db) {
        this.db = db;
    }

    // =====================================================================================
    // texto
    // =====================================================================================

    private static Set<String> set(String... s) {
        return new HashSet<>(Arrays.asList(s));
    }

    static String basic(String s) {
        return Normalizer.normalize(s.toLowerCase(Money.BR), Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
    }

    static String norm(String s) {
        String n = basic(s);
        n = n.replace("r$", " r$ ");
        n = n.replaceAll("[^a-z0-9$%,.\\s]", " ");
        n = n.replaceAll("(?<!\\d)[.,]|[.,](?!\\d)", " ");
        n = wordsToNumbers(n);
        return n.replaceAll("\\s+", " ").trim();
    }

    static String wordsToNumbers(String s) {
        String[] t = s.trim().split("\\s+");
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < t.length) {
            boolean afterDigit = i > 0 && (t[i - 1].matches("[\\d.,]+") && t[i].equals("mil") || t[i - 1].equals("por") && t[i].equals("cento"));
            if (!NUM.containsKey(t[i]) || afterDigit) {
                out.append(t[i]).append(' ');
                i++;
                continue;
            }
            long total = 0, cur = 0;
            boolean onlyOne = true;
            int last = i, j = i;
            while (j < t.length) {
                String w = t[j];
                if (NUM.containsKey(w)) {
                    int v = NUM.get(w);
                    if (v == 1000) {
                        total += (cur == 0 ? 1 : cur) * 1000;
                        cur = 0;
                    } else cur += v;
                    if (!w.equals("um") && !w.equals("uma")) onlyOne = false;
                    last = j;
                    j++;
                } else if (w.equals("e") && j + 1 < t.length && NUM.containsKey(t[j + 1]) && j > i) {
                    j++;
                } else break;
            }
            String next = last + 1 < t.length ? t[last + 1] : "";
            boolean unit = next.matches("reais|real|mil|vezes|vez|x|parcelas|parcela|conto|contos|centavos|%|por|meses|mes|dias");
            boolean afterDia = i > 0 && t[i - 1].equals("dia");
            if (onlyOne && !unit && !afterDia) {
                out.append(t[i]).append(' ');
                i++;
                continue;
            }
            out.append(total + cur).append(' ');
            i = last + 1;
        }
        return out.toString();
    }

    static final class Num {
        double v;
        int s, e;
        String kind; // amount | count | day | rate | period
    }

    private static final Pattern NUMP = Pattern.compile(
            "(\\d{1,3}(?:\\.\\d{3})+(?:,\\d{1,2})?|\\d+(?:[.,]\\d{1,2})?)(\\s*mil\\b)?(?:\\s*(?:reais|real|contos?|pila)\\b)?(?:\\s*e\\s*(\\d{1,2})\\s*centavos?)?");

    static List<Num> numbers(String t) {
        List<Num> l = new ArrayList<>();
        Matcher m = NUMP.matcher(t);
        while (m.find()) {
            String raw = m.group(1);
            double v;
            try {
                if (raw.contains(",")) v = Double.parseDouble(raw.replace(".", "").replace(',', '.'));
                else if (raw.matches("\\d{1,3}(\\.\\d{3})+")) v = Double.parseDouble(raw.replace(".", ""));
                else v = Double.parseDouble(raw);
            } catch (NumberFormatException e) {
                continue;
            }
            if (m.group(2) != null) v *= 1000;
            if (m.group(3) != null) v += Integer.parseInt(m.group(3)) / 100.0;
            Num n = new Num();
            n.v = v;
            n.s = m.start();
            n.e = m.end();
            String after = t.substring(m.end());
            String before = t.substring(0, m.start());
            if (after.matches("^\\s*(x|vezes|vez|parcelas?|prestacoes|prestacao)\\b.*") || after.startsWith("x")) n.kind = "count";
            else if (after.matches("^\\s*(%|por cento|porcento).*")) n.kind = "rate";
            else if (before.matches(".*\\bdia\\s*$")) n.kind = "day";
            else if (after.matches("^\\s*(dias?|meses|mes|anos?|semanas?)\\b.*")) n.kind = "period";
            else n.kind = "amount";
            l.add(n);
        }
        return l;
    }

    static Num first(List<Num> l, String kind) {
        for (Num n : l) if (n.kind.equals(kind)) return n;
        return null;
    }

    static boolean has(String t, String alternatives) {
        return Pattern.compile("\\b(" + alternatives + ")\\b").matcher(t).find();
    }

    static boolean containsWord(String t, String w) {
        return (" " + t + " ").contains(" " + w + " ");
    }

    private static Map<String, String> origMap(String raw) {
        Map<String, String> m = new HashMap<>();
        for (String w : raw.split("[^\\p{L}\\p{N}]+")) {
            if (w.isEmpty()) continue;
            m.put(basic(w), w.length() <= 4 && w.length() >= 2 && w.equals(w.toUpperCase(Money.BR)) && !w.matches("\\d+") ? w : w.toLowerCase(Money.BR));
        }
        return m;
    }

    private static String capitalize(List<String> words, Map<String, String> orig) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < words.size(); i++) {
            String w = words.get(i);
            String o = orig.containsKey(w) ? orig.get(w) : w;
            if (i > 0 && PREPS.contains(w)) sb.append(o);
            else if (o.length() <= 3 && o.matches("[a-z0-9]+") && PREPS.contains(o) && !o.matches("\\d+") && i > 0) sb.append(o);
            else sb.append(Character.toUpperCase(o.charAt(0))).append(o.substring(1));
            if (i < words.size() - 1) sb.append(' ');
        }
        return sb.toString();
    }

    /** Extrai a descrição ("gastei 86,40 no mercado são judas agora" -> "Mercado São Judas"). */
    static String describe(String t, Set<String> extra, Map<String, String> orig) {
        String s = t.replaceAll("\\b(no|na|pelo|pela|via|em|com) (pix|debito|credito|cartao de credito|cartao de debito|dinheiro|especie)\\b", " ")
                .replaceAll("\\b\\d+\\s*x\\b", " ")
                .replace("r$", " ")
                .replaceAll("\\d+([.,]\\d+)*(\\s*mil\\b)?", " #n ")
                .replaceAll("\\s+", " ").trim();
        if (s.isEmpty()) return "";
        String[] tok = s.split(" ");
        int verb = -1;
        for (int i = 0; i < tok.length; i++)
            if (VERBS.contains(tok[i])) {
                verb = i;
                break;
            }
        int start = verb + 1;
        List<String> b = new ArrayList<>();
        for (int i = start; i < tok.length; i++) {
            String w = tok[i];
            if (PREPS.contains(w)) break;
            if (w.equals("#n") || STOP.contains(w)) {
                if (!b.isEmpty()) break;
                continue;
            }
            if (ARTICLES.contains(w) || FILLER.contains(w) || extra.contains(w) || VERBS.contains(w)) continue;
            b.add(w);
        }
        List<String> a = new ArrayList<>();
        boolean afterPrep = false;
        for (int k = start; k < tok.length; k++) {
            String w = tok[k];
            if (!afterPrep) {
                if (PREPS.contains(w)) afterPrep = true;
                continue;
            }
            if (w.equals("#n") || STOP.contains(w)) {
                if (!a.isEmpty()) break;
                continue;
            }
            if (PREPS.contains(w) || ARTICLES.contains(w)) {
                if (!a.isEmpty()) a.add(w);
                continue;
            }
            if (FILLER.contains(w) || extra.contains(w) || VERBS.contains(w)) {
                if (!a.isEmpty()) break;
                continue;
            }
            a.add(w);
        }
        while (!a.isEmpty() && (PREPS.contains(a.get(a.size() - 1)) || ARTICLES.contains(a.get(a.size() - 1))))
            a.remove(a.size() - 1);
        List<String> pick = !b.isEmpty() ? b : a;
        if (pick.isEmpty()) return "";
        if (pick.size() > 5) pick = new ArrayList<>(pick.subList(0, 5));
        return capitalize(pick, orig);
    }

    static String guessCategory(String t) {
        for (String[] row : CAT_WORDS)
            for (int i = 1; i < row.length; i++)
                if (row[i].contains(" ") && containsWord(t, row[i])) return row[0];
        for (String[] row : CAT_WORDS)
            for (int i = 1; i < row.length; i++)
                if (containsWord(t, row[i])) return row[0];
        return "Outros";
    }

    static String incomeCategory(String t) {
        if (has(t, "salario|holerite|pagamento do mes|adiantamento|vale")) return "Salário";
        if (has(t, "freela|freelance|servico|bico|job|trabalho|extra|comissao")) return "Trabalho extra";
        if (has(t, "vendi|venda|vendas")) return "Vendas";
        if (has(t, "reembolso|devolveram|estorno|devolucao|cashback")) return "Reembolso";
        if (has(t, "pix|transferencia|mandaram|me pagou|me pagaram|depositaram")) return "Transferência";
        return "Entrada";
    }

    private Db.Account matchAccount(String t) {
        Db.Account best = null;
        for (Db.Account acc : db.accounts()) {
            String n = basic(acc.name).trim();
            if (n.length() >= 2 && containsWord(t, n) && (best == null || n.length() > basic(best.name).length())) best = acc;
        }
        return best;
    }

    private static Set<String> words(String s) {
        return new HashSet<>(Arrays.asList(basic(s).split("[^a-z0-9]+")));
    }

    private static List<String> significant(String name) {
        List<String> l = new ArrayList<>();
        for (String w : basic(name).split("[^a-z0-9]+"))
            if (w.length() >= 3 && !w.equals("conta") && !PREPS.contains(w) && !ARTICLES.contains(w)) l.add(w);
        return l;
    }

    private Db.Bill matchBill(String t) {
        for (Db.Bill b : db.bills()) {
            List<String> sig = significant(b.name);
            if (sig.isEmpty()) continue;
            boolean all = true;
            for (String w : sig) if (!containsWord(t, w)) all = false;
            if (all) return b;
        }
        return null;
    }

    private Db.Purchase matchPurchase(String t) {
        for (Db.Purchase p : db.purchases(true))
            for (String w : significant(p.description)) if (containsWord(t, w)) return p;
        return null;
    }

    static LocalDate dateFrom(String t, List<Num> nums) {
        LocalDate d = LocalDate.now();
        if (containsWord(t, "anteontem")) return d.minusDays(2);
        if (containsWord(t, "ontem")) return d.minusDays(1);
        Num day = first(nums, "day");
        if (day != null && day.v >= 1 && day.v <= 31) {
            YearMonth ym = YearMonth.from(d);
            LocalDate x = Finance.atDay(ym, (int) day.v);
            if (x.isAfter(d)) x = Finance.atDay(ym.minusMonths(1), (int) day.v);
            return x;
        }
        return d;
    }

    private static String nowTime() {
        LocalTime n = LocalTime.now();
        return String.format(Money.BR, "%02d:%02d", n.getHour(), n.getMinute());
    }

    // =====================================================================================
    // entrada principal
    // =====================================================================================

    Reply handle(String input) {
        String raw = Normalizer.normalize(input.trim(), Normalizer.Form.NFC);
        String t = norm(raw);
        Reply r = new Reply();
        if (t.isEmpty()) return help(r);
        Map<String, String> orig = origMap(raw);
        List<Num> nums = numbers(t);
        Num amount = first(nums, "amount");
        for (Num x : nums) {
            if ("amount".equals(x.kind) && Money.tooBig(Money.cents(x.v)))
                return r.say("Esse valor passa do limite do app (" + Money.MAX_LABEL + "). Confere o número e me fala de novo?");
        }

        // resposta a uma pergunta pendente (dia do vencimento)
        if (pendingBill != null) {
            Db.Bill b = pendingBill;
            pendingBill = null;
            Num d = first(nums, "day");
            if (d == null && nums.size() == 1 && nums.get(0).v >= 1 && nums.get(0).v <= 31 && nums.get(0).v == Math.floor(nums.get(0).v)) d = nums.get(0);
            if (d != null) {
                b.dueDay = (int) d.v;
                return billProposal(r, b);
            }
        }

        // 1. anotações livres
        boolean noteCmd = t.matches("^(por favor )?(lembre|lembra|lembrar|lembre se|guarda|guarde|memoriza|memorize)\\b.*")
                || (t.matches("^(por favor )?(anota|anote|salva|salve)\\b.*") && (has(t, "que") || amount == null));
        if (noteCmd) {
            String note = raw.replaceFirst("(?iu)^\\s*(por favor\\s+)?(lembr\\S*|anot\\S*|guard\\S*|memoriz\\S*|salv\\S*)(\\s+(a[ií]|isso|pra mim|-se|se))?(\\s+(de\\s+)?que)?[\\s:,]*", "").trim();
            if (note.isEmpty()) return r.say("O que você quer que eu guarde?");
            note = Character.toUpperCase(note.charAt(0)) + note.substring(1);
            db.addNote(note);
            r.say("Guardei: \"" + note + "\". Você vê tudo o que eu sei em Ajustes › Memória do assistente.");
            if (has(t, "pagar|vence|boleto|conta")) r.say("Se for uma conta que se repete, cadastre como conta fixa pra eu te avisar antes do vencimento. Ex.: \"conta fixa academia 99,90 vence dia 10\".");
            return r;
        }

        // 2. nome
        Matcher nm = Pattern.compile("\\b(me chamo|meu nome e|pode me chamar de|sou o|sou a)\\s+([a-z]+)").matcher(t);
        if (nm.find() && !has(t, "salario|ganho|recebo")) {
            String n = orig.containsKey(nm.group(2)) ? orig.get(nm.group(2)) : nm.group(2);
            n = Character.toUpperCase(n.charAt(0)) + n.substring(1);
            db.setMem("nome", n);
            return r.say("Prazer, " + n + "! Vou te chamar assim.");
        }

        // 3. meta
        if (has(t, "meta|objetivo|quero juntar|quero guardar|quero economizar|preciso juntar|vou juntar|quero poupar") && amount != null
                && !has(t, "parcelar|parcela|vale a pena|compensa")) {
            return goal(r, t, nums, amount, orig);
        }

        // 4. salário e dia do pagamento
        boolean salaryCtx = has(t, "meu salario|minha renda|ganho|recebo|salario e|renda e|pagamento cai|salario cai|dia do pagamento|dia de pagamento|dia do salario|recebo por mes|ganho por mes")
                && !has(t, "recebi|ganhei|caiu|entrou|depositaram");
        if (salaryCtx) {
            Num day = first(nums, "day");
            StringBuilder sb = new StringBuilder();
            if (amount != null) {
                db.setMem("salario", String.valueOf(Money.cents(amount.v)));
                sb.append("Anotado: sua renda é **").append(Money.brl(Money.cents(amount.v))).append("** por mês. ");
            }
            if (day != null && day.v >= 1 && day.v <= 31) {
                db.setMem("dia_pagamento", String.valueOf((int) day.v));
                sb.append("Você recebe todo dia **").append((int) day.v).append("**. ");
            }
            if (sb.length() > 0) {
                Finance f = new Finance(db);
                sb.append("Agora eu calculo o que sobra até ").append(f.horizonLabel()).append(" (").append(Money.ddMM(f.horizon())).append(").");
                return r.say(sb.toString().trim());
            }
        }

        // 5. o que você sabe
        if (has(t, "o que voce sabe|que voce sabe|sua memoria|minha memoria|lembra de mim|o que voce lembra|o que sabe sobre mim")) {
            return memorySummary(r);
        }

        // 6. conselho de parcelamento / compra
        boolean adviceCtx = has(t, "parcelar|parcelo|parcelando|parcelamento|vale a pena|compensa|posso comprar|devo comprar|consigo comprar|da pra comprar|cabe no|cabe na|cabe em|consigo pagar|financiar|quero comprar|pensando em comprar|estou pensando|to pensando")
                && !t.matches("^(comprei|parcelei|paguei|financiei)\\b.*");
        if (adviceCtx) return advice(r, t, nums, orig);

        // 7. perguntas
        boolean question = t.matches("^(quanto|quantos|quantas|qual|quais|o que|oque|como|quando|onde|me mostra|mostra|mostrar|ver|lista|listar|me da|me de|me fala|fala|resumo|tem|tenho|cade|e o|e a|me diz|diz)\\b.*")
                || raw.endsWith("?");
        if (question || amount == null) {
            Reply q = query(t);
            if (q != null) return q;
        }

        // 8. pagamento de conta fixa ou parcela
        if (has(t, "paguei|pago|quitei|pagamos")) {
            Db.Purchase p = matchPurchase(t);
            if (p != null && has(t, "parcela|prestacao|parcelas")) return payInstProposal(r, p, amount);
            Db.Bill b = matchBill(t);
            if (b != null) return payBillProposal(r, b, amount, t, nums);
        }

        // 9. compra parcelada
        Num count = first(nums, "count");
        if (count != null && count.v >= 2 && has(t, "comprei|parcelei|compra|fiz|financiei|peguei|parcelado|parcelada")) {
            return purchaseProposal(r, t, nums, count, orig);
        }

        // 10. conta fixa
        if (has(t, "conta fixa|gasto fixo|todo mes|todos os meses|mensalidade|mensal|vence dia|vencimento|assinatura|cadastra|cadastrar|cadastre|nova conta|conta de")
                && amount != null && !has(t, "gastei|paguei|recebi")) {
            Db.Bill b = new Db.Bill();
            b.name = describe(t, new HashSet<>(), orig);
            b.amount = Money.cents(amount.v);
            b.category = guessCategory(t);
            if (b.category.equals("Outros") || b.category.equals("Dívidas") && !has(t, "fatura|emprestimo|financiamento"))
                b.category = has(t, "assinatura|mensalidade") ? "Assinaturas" : "Casa";
            if (b.name.isEmpty()) b.name = b.category;
            Num day = first(nums, "day");
            if (day == null) {
                pendingBill = b;
                return r.say("Em que dia do mês vence " + b.name + "?");
            }
            b.dueDay = (int) Math.max(1, Math.min(31, day.v));
            return billProposal(r, b);
        }

        // 11. entrada
        if (amount != null && has(t, "recebi|ganhei|entrou|caiu|depositaram|vendi|me pagaram|me pagou|recebimento|reembolso|cashback")) {
            return txProposal(r, t, nums, amount, orig, true);
        }

        // 12. gasto
        if (amount != null) return txProposal(r, t, nums, amount, orig, false);

        Reply q = query(t);
        if (q != null) return q;
        return help(r);
    }

    // =====================================================================================
    // propostas (nada é salvo sem confirmação)
    // =====================================================================================

    private Reply txProposal(Reply r, String t, List<Num> nums, Num amount, Map<String, String> orig, boolean in) {
        Db.Tx tx = new Db.Tx();
        tx.type = in ? "in" : "out";
        tx.amount = Money.cents(amount.v);
        Db.Account acc = matchAccount(t);
        tx.accountId = acc != null ? acc.id : db.defaultAccountId();
        Set<String> extra = acc != null ? words(acc.name) : new HashSet<>();
        String desc = describe(t, extra, orig);
        tx.category = in ? incomeCategory(t) : guessCategory(t);
        if (!in && tx.category.equals("Dívidas") && !has(t, "fatura|emprestimo|financiamento|divida|boleto")) tx.category = "Outros";
        tx.description = desc.isEmpty() ? tx.category : desc;
        LocalDate d = dateFrom(t, nums);
        tx.date = d.toString();
        tx.time = d.equals(LocalDate.now()) ? nowTime() : null;
        tx.kind = "diaria";

        Proposal p = new Proposal();
        p.kind = Proposal.TX;
        p.tx = tx;
        p.income = in;
        p.title = tx.description;
        p.amount = tx.amount;
        p.category = tx.category;
        String accName = db.accountNames().get(tx.accountId);
        p.subtitle = (in ? "Entrada" : "Saída") + " · " + tx.category + " · " + Money.dayLabel(d).toLowerCase(Money.BR)
                + (db.accounts().size() > 1 && accName != null ? " · " + accName : "");
        r.proposal = p;
        return r.say(in ? "Que bom! Confere antes de eu salvar:" : "Anotei aqui. Confere antes de eu salvar:");
    }

    private Reply billProposal(Reply r, Db.Bill b) {
        LocalDate today = LocalDate.now();
        if (b.dueDay < today.getDayOfMonth()) b.lastPaid = YearMonth.from(today).toString();
        Proposal p = new Proposal();
        p.kind = Proposal.BILL;
        p.bill = b;
        p.title = b.name;
        p.amount = b.amount;
        p.category = b.category;
        LocalDate next = Finance.billNextDue(b, today);
        p.subtitle = "Conta fixa · todo dia " + b.dueDay + " · próxima " + Money.ddMM(next);
        r.proposal = p;
        return r.say("Vou cadastrar como conta fixa e te avisar antes de vencer. Confere:");
    }

    private Reply purchaseProposal(Reply r, String t, List<Num> nums, Num count, Map<String, String> orig) {
        int n = (int) count.v;
        long total = -1, inst = -1;
        for (Num x : nums) {
            if (!x.kind.equals("amount")) continue;
            String between = x.s > count.e ? t.substring(count.e, x.s) : null;
            if (between != null && between.matches("\\s*(x|vezes|parcelas?)?\\s*(de|por)?\\s*(r\\$)?\\s*")) inst = Money.cents(x.v);
            else if (total < 0) total = Money.cents(x.v);
        }
        if (total < 0 && inst < 0) return r.say("Qual foi o valor da compra?");
        if (inst < 0) inst = Math.round((double) total / n);
        if (total < 0) total = inst * n;
        Db.Purchase p = new Db.Purchase();
        p.description = describe(t, new HashSet<>(), orig);
        if (p.description.isEmpty()) p.description = "Compra parcelada";
        p.n = n;
        p.total = total;
        p.instValue = inst;
        Num day = first(nums, "day");
        LocalDate today = LocalDate.now();
        p.dueDay = day != null ? (int) Math.max(1, Math.min(31, day.v)) : today.getDayOfMonth();
        p.firstMonth = YearMonth.from(today).plusMonths(1).toString();
        p.paidCount = 0;

        Proposal pr = new Proposal();
        pr.kind = Proposal.PURCHASE;
        pr.purchase = p;
        pr.title = p.description;
        pr.amount = p.total;
        pr.category = "Compras";
        pr.subtitle = n + "× de " + Money.brl(inst) + " · 1ª em " + Money.mmYYYY(YearMonth.parse(p.firstMonth)) + " · dia " + p.dueDay;
        r.proposal = pr;
        Finance f = new Finance(db);
        r.say("Vou registrar essa compra parcelada. Ela não sai do saldo agora: cada parcela entra nos vencimentos do mês.");
        if (f.incomeKnown()) {
            long margin = f.freeMargin();
            if (margin > 0 && inst > margin) r.say("Atenção: a parcela (" + Money.brl(inst) + ") é maior do que costuma sobrar por mês (" + Money.brl(margin) + ").");
        }
        return r;
    }

    private Reply payBillProposal(Reply r, Db.Bill b, Num amount, String t, List<Num> nums) {
        Db.Tx tx = new Db.Tx();
        tx.type = "out";
        tx.amount = amount != null ? Money.cents(amount.v) : b.amount;
        tx.description = b.name;
        tx.category = b.category;
        tx.kind = "fixa";
        tx.billId = b.id;
        Db.Account acc = matchAccount(t);
        tx.accountId = acc != null ? acc.id : db.defaultAccountId();
        LocalDate d = dateFrom(t, nums);
        tx.date = d.toString();
        tx.time = d.equals(LocalDate.now()) ? nowTime() : null;
        Proposal p = new Proposal();
        p.kind = Proposal.PAY_BILL;
        p.tx = tx;
        p.bill = b;
        p.title = b.name;
        p.amount = tx.amount;
        p.category = b.category;
        p.subtitle = "Pagamento de conta fixa · vence dia " + b.dueDay;
        r.proposal = p;
        return r.say("Vou marcar " + b.name + " como paga este mês. Confere:");
    }

    private Reply payInstProposal(Reply r, Db.Purchase pu, Num amount) {
        Db.Tx tx = new Db.Tx();
        tx.type = "out";
        tx.amount = amount != null ? Money.cents(amount.v) : pu.instValue;
        tx.description = pu.description + " (" + (pu.paidCount + 1) + "/" + pu.n + ")";
        tx.category = "Dívidas";
        tx.kind = "parcela";
        tx.purchaseId = pu.id;
        tx.accountId = db.defaultAccountId();
        tx.date = LocalDate.now().toString();
        tx.time = nowTime();
        Proposal p = new Proposal();
        p.kind = Proposal.PAY_INST;
        p.tx = tx;
        p.purchase = pu;
        p.title = tx.description;
        p.amount = tx.amount;
        p.category = "Dívidas";
        p.subtitle = "Parcela " + (pu.paidCount + 1) + " de " + pu.n;
        r.proposal = p;
        return r.say("Vou registrar o pagamento da parcela. Confere:");
    }

    /** Salva a proposta e devolve a mensagem de confirmação. */
    String commit(Proposal p) {
        switch (p.kind) {
            case Proposal.TX:
                db.addTx(p.tx);
                break;
            case Proposal.BILL:
                db.addBill(p.bill);
                break;
            case Proposal.PURCHASE:
                db.addPurchase(p.purchase);
                break;
            case Proposal.PAY_BILL: {
                LocalDate due = Finance.billNextDue(p.bill, LocalDate.now());
                db.addTx(p.tx);
                p.bill.lastPaid = YearMonth.from(due).toString();
                db.updateBill(p.bill);
                break;
            }
            case Proposal.PAY_INST:
                db.addTx(p.tx);
                p.purchase.paidCount = Math.min(p.purchase.n, p.purchase.paidCount + 1);
                db.updatePurchase(p.purchase);
                break;
            default:
                break;
        }
        return afterSaveText(p);
    }

    /** Chamado depois de salvar (pelo chat ou pelo editor). */
    String afterSaveText(Proposal p) {
        Finance f = new Finance(db);
        long avail = f.available();
        String h = Money.ddMM(f.horizon());
        if (p.kind == Proposal.BILL) return "Pronto, cadastrei " + p.bill.name + ". Eu te aviso antes de cada vencimento.";
        if (p.kind == Proposal.PURCHASE) {
            YearMonth last = Finance.purchaseLastMonth(p.purchase);
            return "Pronto. São " + p.purchase.n + " parcelas de " + Money.brl(p.purchase.instValue) + " até " + Money.mmYYYY(last) + ".";
        }
        if (avail >= 0) return "Salvo. Agora sobram **" + Money.brl(avail) + "** livres até " + h + ".";
        return "Salvo. As contas até " + h + " passam do seu saldo em **" + Money.brl(-avail) + "**. Bora segurar os gastos.";
    }

    // =====================================================================================
    // perguntas
    // =====================================================================================

    Reply query(String t) {
        Finance f = new Finance(db);
        Reply r = new Reply();
        if (has(t, "quanto gastei|quanto eu gastei|gastei quanto|meus gastos|gastos com|gastei com|gastei em|gastei no|gastei na|quanto foi|quanto saiu")) {
            return spent(r, t, f);
        }
        if (has(t, "posso gastar|quanto posso|quanto sobra|sobra quanto|quanto livre|disponivel|da pra gastar|consigo gastar|tenho livre|sobrou")) {
            long avail = f.available();
            LocalDate h = f.horizon();
            long days = f.daysToHorizon();
            if (avail <= 0) {
                r.say("Até " + Money.ddMM(h) + " (" + f.horizonLabel() + ") as contas passam do seu saldo em **" + Money.brl(-avail) + "**. O ideal agora é não gastar com nada que não seja essencial.");
                List<Finance.Due> dues = f.dues(h);
                if (!dues.isEmpty()) r.say("Prioridade: " + dueLine(dues.get(0), f.today) + ".");
            } else {
                r.say("Até " + Money.ddMM(h) + " (" + f.horizonLabel() + ") você tem **" + Money.brl(avail) + "** livres depois das contas. Dá cerca de **" + Money.brl(avail / days) + " por dia** nos próximos " + days + " dias.");
                long todaySpent = db.sum("out", "diaria", null, f.today, f.today);
                if (todaySpent > 0) r.say("Hoje você já gastou " + Money.brl(todaySpent) + ".");
            }
            return r;
        }
        if (has(t, "vence|vencimento|vencimentos|vencem|a pagar|proximas contas|contas do mes|boleto|boletos|tenho que pagar|tenho pra pagar|contas pra pagar|contas para pagar")) {
            List<Finance.Due> dues = f.dues(f.today.plusDays(30));
            if (dues.isEmpty()) return r.say("Nada vencendo nos próximos 30 dias. Para eu te avisar, cadastre suas contas fixas: \"conta fixa luz 150 vence dia 10\".");
            StringBuilder sb = new StringBuilder("Próximos 30 dias:\n");
            long total = 0;
            for (Finance.Due d : dues) {
                sb.append("• ").append(dueLine(d, f.today)).append('\n');
                total += d.amount;
            }
            sb.append("Total: **").append(Money.brl(total)).append("**");
            return r.say(sb.toString());
        }
        if (has(t, "resumo|para onde foi|pra onde foi|onde gastei|como estou|como to|como estao|balanco|relatorio|como foi o mes")) {
            return summary(r, f);
        }
        if (has(t, "saldo|quanto tenho|quanto eu tenho|dinheiro tenho|tenho de dinheiro")) {
            StringBuilder sb = new StringBuilder("Saldo geral: **" + Money.brl(f.balance()) + "**");
            List<Db.Account> accs = db.accounts();
            if (accs.size() > 1) for (Db.Account a : accs) sb.append("\n• ").append(a.name).append(": ").append(Money.brl(a.balance));
            sb.append("\nDisponível depois das contas até ").append(Money.ddMM(f.horizon())).append(": **").append(Money.brl(f.available())).append("**");
            return r.say(sb.toString());
        }
        if (has(t, "dica|dicas|economizar|poupar|guardar dinheiro|juntar dinheiro|gastar menos|cortar gastos|conselho|me ajuda|ajuda a economizar|sobrar dinheiro")) {
            List<String> tips = f.tips();
            r.say("Olhando seus números:");
            for (String s : tips) r.say(s);
            return r;
        }
        if (has(t, "divida|dividas|parcelas|parcelamentos|devo quanto|quanto devo|minhas compras parceladas|cartao")) {
            List<Db.Purchase> ps = db.purchases(true);
            if (ps.isEmpty()) return r.say("Você não tem compras parceladas em aberto. Para registrar: \"comprei uma geladeira de 3000 em 10x\".");
            StringBuilder sb = new StringBuilder("Parcelas em aberto:\n");
            long month = 0, rest = 0;
            for (Db.Purchase p : ps) {
                sb.append("• ").append(p.description).append(": ").append(p.paidCount).append('/').append(p.n)
                        .append(" pagas, ").append(Money.brl(p.instValue)).append("/mês até ").append(Money.mmYYYY(Finance.purchaseLastMonth(p))).append('\n');
                month += p.instValue;
                rest += p.remaining();
            }
            sb.append("Por mês: **").append(Money.brl(month)).append("** · falta pagar: **").append(Money.brl(rest)).append("**");
            return r.say(sb.toString());
        }
        if (has(t, "meta|metas|objetivo")) {
            String g = f.goalStatus();
            return r.say(g != null ? g : "Você ainda não tem uma meta. Me diga algo como \"minha meta é juntar 5000 até dezembro\".");
        }
        if (has(t, "quanto ganho|minha renda|meu salario|quanto recebo")) {
            if (!f.incomeKnown()) return r.say("Ainda não sei sua renda. Me diga: \"meu salário é 3000 e recebo dia 5\".");
            return r.say("Sua renda considerada é **" + Money.brl(f.monthlyIncome()) + "** por mês" + (f.salary() > 0 ? " (você me contou)." : " (média das entradas dos últimos meses)."));
        }
        if (t.matches("^(oi|ola|bom dia|boa tarde|boa noite|e ai|opa|eai|salve|hey)\\b.*") || has(t, "ajuda|o que voce faz|como funciona|comandos|o que posso")) {
            return help(r);
        }
        if (has(t, "obrigado|obrigada|valeu|vlw|brigado")) return r.say("Tamo junto! Qualquer gasto, é só falar.");
        return null;
    }

    private static String dueLine(Finance.Due d, LocalDate today) {
        long days = d.daysFrom(today);
        String when = days < 0 ? "atrasada há " + (-days) + (days == -1 ? " dia" : " dias")
                : days == 0 ? "vence hoje" : days == 1 ? "vence amanhã" : "dia " + Money.ddMM(d.date) + " (em " + days + " dias)";
        return d.name + " — " + Money.brl(d.amount) + " — " + when;
    }

    private Reply spent(Reply r, String t, Finance f) {
        LocalDate from = f.today.withDayOfMonth(1), to = f.today;
        String period = "este mês";
        if (containsWord(t, "hoje")) {
            from = f.today;
            period = "hoje";
        } else if (containsWord(t, "ontem")) {
            from = to = f.today.minusDays(1);
            period = "ontem";
        } else if (has(t, "semana")) {
            from = f.today.minusDays(f.today.getDayOfWeek().getValue() - 1);
            period = "esta semana";
        } else if (has(t, "mes passado|ultimo mes")) {
            YearMonth p = YearMonth.from(f.today).minusMonths(1);
            from = p.atDay(1);
            to = p.atEndOfMonth();
            period = "em " + Money.monthName(p);
        } else if (has(t, "ano")) {
            from = f.today.withDayOfYear(1);
            period = "este ano";
        }
        String cat = guessCategory(t);
        if (cat.equals("Outros") && !containsWord(t, "outros")) cat = null;
        if (cat != null && cat.equals("Dívidas") && !has(t, "divida|dividas|parcela|fatura")) cat = null;
        long total = db.sum("out", null, cat, from, to);
        long n = db.count("out", cat, from, to);
        if (n == 0) return r.say("Nenhum gasto" + (cat != null ? " com " + cat : "") + " " + period + ".");
        r.say("Você gastou **" + Money.brl(total) + "**" + (cat != null ? " com " + cat : "") + " " + period + " (" + n + (n == 1 ? " lançamento" : " lançamentos") + ").");
        if (cat != null && period.equals("este mês")) {
            long avg = f.avgMonthly("out", null, cat);
            if (avg > 0) r.say("Sua média mensal com " + cat + " é " + Money.brl(avg) + ".");
        }
        return r;
    }

    private Reply summary(Reply r, Finance f) {
        YearMonth ym = YearMonth.from(f.today);
        LocalDate from = ym.atDay(1);
        long in = db.sum("in", null, null, from, f.today);
        long out = db.sum("out", null, null, from, f.today);
        Map<String, Long> cats = db.outByCategory(from, f.today);
        StringBuilder sb = new StringBuilder("Em " + Money.monthName(ym) + " até agora: entrou **" + Money.brl(in) + "**, saiu **" + Money.brl(out) + "**.");
        if (!cats.isEmpty()) {
            sb.append("\nPara onde foi:");
            int i = 0;
            for (Map.Entry<String, Long> e : cats.entrySet()) {
                if (i++ >= 5) break;
                long pct = out > 0 ? e.getValue() * 100 / out : 0;
                sb.append("\n• ").append(e.getKey()).append(": ").append(Money.brl(e.getValue())).append(" (").append(pct).append("%)");
            }
        }
        r.say(sb.toString());
        List<String> tips = f.tips();
        if (!tips.isEmpty()) r.say(tips.get(0));
        return r;
    }

    private Reply memorySummary(Reply r) {
        Finance f = new Finance(db);
        StringBuilder sb = new StringBuilder("O que eu sei sobre você:");
        String nome = db.mem("nome");
        if (nome != null) sb.append("\n• Nome: ").append(nome);
        if (f.salary() > 0) sb.append("\n• Renda: ").append(Money.brl(f.salary())).append("/mês");
        else if (f.incomeKnown()) sb.append("\n• Renda média: ").append(Money.brl(f.monthlyIncome())).append("/mês");
        if (f.payday() != null) sb.append("\n• Recebe todo dia ").append(f.payday());
        sb.append("\n• Contas fixas: ").append(Money.brl(f.monthlyFixed())).append("/mês (").append(db.bills().size()).append(")");
        sb.append("\n• Parcelas: ").append(Money.brl(f.monthlyInstallments())).append("/mês");
        sb.append("\n• Gastos do dia a dia: ~").append(Money.brl(f.monthlyVariable())).append("/mês");
        if (f.incomeKnown()) sb.append("\n• Sobra estimada: ").append(Money.brl(f.freeMargin())).append("/mês");
        String g = f.goalStatus();
        if (g != null) sb.append("\n• ").append(g.replace("**", ""));
        List<String[]> notes = db.notes();
        if (!notes.isEmpty()) {
            sb.append("\nAnotações:");
            for (int i = 0; i < Math.min(5, notes.size()); i++) sb.append("\n• ").append(notes.get(i)[1]);
        }
        return r.say(sb.toString());
    }

    private Reply goal(Reply r, String t, List<Num> nums, Num amount, Map<String, String> orig) {
        long value = Money.cents(amount.v);
        LocalDate today = LocalDate.now();
        YearMonth deadline = null;
        Matcher m = Pattern.compile("\\bate (o )?(fim do ano|final do ano|janeiro|fevereiro|marco|abril|maio|junho|julho|agosto|setembro|outubro|novembro|dezembro)\\b").matcher(t);
        if (m.find()) {
            String w = m.group(2);
            if (w.contains("ano")) deadline = YearMonth.of(today.getYear(), 12);
            else {
                int mi = Money.monthIndex(w);
                deadline = YearMonth.of(today.getYear(), mi);
                if (!deadline.isAfter(YearMonth.from(today))) deadline = deadline.plusYears(1);
            }
        }
        Num per = first(nums, "period");
        if (deadline == null && per != null) {
            String after = t.substring(per.e).trim();
            int k = (int) per.v;
            if (after.startsWith("ano")) k *= 12;
            if (after.startsWith("mes") || after.startsWith("ano")) deadline = YearMonth.from(today).plusMonths(k);
        }
        String desc = null;
        Matcher dm = Pattern.compile("\\b(para|pra) (um |uma |a |o )?([a-z ]{3,40})$").matcher(t.replaceAll("\\bate .*$", "").trim());
        if (dm.find()) {
            List<String> ws = new ArrayList<>();
            for (String w : dm.group(3).trim().split(" ")) if (!FILLER.contains(w)) ws.add(w);
            if (!ws.isEmpty()) desc = capitalize(ws, orig).toLowerCase(Money.BR);
        }
        db.setMem("meta_valor", String.valueOf(value));
        db.setMem("meta_desc", desc);
        db.setMem("meta_prazo", deadline != null ? deadline.toString() : null);
        r.say("Meta guardada!");
        String status = new Finance(db).goalStatus();
        if (status != null) r.say(status);
        if (deadline == null) r.say("Se quiser, me diga até quando: \"minha meta é juntar " + Money.num(value) + " até dezembro\".");
        return r;
    }

    // =====================================================================================
    // conselho de parcelamento
    // =====================================================================================

    static long pmt(long pv, double i, int n) {
        if (i <= 0) return Math.round((double) pv / n);
        return Math.round(pv * i / (1 - Math.pow(1 + i, -n)));
    }

    private Reply advice(Reply r, String t, List<Num> nums, Map<String, String> orig) {
        Finance f = new Finance(db);
        Num countN = first(nums, "count");
        Integer n = countN != null ? (int) countN.v : null;
        if (n == null) {
            Num per = first(nums, "period");
            if (per != null && t.substring(per.e).trim().startsWith("mes")) {
                n = (int) per.v;
                countN = per;
            }
        }
        if (n == null) {
            for (Num x : nums) {
                if (x.kind.equals("amount") && x.v >= 2 && x.v <= 48 && x.v == Math.floor(x.v) && t.substring(0, x.s).endsWith("em ")) {
                    long others = 0;
                    for (Num y : nums) if (y != x && y.kind.equals("amount")) others++;
                    if (others > 0) {
                        n = (int) x.v;
                        x.kind = "count";
                        countN = x;
                        break;
                    }
                }
            }
        }
        // juros ou desconto
        Double rate = null, discount = null;
        for (Num x : nums) {
            if (!x.kind.equals("rate")) continue;
            String before = t.substring(Math.max(0, x.s - 20), x.s);
            if (before.contains("desconto")) discount = x.v / 100.0;
            else {
                double i = x.v / 100.0;
                String after = t.substring(x.e);
                if (after.matches("^\\s*(%\\s*)?(ao ano|a a|por ano|anual).*")) i = Math.pow(1 + i, 1.0 / 12) - 1;
                rate = i;
            }
        }
        long price = -1, inst = -1, cash = -1;
        for (Num x : nums) {
            if (!x.kind.equals("amount")) continue;
            String before = t.substring(Math.max(0, x.s - 25), x.s);
            if (before.matches(".*(a vista|avista|no pix|vista sai|vista por|vista fica)\\s*(sai|fica|por|de|e|custa)?\\s*(r\\$)?\\s*$")) cash = Money.cents(x.v);
            else if (countN != null && x.s >= countN.e && t.substring(countN.e, x.s).matches("\\s*(x|vezes|parcelas?|meses)?\\s*(de|por)?\\s*(r\\$)?\\s*")) inst = Money.cents(x.v);
            else if (price < 0) price = Money.cents(x.v);
        }
        if (price < 0 && inst < 0) {
            return r.say("Me diz o valor e em quantas vezes. Ex.: \"vale a pena parcelar um celular de 2400 em 12x?\". Se tiver juros ou desconto à vista, me conta também.");
        }
        if (discount != null && price > 0 && cash < 0) cash = Math.round(price * (1 - discount));
        String item = describe(t.replaceAll("\\b(vale a pena|compensa|posso|devo|consigo|da pra|quero|estou pensando em|to pensando em|pensando em)\\b", " "), new HashSet<>(), orig);
        String what = item.isEmpty() ? "essa compra" : item.toLowerCase(Money.BR);

        long income = f.monthlyIncome(), fixed = f.monthlyFixed(), curInst = f.monthlyInstallments(), var = f.monthlyVariable();
        long margin = income - fixed - curInst - var;
        long safe = Math.max(0, margin * 30 / 100);
        boolean known = f.incomeKnown();

        if (n == null) {
            StringBuilder sb = new StringBuilder("Para " + what + " de **" + Money.brl(price) + "**, sem juros, fica assim:");
            int[] opts = {3, 6, 10, 12};
            Integer best = null;
            for (int k : opts) {
                long v = Math.round((double) price / k);
                sb.append("\n• ").append(k).append("× de ").append(Money.brl(v));
                if (known && margin > 0) sb.append(" (").append(v * 100 / margin).append("% do que sobra)");
                if (best == null && known && v <= safe) best = k;
            }
            r.say(sb.toString());
            if (known) {
                if (margin <= 0) r.say("Hoje seus gastos já consomem toda a renda, então eu não parcelaria nada agora.");
                else if (best != null) r.say("Com folga, eu escolheria **" + best + "×**: a parcela fica dentro dos " + Money.brl(safe) + " que dá pra comprometer por mês.");
                else r.say("Nenhuma dessas opções cabe com folga: o máximo confortável seria " + Money.brl(safe) + " por mês. Talvez juntar antes seja melhor.");
            } else r.say("Me conta sua renda (\"meu salário é 3000\") pra eu dizer qual opção cabe no seu mês.");
            return r;
        }

        long instV = inst > 0 ? inst : (rate != null && rate > 0 ? pmt(price, rate, n) : Math.round((double) price / n));
        if (price < 0) price = instV * n;
        long totalParc = instV * n;
        YearMonth lastMonth = YearMonth.from(f.today).plusMonths(n);

        StringBuilder a = new StringBuilder();
        a.append("**").append(n).append("× de ").append(Money.brl(instV)).append("** = ").append(Money.brl(totalParc)).append(" no total.");
        long juros = totalParc - (cash > 0 ? cash : price);
        if (totalParc > price + n) {
            long pct = (totalParc - price) * 100 / price;
            a.append(" Você pagaria **").append(Money.brl(totalParc - price)).append("** de juros (").append(pct).append("% a mais).");
        }
        if (cash > 0 && cash < totalParc) a.append(" À vista sai ").append(Money.brl(cash)).append(": economia de **").append(Money.brl(totalParc - cash)).append("**.");
        r.say(a.toString());

        if (!known) {
            r.say("Ainda não sei sua renda, então não consigo dizer se cabe. Me diga \"meu salário é X e recebo dia Y\" e pergunte de novo.");
        } else {
            r.say("Pelo seu histórico: renda ~" + Money.brl(income) + ", contas fixas " + Money.brl(fixed) + ", parcelas atuais " + Money.brl(curInst)
                    + " e dia a dia ~" + Money.brl(var) + ". Sobra cerca de **" + Money.brl(Math.max(0, margin)) + " por mês**"
                    + (margin > 0 ? "; pra parcelas novas eu usaria no máximo **" + Money.brl(safe) + "**." : "."));
            String verdict;
            if (margin <= 0) verdict = "Não recomendo agora: seus gastos já consomem toda a renda. Uma parcela nova viraria dívida.";
            else if (instV <= safe) verdict = "Cabe com folga: a parcela usa " + (instV * 100 / margin) + "% do que sobra, até " + Money.mmYYYY(lastMonth) + ".";
            else if (instV <= margin * 60 / 100) verdict = "Cabe, mas aperta: usa " + (instV * 100 / margin) + "% do que sobra por mês até " + Money.mmYYYY(lastMonth) + ". Sobra pouco pra imprevistos.";
            else if (instV <= margin) verdict = "Arriscado: a parcela leva " + (instV * 100 / margin) + "% da sua sobra. Qualquer imprevisto vira dívida.";
            else verdict = "Não cabe: a parcela é maior do que sobra por mês (" + Money.brl(margin) + ").";
            r.say(verdict);
            if (margin > 0 && instV > safe && safe > 0) {
                int nMin = (int) Math.ceil(price / (double) safe);
                if (nMin <= 24 && (rate == null || rate == 0)) r.say("Pra caber com folga, sem juros, seria em pelo menos " + nMin + "× de " + Money.brl(Math.round((double) price / nMin)) + ".");
            }
        }

        // compensa?
        long target = cash > 0 ? cash : price;
        if (juros > n || (cash > 0 && cash < totalParc)) {
            if (known && margin > 0) {
                long save = Math.max(safe, margin / 2);
                int months = (int) Math.ceil(target / (double) save);
                r.say("Alternativa: guardando " + Money.brl(save) + " por mês, você compra à vista em " + months + (months == 1 ? " mês" : " meses") + " e economiza " + Money.brl(totalParc - target) + ".");
            }
            long avail = f.available();
            if (avail - target > 0) r.say("Seu saldo livre hoje (" + Money.brl(avail) + ") já daria pra pagar à vista, sobrando " + Money.brl(avail - target) + " até " + Money.ddMM(f.horizon()) + ".");
        } else {
            r.say("Sem juros e sem desconto à vista, parcelar compensa: o dinheiro fica com você até o fim. Só vale se a parcela couber no mês.");
        }
        return r;
    }

    // =====================================================================================

    Reply help(Reply r) {
        String nome = db.mem("nome");
        r.say("Oi" + (nome != null ? ", " + nome : "") + "! Eu anoto seus gastos, cuido dos vencimentos e te ajudo a decidir compras. Seus dados ficam no seu celular. Se usar o microfone, o ditado é feito pelo serviço de voz do celular, que pode usar a internet.");
        r.say("Experimente falar ou escrever:\n• \"gastei 32 no almoço\"\n• \"recebi 1500 do freela\"\n• \"conta fixa internet 99,90 vence dia 10\"\n• \"comprei uma TV de 2400 em 12x\"\n• \"vale a pena parcelar um celular de 3000 em 10x?\"\n• \"quanto posso gastar hoje?\"\n• \"meu salário é 3000 e recebo dia 5\"\n• \"lembre que o IPVA vence em janeiro\"");
        return r;
    }
}
