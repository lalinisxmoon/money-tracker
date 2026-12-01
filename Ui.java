package com.catatuang.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.HashMap;
import java.util.Map;

/** Gaya "Pemburu Hemat": maroon lembut, pastel, sudut bulat, font Fredoka + Nunito. */
final class Ui {
    private Ui() {}

    // Palet
    static final int MAROON = 0xFFA14D62, MAROON_DARK = 0xFF7C3247, ROSE = 0xFFFBE4E8, BLUSH = 0xFFFFF5F4,
            CARD = 0xFFFFFFFF, INK = 0xFF3D2329, MUTED = 0xFF7E6368, SOFT = 0xFF9C8388, LINE = 0xFFEBD7DB,
            MIST = 0xFFF6EDEE, OUT = 0xFF9E3550, IN = 0xFF2F7A57, BUTTER = 0xFFFFF1C9, BUTTER_INK = 0xFF7A5A10,
            GOLD = 0xFFE7A93A, WHITE = 0xFFFFFFFF, DANGER_BG = 0xFFFDECEC;
    // Pasangan pastel (latar, ikon)
    static final int[] PEACH = {0xFFFFE3D3, 0xFFB5643A}, PINK = {0xFFFBE4E8, 0xFFA14D62}, YELLOW = {0xFFFFF1C9, 0xFF9A7420},
            LILAC = {0xFFECE3F7, 0xFF7B5BA6}, SKY = {0xFFDDEBF8, 0xFF3E6E9E}, MINT = {0xFFDDF1E6, 0xFF3F7D5F},
            GREY = {0xFFF6EDEE, 0xFF7E6368};

    // ---------- Font ----------
    private static final Map<String, Typeface> FONTS = new HashMap<>();

