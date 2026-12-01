package com.catatuang.app;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;


/** Catat uang cash dengan keypad besar — dibuka dari tombol + atau pengingat harian. */
public class CashActivity extends Activity {

    private long value = 0;
    private String category = "Makan & Minum";
    private boolean yesterday = false;
    private TextView amountView, dayChip;
    private LinearLayout catRow;
    private EditText note;

    private static final String[] CATS = {"Makan & Minum", "Transport", "Belanja", "Sedekah & Infaq", "Keluarga",
            "Tagihan & Pulsa", "Kesehatan", "Pendidikan", "Hiburan", "Lainnya"};

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN | WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN);
        if (Build.VERSION.SDK_INT >= 21) {
            getWindow().setStatusBarColor(Ui.BLUSH);
            getWindow().setNavigationBarColor(Ui.BLUSH);
        }
        if (Build.VERSION.SDK_INT >= 23) getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        Notifier.cancel(this, 900);

        LinearLayout root = Ui.vbox(this);
        root.setBackgroundColor(Ui.BLUSH);
        root.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 16));

        // Kartu pengingat dengan maskot
        long d0 = Finance.startOfDay(System.currentTimeMillis());
        long cash = Db.get(this).sum("OUT", d0, d0 + 86_400_000L, Finance.CASH);
        long limit = Finance.prefs(this).getLong("cash_limit", 0);
        LinearLayout rem = Ui.hbox(this);
        rem.setBackground(Ui.round(Ui.MAROON, Ui.dp(this, 28)));
        if (Build.VERSION.SDK_INT >= 21) rem.setElevation(Ui.dp(this, 6));
        rem.setPadding(Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 10));
        rem.addView(Ui.icon(this, R.drawable.mascot_ask, 0, 70));
        LinearLayout rt = Ui.vbox(this);
        rt.setPadding(Ui.dp(this, 8), 0, 0, 0);
        boolean fromReminder = getIntent().getBooleanExtra("reminder", false);
        rt.addView(Ui.text(this, fromReminder ? "Pengingat harian" : "Catatan cash", 12, 0xD9FFFFFF, 800));
        rt.addView(Ui.title(this, "Psst… tadi jajan pakai cash?", 17, Ui.WHITE));
        rt.addView(Ui.text(this, "Cash hari ini " + Finance.rupiah(cash) + (limit > 0 ? " dari batas " + Finance.rupiah(limit) : ""), 12, 0xE6FFFFFF, 700));
        rem.addView(rt, Ui.weight(1));
        root.addView(rem);

        // Judul
        LinearLayout head = Ui.hbox(this);
        head.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 10));
        FrameLayout close = new FrameLayout(this);
        close.setBackground(Ui.oval(Ui.WHITE));
        close.setContentDescription("Tutup");
        close.addView(Ui.icon(this, R.drawable.ic_close, Ui.INK, 20), new FrameLayout.LayoutParams(Ui.dp(this, 20), Ui.dp(this, 20), Gravity.CENTER));
        close.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { finish(); } });
        head.addView(close, new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));
        TextView title = Ui.title(this, "Catat uang cash", 22, Ui.MAROON_DARK);
        title.setPadding(Ui.dp(this, 10), 0, 0, 0);
        head.addView(title, Ui.weight(1));
        dayChip = Ui.text(this, "", 12, Ui.BUTTER_INK, 900);
        dayChip.setBackground(Ui.round(Ui.BUTTER, Ui.dp(this, 999)));
        dayChip.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        dayChip.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { yesterday = !yesterday; refreshDay(); } });
        head.addView(dayChip);
        refreshDay();
        root.addView(head);

        // Nominal + tombol cepat
        LinearLayout amt = Ui.vbox(this);
        amt.setGravity(Gravity.CENTER_HORIZONTAL);
        amt.setBackground(Ui.round(Ui.WHITE, Ui.dp(this, 30)));
        if (Build.VERSION.SDK_INT >= 21) amt.setElevation(Ui.dp(this, 2));
        amt.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 14));
        amt.addView(Ui.text(this, "Uang yang keluar", 13, Ui.MUTED, 800));
        amountView = Ui.number(this, "Rp0", 38, Ui.OUT);
        amt.addView(amountView);
        LinearLayout quick = Ui.hbox(this);
        quick.setGravity(Gravity.CENTER);
        quick.setPadding(0, Ui.dp(this, 6), 0, 0);
        for (final int q : new int[]{5000, 10000, 20000, 50000}) {
            TextView c = Ui.text(this, "+" + (q / 1000) + "rb", 13, Ui.MAROON_DARK, 900);
            c.setGravity(Gravity.CENTER);
            c.setBackground(Ui.round(Ui.ROSE, Ui.dp(this, 999)));
            c.setMinHeight(Ui.dp(this, 38));
            c.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), 0);
            c.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { setValue(value + q); } });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMargins(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
            quick.addView(c, lp);
        }
        amt.addView(quick);
        root.addView(amt);

        // Kategori (geser)
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        catRow = Ui.hbox(this);
        catRow.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 4));
        hs.addView(catRow);
        root.addView(hs);
        buildCats();

        note = Ui.input(this, "Catatan (mis. parkir, gorengan)");
        note.setTextSize(14);
        note.setMinHeight(Ui.dp(this, 44));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(-1, -2);
        nlp.topMargin = Ui.dp(this, 6);
        root.addView(note, nlp);

        // Keypad
        LinearLayout pad = Ui.vbox(this);
        String[][] keys = {{"1", "2", "3"}, {"4", "5", "6"}, {"7", "8", "9"}, {"000", "0", "⌫"}};
        for (String[] row : keys) {
            LinearLayout r = Ui.hbox(this);
            for (final String k : row) {
                TextView key = Ui.number(this, k, 24, 0xFF5C434A);
                key.setGravity(Gravity.CENTER);
                key.setBackground(Ui.round(Ui.WHITE, Ui.dp(this, 24)));
                key.setContentDescription("⌫".equals(k) ? "Hapus angka" : k);
                key.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { press(k); } });
                if ("⌫".equals(k)) key.setOnLongClickListener(new View.OnLongClickListener() {
                    @Override public boolean onLongClick(View v) { setValue(0); return true; }
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1);
                lp.setMargins(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
                r.addView(key, lp);
            }
            pad.addView(r, new LinearLayout.LayoutParams(-1, 0, 1));
        }
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, 0, 1);
        plp.setMargins(-Ui.dp(this, 4), Ui.dp(this, 6), -Ui.dp(this, 4), Ui.dp(this, 8));
        pad.setMinimumHeight(Ui.dp(this, 200));
        root.addView(pad, plp);

        // Tombol
        LinearLayout btns = Ui.hbox(this);
        TextView none = Ui.button(this, "Tidak ada", Ui.MIST, Ui.MAROON_DARK);
        none.setTextSize(14);
        none.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            boolean first = !Game.cashCheckedToday(CashActivity.this);
            Game.markCashChecked(CashActivity.this);
            if (first) Game.addXp(CashActivity.this, 5);
            Toast.makeText(CashActivity.this, first ? "Hemat banget hari ini!  +5 XP" : "Oke, tercatat", Toast.LENGTH_SHORT).show();
            finish();
        }});
        LinearLayout.LayoutParams l1 = Ui.weight(1); l1.rightMargin = Ui.dp(this, 10);
        btns.addView(none, l1);
        TextView save = Ui.button(this, "Simpan  +20 XP", Ui.MAROON, Ui.WHITE);
        if (Build.VERSION.SDK_INT >= 21) save.setElevation(Ui.dp(this, 4));
        save.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { save(); } });
        btns.addView(save, Ui.weight(1.6f));
        root.addView(btns);

        setContentView(root);
    }

    private void refreshDay() {
        dayChip.setText(yesterday ? "Kemarin  ⇄" : "Hari ini  ⇄");
    }

    private void buildCats() {
        catRow.removeAllViews();
        for (final String c : CATS) {
            boolean on = c.equals(category);
            LinearLayout chip = Ui.hbox(this);
            chip.setBackground(on ? Ui.round(Ui.MAROON, Ui.dp(this, 999)) : Ui.outline(Ui.WHITE, Ui.LINE, Ui.dp(this, 1), Ui.dp(this, 999)));
            chip.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 14), 0);
            chip.setMinimumHeight(Ui.dp(this, 42));
            ImageView ic = Ui.icon(this, Ui.catIcon(c), on ? Ui.WHITE : Ui.catColors(c)[1], 18);
            chip.addView(ic);
            TextView t = Ui.text(this, " " + Ui.shortCat(c), 13, on ? Ui.WHITE : 0xFF5C434A, 800);
            chip.addView(t);
            chip.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { category = c; buildCats(); } });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, Ui.dp(this, 42));
            lp.rightMargin = Ui.dp(this, 8);
            catRow.addView(chip, lp);
        }
    }

    private void press(String k) {
        if ("⌫".equals(k)) { setValue(value / 10); return; }
        String s = (value == 0 ? "" : String.valueOf(value)) + k;
        if (s.length() > 12) return;
        try { setValue(Long.parseLong(s)); } catch (NumberFormatException ignored) {}
    }

    private void setValue(long v) {
        value = Math.max(0, Math.min(v, 999_999_999_999L));
        amountView.setText(Finance.rupiah(value));
    }

    private void save() {
        if (value <= 0) { Toast.makeText(this, "Isi nominal dulu ya", Toast.LENGTH_SHORT).show(); return; }
        Db.Tx t = new Db.Tx();
        t.amount = value;
        t.type = "OUT";
        t.category = category;
        t.source = Finance.CASH;
        t.note = note.getText().toString().trim();
        t.ts = System.currentTimeMillis() - (yesterday ? 86_400_000L : 0);
        Db.get(this).save(t);
        Game.addXp(this, 20);
        if (!yesterday) Game.markCashChecked(this);
        Notifier.checkLimit(this, t);
        Toast.makeText(this, "Tersimpan " + Finance.rupiah(value) + "  +20 XP", Toast.LENGTH_SHORT).show();
        finish();
    }

}
