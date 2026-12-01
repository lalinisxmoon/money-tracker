package com.catatuang.app;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Calendar;
import java.util.LinkedHashSet;
import java.util.Set;

/** Lembar pop-up untuk mengecek / mengubah transaksi (dari notifikasi atau manual). */
public class PopupActivity extends Activity {

    private Db.Tx tx;
    private String type, category, source;
    private long ts;
    private EditText amount, note;
    private Ui.Grid catBox;
    private Ui.Flow srcBox;
    private TextView btnOut, btnIn, dateBtn;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        if (Build.VERSION.SDK_INT >= 21) {
            getWindow().setStatusBarColor(0x00000000);
            getWindow().setNavigationBarColor(Ui.BLUSH);
        }

        // Mode cash diarahkan ke layar keypad
        if (getIntent().getBooleanExtra("cash", false) && getIntent().getLongExtra("id", -1) <= 0) {
            startActivity(new android.content.Intent(this, CashActivity.class)
                    .putExtra("reminder", getIntent().getBooleanExtra("reminder", false))
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));
            finish();
            return;
        }

        long id = getIntent().getLongExtra("id", -1);
        if (id > 0) tx = Db.get(this).find(id);
        if (id > 0 && tx == null) { finish(); return; }

        if (tx != null) {
            type = tx.type; category = tx.category; source = tx.source; ts = tx.ts;
            Notifier.cancel(this, (int) (1000 + tx.id));
        } else {
            type = "OUT"; category = null; ts = System.currentTimeMillis();
            String pre = getIntent().getStringExtra("src");
            source = pre != null ? pre : Finance.CASH;
        }
        boolean fresh = tx != null && tx.status == 0;

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xB34A2A33);
        root.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { finish(); } });

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout column = Ui.vbox(this);
        column.setGravity(Gravity.BOTTOM);
        column.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { finish(); } });
        sv.addView(column);
        sv.setFillViewport(true);
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));

        // Maskot + gelembung bicara
        LinearLayout mascotRow = Ui.hbox(this);
        mascotRow.setGravity(Gravity.BOTTOM | Gravity.END);
        mascotRow.setPadding(Ui.dp(this, 24), Ui.dp(this, 40), Ui.dp(this, 22), 0);
        TextView bubble = Ui.text(this, fresh ? "Ketemu transaksi baru! Masuk kategori apa ya?" :
                tx != null ? "Mau ubah apa nih?" : "Catat transaksi baru, yuk!", 13, Ui.MAROON_DARK, 800);
        GradientDrawable bb = new GradientDrawable();
        bb.setColor(Ui.WHITE);
        float r = Ui.dp(this, 20), s = Ui.dp(this, 4);
        bb.setCornerRadii(new float[]{r, r, r, r, s, s, r, r});
        bubble.setBackground(bb);
        bubble.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        bubble.setMaxWidth(Ui.dp(this, 210));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-2, -2);
        blp.bottomMargin = Ui.dp(this, 40);
        mascotRow.addView(bubble, blp);
        mascotRow.addView(Ui.icon(this, R.drawable.mascot_peek, 0, 96));
        column.addView(mascotRow);

        LinearLayout sheet = Ui.vbox(this);
        sheet.setPadding(Ui.dp(this, 20), Ui.dp(this, 12), Ui.dp(this, 20), Ui.dp(this, 22));
        float rr = Ui.dp(this, 34);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Ui.BLUSH);
        bg.setCornerRadii(new float[]{rr, rr, rr, rr, 0, 0, 0, 0});
        sheet.setBackground(bg);
        sheet.setClickable(true);
        column.addView(sheet, new LinearLayout.LayoutParams(-1, -2));

        View handle = new View(this);
        handle.setBackground(Ui.round(0xFFE9CFD4, Ui.dp(this, 999)));
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 5));
        hl.gravity = Gravity.CENTER_HORIZONTAL;
        hl.bottomMargin = Ui.dp(this, 12);
        sheet.addView(handle, hl);

        String head = tx != null && tx.pkg != null ? "DARI NOTIFIKASI " + tx.source.toUpperCase() + " · " + Finance.fmt("HH.mm", tx.ts)
                : tx != null ? "UBAH TRANSAKSI" : "TRANSAKSI BARU";
        TextView h = Ui.text(this, head, 12, Ui.MAROON, 900);
        h.setLetterSpacing(0.06f);
        h.setGravity(Gravity.CENTER);
        sheet.addView(h, new LinearLayout.LayoutParams(-1, -2));

        amount = Ui.money(this);
        amount.setTextSize(38);
        amount.setGravity(Gravity.CENTER);
        amount.setBackground(null);
        amount.setPadding(0, Ui.dp(this, 2), 0, 0);
        if (tx != null) amount.setText(String.valueOf(tx.amount));
        String preRaw = getIntent().getStringExtra("raw");
        if (tx == null && preRaw != null) {
            long a = Parser.findAmount(preRaw);
            if (a > 0) amount.setText(String.valueOf(a));
        }
        sheet.addView(amount, new LinearLayout.LayoutParams(-1, -2));
        if (tx != null && tx.note != null && !tx.note.isEmpty()) {
            TextView m = Ui.text(this, tx.note, 15, Ui.INK, 800);
            m.setGravity(Gravity.CENTER);
            sheet.addView(m, new LinearLayout.LayoutParams(-1, -2));
        }
        sheet.addView(Ui.space(this, 12));

        // Keluar / Masuk
        LinearLayout seg = Ui.hbox(this);
        seg.setBackground(Ui.round(0xFFF6E6E9, Ui.dp(this, 999)));
        seg.setPadding(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
        btnOut = segBtn("Keluar");
        btnIn = segBtn("Masuk");
        seg.addView(btnOut, Ui.weight(1));
        seg.addView(btnIn, Ui.weight(1));
        btnOut.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { setType("OUT"); } });
        btnIn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { setType("IN"); } });
        sheet.addView(seg);
        sheet.addView(Ui.space(this, 14));

        catBox = new Ui.Grid(this, 4, 8);
        sheet.addView(catBox, new LinearLayout.LayoutParams(-1, -2));
        sheet.addView(Ui.space(this, 14));

        sheet.addView(Ui.text(this, "Sumber dana", 13, 0xFF5C434A, 800));
        sheet.addView(Ui.space(this, 6));
        srcBox = new Ui.Flow(this);
        sheet.addView(srcBox);
        sheet.addView(Ui.space(this, 12));

        note = Ui.input(this, "Catatan (opsional)");
        if (tx != null && tx.note != null) note.setText(tx.note);
        sheet.addView(note, new LinearLayout.LayoutParams(-1, -2));

        dateBtn = Ui.text(this, "", 13, Ui.MAROON, 800);
        dateBtn.setPadding(Ui.dp(this, 4), Ui.dp(this, 12), 0, Ui.dp(this, 4));
        dateBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { pickDate(); } });
        sheet.addView(dateBtn);
        refreshDate();

        if (tx != null && tx.raw != null && !tx.raw.isEmpty()) {
            TextView raw = Ui.text(this, "“" + tx.raw + "”", 12, Ui.MUTED, 600);
            raw.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
            raw.setBackground(Ui.round(0xFFF6E6E9, Ui.dp(this, 18)));
            raw.setMaxLines(4);
            sheet.addView(Ui.space(this, 6));
            sheet.addView(raw);
        }
        sheet.addView(Ui.space(this, 16));

        LinearLayout btns = Ui.hbox(this);
        TextView left;
        if (tx != null) {
            left = Ui.button(this, fresh ? "Bukan transaksi" : "Hapus", Ui.MIST, Ui.MAROON_DARK);
            left.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                Db.get(PopupActivity.this).delete(tx.id);
                Toast.makeText(PopupActivity.this, "Dihapus", Toast.LENGTH_SHORT).show();
                finish();
            }});
        } else {
            left = Ui.button(this, "Batal", Ui.MIST, Ui.MAROON_DARK);
            left.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { finish(); } });
        }
        left.setTextSize(14);
        LinearLayout.LayoutParams lp = Ui.weight(1); lp.rightMargin = Ui.dp(this, 10);
        btns.addView(left, lp);
        boolean earnsXp = tx == null || tx.status == 0;
        TextView save = Ui.button(this, earnsXp ? "Simpan  +10 XP" : "Simpan", Ui.MAROON, Ui.WHITE);
        if (Build.VERSION.SDK_INT >= 21) save.setElevation(Ui.dp(this, 4));
        save.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { save(); } });
        btns.addView(save, Ui.weight(1.4f));
        sheet.addView(btns);

        setContentView(root);
        setType(type);
    }

    private TextView segBtn(String s) {
        TextView t = Ui.text(this, s, 14, Ui.MUTED, 900);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(Ui.dp(this, 44));
        t.setClickable(true);
        return t;
    }

    private void setType(String t) {
        type = t;
        boolean out = "OUT".equals(t);
        btnOut.setBackground(out ? Ui.round(Ui.WHITE, Ui.dp(this, 999)) : null);
        btnOut.setTextColor(out ? Ui.OUT : Ui.MUTED);
        btnIn.setBackground(!out ? Ui.round(Ui.WHITE, Ui.dp(this, 999)) : null);
        btnIn.setTextColor(!out ? Ui.IN : Ui.MUTED);
        amount.setTextColor(out ? Ui.OUT : Ui.IN);
        String[] cats = out ? Finance.CAT_OUT : Finance.CAT_IN;
        if (category == null || !contains(cats, category)) category = out ? (Finance.CASH.equals(source) ? "Makan & Minum" : "Lainnya") : "Lainnya";
        buildCats();
        buildSources();
    }

    private void buildCats() {
        catBox.removeAllViews();
        for (final String c : "OUT".equals(type) ? Finance.CAT_OUT : Finance.CAT_IN) {
            boolean on = c.equals(category);
            LinearLayout tile = Ui.vbox(this);
            tile.setGravity(Gravity.CENTER_HORIZONTAL);
            tile.setPadding(Ui.dp(this, 2), Ui.dp(this, 10), Ui.dp(this, 2), Ui.dp(this, 8));
            tile.setBackground(on ? Ui.outline(Ui.WHITE, Ui.MAROON, Ui.dp(this, 2.5f), Ui.dp(this, 22))
                    : Ui.outline(Ui.WHITE, Ui.WHITE, Ui.dp(this, 2.5f), Ui.dp(this, 22)));
            tile.addView(Ui.iconTile(this, Ui.catIcon(c), Ui.catColors(c), 36, 14));
            TextView n = Ui.text(this, Ui.shortCat(c), 11, Ui.INK, 800);
            n.setGravity(Gravity.CENTER);
            n.setSingleLine(true);
            n.setPadding(0, Ui.dp(this, 6), 0, 0);
            tile.addView(n, new LinearLayout.LayoutParams(-1, -2));
            tile.setContentDescription(c);
            tile.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { category = c; buildCats(); } });
            catBox.addView(tile);
        }
    }

    private void buildSources() {
        srcBox.removeAllViews();
        Set<String> s = new LinkedHashSet<>();
        s.add(Finance.CASH);
        if (source != null) s.add(source);
        for (Db.Tx t : Db.get(this).query("source IS NOT NULL", null, "200")) {
            if (s.size() >= 8) break;
            s.add(t.source);
        }
        for (final String name : s) {
            TextView ch = Ui.chip(this, Finance.CASH.equals(name) ? "Cash" : name, name.equals(source));
            ch.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { source = name; buildSources(); } });
            srcBox.addView(ch);
        }
    }

    private void pickDate() {
        final Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ts);
        new DatePickerDialog(this, new DatePickerDialog.OnDateSetListener() {
            @Override public void onDateSet(DatePicker v, int y, int m, int d) {
                Calendar n = Calendar.getInstance();
                n.setTimeInMillis(ts);
                n.set(y, m, d);
                ts = n.getTimeInMillis();
                refreshDate();
            }
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void refreshDate() {
        long today = Finance.startOfDay(System.currentTimeMillis());
        String d;
        if (ts >= today) d = "Hari ini";
        else if (ts >= today - 86_400_000L) d = "Kemarin";
        else d = Finance.fmt("EEEE, d MMM yyyy", ts);
        dateBtn.setText("Tanggal: " + d + "  ·  ganti");
    }

    private void save() {
        long v = Ui.moneyValue(amount);
        if (v <= 0) { amount.setError("Isi nominal"); return; }
        boolean earnsXp = tx == null || tx.status == 0;
        Db.Tx t = tx != null ? tx : new Db.Tx();
        t.amount = v;
        t.type = type;
        t.category = category;
        t.source = source;
        t.note = note.getText().toString().trim();
        t.ts = ts;
        Db.get(this).save(t);
        if (earnsXp) Game.addXp(this, 10);
        if (Finance.CASH.equals(source) && ts >= Finance.startOfDay(System.currentTimeMillis())) Game.markCashChecked(this);
        if ("OUT".equals(type)) Notifier.checkLimit(this, t);
        Toast.makeText(this, "Tersimpan" + (earnsXp ? "  +10 XP" : ""), Toast.LENGTH_SHORT).show();
        finish();
    }

    private static boolean contains(String[] a, String s) {
        for (String x : a) if (x.equals(s)) return true;
        return false;
    }
}