    /** w = 400..900. title=true memakai Fredoka (judul), selain itu Nunito. */
    static Typeface font(Context c, boolean title, int w) {
        String key = (title ? "F" : "N") + w;
        Typeface t = FONTS.get(key);
        if (t != null) return t;
        String path = title ? "fonts/Fredoka.ttf" : "fonts/Nunito.ttf";
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                t = new Typeface.Builder(c.getAssets(), path).setFontVariationSettings("'wght' " + w).build();
            } else {
                t = Typeface.createFromAsset(c.getAssets(), path);
                if (w >= 700) t = Typeface.create(t, Typeface.BOLD);
            }
        } catch (Exception e) {
            t = w >= 700 ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT;
        }
        FONTS.put(key, t);
        return t;
    }

    static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }

    static GradientDrawable round(int color, float radiusPx) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radiusPx);
        return g;
    }

    static GradientDrawable outline(int fill, int stroke, int strokePx, float radiusPx) {
        GradientDrawable g = round(fill, radiusPx);
        g.setStroke(strokePx, stroke);
        return g;
    }

    static GradientDrawable oval(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        return g;
    }

    static LinearLayout vbox(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout hbox(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    /** Kartu putih membulat dengan bayangan lembut. */
    static LinearLayout card(Context c) {
        LinearLayout l = vbox(c);
        int p = dp(c, 18);
        l.setPadding(p, p, p, p);
        l.setBackground(round(CARD, dp(c, 28)));
        if (Build.VERSION.SDK_INT >= 28) {
            l.setOutlineAmbientShadowColor(MAROON);
            l.setOutlineSpotShadowColor(MAROON);
        }
        if (Build.VERSION.SDK_INT >= 21) l.setElevation(dp(c, 3));
        l.setLayoutParams(margins(c, -1, -2, 16, 7, 16, 7));
        return l;
    }

    static LinearLayout.LayoutParams margins(Context c, int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, h);
        lp.setMargins(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
        return lp;
    }

    /** Teks isi (Nunito). */
    static TextView text(Context c, String s, float sp, int color, int weight) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(font(c, false, weight));
        t.setIncludeFontPadding(true);
        return t;
    }

    /** Kompatibel dengan kode lama: bold=true → 800. */
    static TextView text(Context c, String s, float sp, int color, boolean bold) {
        return text(c, s, sp, color, bold ? 800 : 600);
    }

    /** Teks judul (Fredoka). */
    static TextView title(Context c, String s, float sp, int color) {
        TextView t = text(c, s, sp, color, 600);
        t.setTypeface(font(c, true, 600));
        return t;
    }

    static TextView number(Context c, String s, float sp, int color) {
        TextView t = text(c, s, sp, color, 700);
        t.setTypeface(font(c, true, 700));
        t.setSingleLine(true);
        return t;
    }

    /** Tombol pil. */
    static TextView button(Context c, String s, int bg, int fg) {
        TextView b = text(c, s, 15, fg, 900);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(c, 52));
        b.setPadding(dp(c, 18), dp(c, 12), dp(c, 18), dp(c, 12));
        b.setBackground(round(bg, dp(c, 999)));
        b.setClickable(true);
        b.setFocusable(true);
        return b;
    }

    static TextView chip(Context c, String s, boolean selected) {
        TextView t = text(c, s, 13, selected ? WHITE : 0xFF5C434A, 800);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(c, 40));
        t.setPadding(dp(c, 15), dp(c, 8), dp(c, 15), dp(c, 8));
        t.setBackground(selected ? round(MAROON, dp(c, 999)) : outline(WHITE, LINE, dp(c, 1), dp(c, 999)));
        t.setClickable(true);
        return t;
    }

    static Drawable tinted(Context c, int res, int color) {
        Drawable d = c.getResources().getDrawable(res, c.getTheme()).mutate();
        d.setTint(color);
        return d;
    }

    static ImageView icon(Context c, int res, int color, int sizeDp) {
        ImageView iv = new ImageView(c);
        iv.setImageDrawable(color == 0 ? c.getResources().getDrawable(res, c.getTheme()) : tinted(c, res, color));
        iv.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        return iv;
    }

    /** Kotak ikon pastel bulat. */
    static FrameLayout iconTile(Context c, int res, int[] pair, int sizeDp, int radiusDp) {
        FrameLayout f = new FrameLayout(c);
        f.setBackground(round(pair[0], dp(c, radiusDp)));
        ImageView iv = new ImageView(c);
        iv.setImageDrawable(tinted(c, res, pair[1]));
        int ic = Math.round(sizeDp * 0.46f);
        f.addView(iv, new FrameLayout.LayoutParams(dp(c, ic), dp(c, ic), Gravity.CENTER));
        f.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        return f;
    }

    static EditText input(Context c, String hint) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setHintTextColor(SOFT);
        e.setTextSize(15);
        e.setTextColor(INK);
        e.setTypeface(font(c, false, 700));
        e.setSingleLine(true);
        e.setPadding(dp(c, 18), dp(c, 12), dp(c, 18), dp(c, 12));
        e.setBackground(round(WHITE, dp(c, 999)));
        if (Build.VERSION.SDK_INT >= 21) e.setBackgroundTintList(null);
        return e;
    }

    /** EditText nominal dengan titik ribuan otomatis. */
    static EditText money(Context c) {
        final EditText e = input(c, "0");
        e.setInputType(InputType.TYPE_CLASS_NUMBER);
        e.setTextSize(26);
        e.setTypeface(font(c, true, 700));
        e.setTextColor(OUT);
        e.addTextChangedListener(new TextWatcher() {
            boolean busy;
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int d) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int d) {}
            @Override public void afterTextChanged(Editable s) {
                if (busy) return;
                busy = true;
                String digits = s.toString().replaceAll("[^0-9]", "");
                if (digits.length() > 13) digits = digits.substring(0, 13);
                String f = digits.isEmpty() ? "" : Finance.rupiah(Long.parseLong(digits)).substring(2);
                if (!f.equals(s.toString())) { e.setText(f); e.setSelection(f.length()); }
                busy = false;
            }
        });
        return e;
    }

    static long moneyValue(EditText e) {
        String d = e.getText().toString().replaceAll("[^0-9]", "");
        if (d.isEmpty()) return 0;
        try { return Long.parseLong(d); } catch (NumberFormatException x) { return 0; }
    }

    static View space(Context c, int dp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(c, dp)));
        return v;
    }

    static LinearLayout.LayoutParams weight(float w) {
        return new LinearLayout.LayoutParams(0, -2, w);
    }

    static void pressable(View v) {
        if (Build.VERSION.SDK_INT >= 21) {
            v.setForeground(null);
            v.setStateListAnimator(null);
        }
        v.setClickable(true);
    }

    static ColorStateList csl(int c) { return ColorStateList.valueOf(c); }

    // ---------- Kategori: ikon & warna ----------
    static int catIcon(String cat) {
        if (cat == null) return R.drawable.cat_more;
        switch (cat) {
            case "Makan & Minum": return R.drawable.cat_food;
            case "Belanja": return R.drawable.cat_bag;
            case "Transport": return R.drawable.cat_car;
            case "Tagihan & Pulsa": return R.drawable.cat_bill;
            case "Transfer Keluar": return R.drawable.cat_transfer;
            case "Kesehatan": return R.drawable.cat_health;
            case "Pendidikan": return R.drawable.cat_book;
            case "Sedekah & Infaq": return R.drawable.cat_heart;
            case "Hiburan": return R.drawable.cat_fun;
            case "Keluarga": return R.drawable.cat_family;
            case "Tarik Tunai": return R.drawable.cat_atm;
            case "Pindah Dana": return R.drawable.cat_move;
            case "Gaji": return R.drawable.cat_work;
            case "Transfer Masuk": return R.drawable.cat_in;
            case "Usaha": return R.drawable.cat_store;
            case "Hadiah": return R.drawable.cat_gift;
            case "Refund/Cashback": return R.drawable.cat_refund;
            default: return R.drawable.cat_more;
        }
    }

    static int[] catColors(String cat) {
        if (cat == null) return GREY;
        switch (cat) {
            case "Makan & Minum": case "Kesehatan": case "Usaha": return PEACH;
            case "Belanja": case "Keluarga": return PINK;
            case "Transport": case "Tarik Tunai": case "Hadiah": return YELLOW;
            case "Tagihan & Pulsa": case "Hiburan": return LILAC;
            case "Transfer Keluar": case "Pendidikan": return SKY;
            case "Sedekah & Infaq": case "Gaji": case "Transfer Masuk": case "Refund/Cashback": return MINT;
            default: return GREY;
        }
    }

    /** Warna untuk diagram (urutan peringkat). */
    static final int[] CHART = {0xFFA14D62, 0xFFF3A9B9, 0xFFF2C46D, 0xFFB9A3DA, 0xFF8FCFB0, 0xFF9CC3E8, 0xFFE8D5D9};

    /** Nama pendek kategori untuk ubin kecil. */
    static String shortCat(String cat) {
        switch (cat) {
            case "Makan & Minum": return "Makan";
            case "Tagihan & Pulsa": return "Tagihan";
            case "Transfer Keluar": return "Transfer";
            case "Sedekah & Infaq": return "Sedekah";
            case "Transfer Masuk": return "Transfer";
            case "Refund/Cashback": return "Cashback";
            case "Pindah Dana": return "Pindah";
            case "Tarik Tunai": return "Tarik tunai";
            default: return cat;
        }
    }

    /** Layout yang membungkus anak-anaknya ke baris berikut (untuk chip). */
    static final class Flow extends ViewGroup {
        final int gap;
        Flow(Context c) { super(c); gap = dp(c, 8); }

        @Override protected void onMeasure(int wSpec, int hSpec) {
            int maxW = MeasureSpec.getSize(wSpec) - getPaddingLeft() - getPaddingRight();
            int x = 0, y = 0, rowH = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View ch = getChildAt(i);
                if (ch.getVisibility() == GONE) continue;
                ch.measure(MeasureSpec.makeMeasureSpec(maxW, MeasureSpec.AT_MOST), MeasureSpec.UNSPECIFIED);
                int w = ch.getMeasuredWidth(), h = ch.getMeasuredHeight();
                if (x > 0 && x + w > maxW) { x = 0; y += rowH + gap; rowH = 0; }
                x += w + gap;
                rowH = Math.max(rowH, h);
            }
            setMeasuredDimension(MeasureSpec.getSize(wSpec), y + rowH + getPaddingTop() + getPaddingBottom());
        }

        @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
            int maxW = r - l - getPaddingLeft() - getPaddingRight();
            int x = 0, y = 0, rowH = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View ch = getChildAt(i);
                if (ch.getVisibility() == GONE) continue;
                int w = ch.getMeasuredWidth(), h = ch.getMeasuredHeight();
                if (x > 0 && x + w > maxW) { x = 0; y += rowH + gap; rowH = 0; }
                ch.layout(getPaddingLeft() + x, getPaddingTop() + y, getPaddingLeft() + x + w, getPaddingTop() + y + h);
                x += w + gap;
                rowH = Math.max(rowH, h);
            }
        }
    }

    /** Grid sederhana dengan kolom sama lebar. */
    static final class Grid extends ViewGroup {
        final int cols, gap;
        Grid(Context c, int cols, int gapDp) { super(c); this.cols = cols; this.gap = dp(c, gapDp); }

        @Override protected void onMeasure(int wSpec, int hSpec) {
            int w = MeasureSpec.getSize(wSpec);
            int cw = (w - gap * (cols - 1)) / cols;
            int y = 0, rowH = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View ch = getChildAt(i);
                ch.measure(MeasureSpec.makeMeasureSpec(cw, MeasureSpec.EXACTLY), MeasureSpec.UNSPECIFIED);
                rowH = Math.max(rowH, ch.getMeasuredHeight());
                if (i % cols == cols - 1 || i == getChildCount() - 1) { y += rowH + (i == getChildCount() - 1 ? 0 : gap); rowH = 0; }
            }
            // samakan tinggi per baris
            setMeasuredDimension(w, y);
        }

        @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
            int w = r - l;
            int cw = (w - gap * (cols - 1)) / cols;
            int y = 0;
            for (int row = 0; row * cols < getChildCount(); row++) {
                int rowH = 0;
                for (int k = 0; k < cols && row * cols + k < getChildCount(); k++)
                    rowH = Math.max(rowH, getChildAt(row * cols + k).getMeasuredHeight());
                for (int k = 0; k < cols && row * cols + k < getChildCount(); k++) {
                    View ch = getChildAt(row * cols + k);
                    int x = k * (cw + gap);
                    if (ch.getMeasuredHeight() != rowH)
                        ch.measure(MeasureSpec.makeMeasureSpec(cw, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(rowH, MeasureSpec.EXACTLY));
                    ch.layout(x, y, x + cw, y + rowH);
                }
                y += rowH + gap;
            }
        }
    }
}
