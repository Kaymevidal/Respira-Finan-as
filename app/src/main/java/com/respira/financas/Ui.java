package com.respira.financas;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/** Paleta e componentes visuais. Dois temas: claro (branco e verde claro) e escuro (verde escuro). */
final class Ui {
    /*
     * ACCENT é o verde de preenchimento (botões, barras, interruptores).
     * INK é o verde usado em texto e ícones sobre o fundo: no tema claro ele é mais escuro,
     * porque verde claro sobre branco fica ilegível.
     */
    static int BG, SURFACE, SURFACE2, ACCENT, ACCENT_SOFT, ACCENT_TINT, ACCENT_NAV, INK, LINK, TEXT, TEXT2,
            SUB, MUTED, WARN, WARN_TINT, DANGER, NAV, LIGHT, ON_LIGHT, ON_ACCENT, TRACK, TRACK_FILL, TRACK_OFF,
            LINE, BORDER, BORDER2, BORDER3, BORDER_INPUT, DISABLED, ACCENT_BORDER, ACCENT_BORDER_SOFT, HANDLE,
            RIPPLE, RIPPLE_SOFT;
    static boolean dark;

    static final String PREF_THEME = "tema";
    static final String THEME_AUTO = "auto", THEME_LIGHT = "claro", THEME_DARK = "escuro";

    static {
        apply(true);
    }

    /** Escolhe o tema pela preferência do usuário; em "auto", segue o modo do aparelho. */
    static boolean wantsDark(Context c, String pref) {
        if (THEME_DARK.equals(pref)) return true;
        if (THEME_LIGHT.equals(pref)) return false;
        int night = c.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        return night == android.content.res.Configuration.UI_MODE_NIGHT_YES;
    }

    static void apply(boolean isDark) {
        dark = isDark;
        if (isDark) {
            BG = 0xFF0A120D; SURFACE = 0xFF111C15; SURFACE2 = 0xFF19281F; NAV = 0xFF0D1711;
            ACCENT = 0xFF4ADE80; ACCENT_SOFT = 0xFF143222; ACCENT_TINT = 0x294ADE80; ACCENT_NAV = 0x1A4ADE80;
            INK = 0xFF4ADE80; LINK = 0xFF86EFAC; ON_ACCENT = 0xFF052E16;
            TEXT = 0xFFEAF4EE; TEXT2 = 0xFFDCEAE1; SUB = 0xFFA6BDAE; MUTED = 0xFF7F9586;
            WARN = 0xFFF5A97F; WARN_TINT = 0x24F5A97F; DANGER = 0xFFF87171;
            LIGHT = 0xFFDCF7E6; ON_LIGHT = 0xFF06200F;
            TRACK = 0xFF1C2C22; TRACK_FILL = 0xFF3F5A49; TRACK_OFF = 0xFF22332A; HANDLE = 0xFF2B3A31;
            LINE = 0x0DFFFFFF; BORDER = 0x0FFFFFFF; BORDER2 = 0x17FFFFFF; BORDER3 = 0x1FFFFFFF; BORDER_INPUT = 0x14FFFFFF;
            DISABLED = 0x33FFFFFF; ACCENT_BORDER = 0x474ADE80; ACCENT_BORDER_SOFT = 0x244ADE80;
            RIPPLE = 0x22FFFFFF; RIPPLE_SOFT = 0x14FFFFFF;
        } else {
            BG = 0xFFF5FAF6; SURFACE = 0xFFFFFFFF; SURFACE2 = 0xFFEBF5EE; NAV = 0xFFFFFFFF;
            ACCENT = 0xFF4ADE80; ACCENT_SOFT = 0xFFDCFCE7; ACCENT_TINT = 0x334ADE80; ACCENT_NAV = 0x264ADE80;
            INK = 0xFF15803D; LINK = 0xFF15803D; ON_ACCENT = 0xFF052E16;
            TEXT = 0xFF0F1F16; TEXT2 = 0xFF1F3328; SUB = 0xFF4A6354; MUTED = 0xFF5F7467;
            WARN = 0xFFC2410C; WARN_TINT = 0x1FEA580C; DANGER = 0xFFDC2626;
            LIGHT = 0xFF166534; ON_LIGHT = 0xFFFFFFFF;
            TRACK = 0xFFE2EEE6; TRACK_FILL = 0xFF9DB8A6; TRACK_OFF = 0xFFC9D8CE; HANDLE = 0xFFCBD9D0;
            LINE = 0x14000000; BORDER = 0x1A000000; BORDER2 = 0x24000000; BORDER3 = 0x2E000000; BORDER_INPUT = 0x1F000000;
            DISABLED = 0x40000000; ACCENT_BORDER = 0x8022C55E; ACCENT_BORDER_SOFT = 0x4D22C55E;
            RIPPLE = 0x1F000000; RIPPLE_SOFT = 0x14000000;
        }
    }

