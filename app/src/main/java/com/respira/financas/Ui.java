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

/** Paleta e componentes visuais do protótipo (tema escuro, acento verde-água). */
final class Ui {
    static final int BG = 0xFF0B1211, SURFACE = 0xFF121D1C, SURFACE2 = 0xFF1B2927, ACCENT = 0xFF2DD4BF,
            ACCENT_SOFT = 0xFF16302C, ACCENT_TINT = 0x292DD4BF, ACCENT_NAV = 0x1A2DD4BF, TEXT = 0xFFEAF2F0, TEXT2 = 0xFFDCE8E5,
            SUB = 0xFFA7BDB8, MUTED = 0xFF7E938F, WARN = 0xFFF5A97F, WARN_TINT = 0x24F5A97F, DANGER = 0xFFF87171,
            NAV = 0xFF0E1817, LIGHT = 0xFFDCF3EF, ON_LIGHT = 0xFF07201D, ON_ACCENT = 0xFF04201C, TRACK = 0xFF1D2D2A,
            TRACK_FILL = 0xFF3F5A55, LINE = 0x0DFFFFFF, BORDER = 0x0FFFFFFF, BORDER2 = 0x17FFFFFF,
            ACCENT_BORDER = 0x472DD4BF, ACCENT_BORDER_SOFT = 0x242DD4BF, HANDLE = 0xFF2B3A37;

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
        return new RippleDrawable(ColorStateList.valueOf(0x22FFFFFF), shape(fill, radius, stroke), shape(0xFFFFFFFF, radius, 0));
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
        f.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22FFFFFF), null, null));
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
        t.setTextColor(sel ? ACCENT : SUB);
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
        t.setBackground(primary ? ripple(ACCENT, 14, 0) : ripple(0x00000000, 14, 0x1FFFFFFF));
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
        s.setTrackTintList(new ColorStateList(states, new int[]{ACCENT, 0xFF24332F}));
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
            FrameLayout ib = iconBox(c, iconRes, ACCENT, SURFACE2, 32, 11, 17, 0);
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
            r.setBackground(new RippleDrawable(ColorStateList.valueOf(0x14FFFFFF), null, shape(0xFFFFFFFF, 20, 0)));
            onClick(r, click);
        }
        return r;
    }
}