    static float density = 3f;
    static Typeface SERIF, MEDIUM, BOLD, REGULAR;

    private Ui() {}

    static void init(Context c) {
        density = c.getResources().getDisplayMetrics().density;
        SERIF = Typeface.create(Typeface.SERIF, Typeface.BOLD);
        MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        BOLD = Typeface.create("sans-serif", Typeface.BOLD);
        REGULAR = Typeface.create("sans-serif", Typeface.NORMAL);
    }

    static int dp(float v) {
        return Math.round(v * density);
    }

    // ------------------------------------------------------------ fundos

    static GradientDrawable shape(int fill, float radius, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radius));
        if (stroke != 0) g.setStroke(Math.max(1, dp(1)), stroke);
        return g;
    }

    static Drawable ripple(int fill, float radius, int stroke) {
        return new RippleDrawable(ColorStateList.valueOf(RIPPLE), shape(fill, radius, stroke), shape(0xFFFFFFFF, radius, 0));
    }

    static void onClick(View v, Runnable r) {
        v.setClickable(true);
        v.setFocusable(true);
        v.setOnClickListener(x -> r.run());
    }

    // ------------------------------------------------------------ texto

    static TextView text(Context c, CharSequence s, float sp, int color, int weight) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(weight >= 2 ? BOLD : weight == 1 ? MEDIUM : REGULAR);
        return t;
    }

    static TextView serif(Context c, CharSequence s, float sp, int color) {
        TextView t = text(c, s, sp, color, 2);
        t.setTypeface(SERIF);
        t.setLetterSpacing(-0.015f);
        t.setIncludeFontPadding(false);
        t.setMaxLines(1);
        return t;
    }

    static TextView label(Context c, String s) {
        TextView t = text(c, s.toUpperCase(Money.BR), 11, MUTED, 1);
        t.setLetterSpacing(0.09f);
        return t;
    }

    static TextView oneLine(TextView t) {
        t.setMaxLines(1);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }

    /** Converte **negrito** em destaque. */
    static CharSequence rich(String s) {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        int i = 0;
        while (i < s.length()) {
            int a = s.indexOf("**", i);
            if (a < 0) {
                sb.append(s.substring(i));
                break;
            }
            int b = s.indexOf("**", a + 2);
            if (b < 0) {
                sb.append(s.substring(i));
                break;
            }
            sb.append(s, i, a);
            int st = sb.length();
            sb.append(s, a + 2, b);
            sb.setSpan(new StyleSpan(Typeface.BOLD), st, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.setSpan(new ForegroundColorSpan(TEXT), st, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            i = b + 2;
        }
        return sb;
    }

    // ------------------------------------------------------------ layout

    static LinearLayout col(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    static LinearLayout.LayoutParams lpw() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
    }

    static LinearLayout.LayoutParams mt(int topDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(topDp);
        return p;
    }

    static LinearLayout.LayoutParams margins(LinearLayout.LayoutParams p, int l, int t, int r, int b) {
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    static View space(Context c, int dpH) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(dpH)));
        return v;
    }

    static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(LINE);
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1))));
        return v;
    }

    // ------------------------------------------------------------ ícones

    static ImageView icon(Context c, int res, int color, int sizeDp) {
        ImageView iv = new ImageView(c);
        iv.setImageResource(res);
        iv.setColorFilter(color);
        iv.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        return iv;
    }

    static FrameLayout iconBox(Context c, int res, int fg, int bg, int boxDp, int radius, int iconDp, int stroke) {
        FrameLayout f = new FrameLayout(c);
        f.setBackground(shape(bg, radius, stroke));
        ImageView iv = new ImageView(c);
        iv.setImageResource(res);
        iv.setColorFilter(fg);
        f.addView(iv, new FrameLayout.LayoutParams(dp(iconDp), dp(iconDp), Gravity.CENTER));
        f.setLayoutParams(new LinearLayout.LayoutParams(dp(boxDp), dp(boxDp)));
        return f;
    }

    static FrameLayout iconButton(Context c, int res, int color, String desc, Runnable r) {
        FrameLayout f = new FrameLayout(c);
        f.setBackground(new RippleDrawable(ColorStateList.valueOf(RIPPLE), null, null));
        ImageView iv = new ImageView(c);
        iv.setImageResource(res);
        iv.setColorFilter(color);
        f.addView(iv, new FrameLayout.LayoutParams(dp(21), dp(21), Gravity.CENTER));
        f.setContentDescription(desc);
        f.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(44)));
        onClick(f, r);
        return f;
    }

    static int catIcon(String cat, boolean in) {
        if (in) return R.drawable.ic_arrow_down;
        if (cat == null) return R.drawable.ic_dot;
        switch (cat) {
            case "Mercado": return R.drawable.ic_bag;
            case "Alimentação": return R.drawable.ic_fork;
            case "Transporte": return R.drawable.ic_car;
            case "Casa": return R.drawable.ic_home;
            case "Saúde": return R.drawable.ic_heart;
            case "Assinaturas": return R.drawable.ic_repeat;
            case "Lazer": return R.drawable.ic_star;
            case "Compras": return R.drawable.ic_bag;
            case "Educação": return R.drawable.ic_book;
            case "Dívidas": return R.drawable.ic_card;
            case "Ajuste": return R.drawable.ic_adjust;
            default: return R.drawable.ic_dot;
        }
    }

    // ------------------------------------------------------------ controles

    /** Chip de categoria (selecionado = fundo verde-escuro, texto acento). */
    static TextView chip(Context c, String s, boolean sel) {
        TextView t = text(c, s, 12.5f, SUB, 1);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(14), 0, dp(14), 0);
        t.setMinHeight(dp(34));
        styleChip(t, sel);
        return t;
    }

    static void styleChip(TextView t, boolean sel) {
        t.setBackground(sel ? ripple(ACCENT_SOFT, 17, 0) : ripple(0x00000000, 17, BORDER2));
        t.setTextColor(sel ? INK : SUB);
        t.setTypeface(sel ? BOLD : MEDIUM);
    }

    /** Filtro em pílula (selecionado = fundo claro). */
    static TextView pill(Context c, String s, boolean sel) {
        TextView t = text(c, s, 12.5f, SUB, 1);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(14), 0, dp(14), 0);
        t.setMinHeight(dp(30));
        stylePill(t, sel);
        return t;
    }

    static void stylePill(TextView t, boolean sel) {
        t.setBackground(sel ? ripple(LIGHT, 15, 0) : ripple(0x00000000, 15, BORDER2));
        t.setTextColor(sel ? ON_LIGHT : SUB);
        t.setTypeface(sel ? BOLD : MEDIUM);
    }

    static HorizontalScrollView hscroll(Context c, LinearLayout inner) {
        HorizontalScrollView h = new HorizontalScrollView(c);
        h.setHorizontalScrollBarEnabled(false);
        h.setClipToPadding(false);
        h.addView(inner);
        return h;
    }

    static LinearLayout.LayoutParams chipLp() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.rightMargin = dp(8);
        return p;
    }

    static TextView button(Context c, String s, boolean primary, Runnable r) {
        TextView t = text(c, s, 14.5f, primary ? ON_ACCENT : TEXT2, 2);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(52));
        t.setPadding(dp(18), 0, dp(18), 0);
        t.setBackground(primary ? ripple(ACCENT, 18, 0) : ripple(0x00000000, 18, BORDER2));
        onClick(t, r);
        return t;
    }

    static TextView smallButton(Context c, String s, boolean primary, Runnable r) {
        TextView t = text(c, s, 13, primary ? ON_ACCENT : SUB, 2);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(40));
        t.setPadding(dp(16), 0, dp(16), 0);
        t.setBackground(primary ? ripple(ACCENT, 14, 0) : ripple(0x00000000, 14, BORDER3));
        onClick(t, r);
        return t;
    }

    static EditText input(Context c, String hint, String value, int type) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setText(value);
        e.setInputType(type);
        e.setTextColor(TEXT);
        e.setHintTextColor(MUTED);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        e.setTypeface(MEDIUM);
        e.setSingleLine(true);
        e.setBackground(shape(SURFACE, 16, BORDER));
        e.setPadding(dp(16), 0, dp(16), 0);
        e.setMinHeight(dp(50));
        return e;
    }

    static Switch toggle(Context c, boolean on) {
        Switch s = new Switch(c);
        s.setChecked(on);
        int[][] states = {{android.R.attr.state_checked}, {}};
        s.setThumbTintList(new ColorStateList(states, new int[]{ON_ACCENT, MUTED}));
        s.setTrackTintList(new ColorStateList(states, new int[]{ACCENT, TRACK_OFF}));
        s.setTrackTintMode(android.graphics.PorterDuff.Mode.SRC);
        return s;
    }

    static TextView badge(Context c, String s) {
        TextView t = text(c, s, 11, BG, 2);
        t.setGravity(Gravity.CENTER);
        t.setBackground(shape(WARN, 10, 0));
        t.setLayoutParams(new LinearLayout.LayoutParams(dp(20), dp(20)));
        return t;
    }

    static TextView tag(Context c, String s, boolean warn) {
        TextView t = text(c, s, 10, warn ? WARN : SUB, 2);
        t.setPadding(dp(7), dp(2), dp(7), dp(2));
        t.setBackground(shape(warn ? WARN_TINT : SURFACE2, 7, 0));
        return t;
    }

    static LinearLayout card(Context c) {
        LinearLayout l = col(c);
        l.setBackground(shape(SURFACE, 20, BORDER));
        return l;
    }

    /** Linha de lista estilo Ajustes: ícone, título, subtítulo opcional, valor à direita e seta. */
    static LinearLayout listRow(Context c, int iconRes, String title, String sub, String right, Runnable click) {
        LinearLayout r = row(c);
        r.setPadding(dp(15), dp(10), dp(15), dp(10));
        r.setMinimumHeight(dp(56));
        if (iconRes != 0) {
            FrameLayout ib = iconBox(c, iconRes, INK, SURFACE2, 32, 11, 17, 0);
            r.addView(ib);
        }
        LinearLayout tc = col(c);
        tc.setPadding(iconRes != 0 ? dp(12) : 0, 0, dp(8), 0);
        tc.addView(text(c, title, 14, TEXT, 1));
        if (sub != null) {
            TextView st = text(c, sub, 11.5f, MUTED, 0);
            st.setPadding(0, dp(2), 0, 0);
            tc.addView(st);
        }
        r.addView(tc, lpw());
        if (right != null) {
            TextView rt = text(c, right, 12.5f, MUTED, 0);
            rt.setPadding(0, 0, dp(6), 0);
            r.addView(rt);
        }
        if (click != null) {
            r.addView(icon(c, R.drawable.ic_chevron, MUTED, 17));
            r.setBackground(new RippleDrawable(ColorStateList.valueOf(RIPPLE_SOFT), null, shape(0xFFFFFFFF, 20, 0)));
            onClick(r, click);
        }
        return r;
    }
}
