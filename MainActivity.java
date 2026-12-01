package com.catatuang.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Map;

public class MainActivity extends Activity {

    private static final int T_HOME = 0, T_LIST = 1, T_BADGE = 2, T_SET = 3;
    private int tab = T_HOME;
    private String filter = "ALL";
    private int year, month;
    private LinearLayout content;
    private ScrollView scroll;
    private final ImageView[] navIcons = new ImageView[4];
    private final FrameLayout[] navBtns = new FrameLayout[4];

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Notifier.channels(this);
        Notifier.scheduleAll(this);
        Calendar c = Calendar.getInstance();
        year = c.get(Calendar.YEAR);
        month = c.get(Calendar.MONTH);
        if (Build.VERSION.SDK_INT >= 21) {
            getWindow().setStatusBarColor(Ui.BLUSH);
            getWindow().setNavigationBarColor(Ui.BLUSH);
        }
        if (Build.VERSION.SDK_INT >= 23) {
            int f = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= 26) f |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            getWindow().getDecorView().setSystemUiVisibility(f);
        }

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Ui.BLUSH);

        scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        content = Ui.vbox(this);
        content.setPadding(0, 0, 0, Ui.dp(this, 120));
        scroll.addView(content);
        root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));

        root.addView(buildNav());
        setContentView(root);

        SharedPreferences p = Finance.prefs(this);
        if (!p.getBoolean("onboarded", false)) {
            p.edit().putBoolean("onboarded", true).apply();
            tab = T_SET;
        }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }
    }

    @Override protected void onResume() { super.onResume(); render(); }

    @Override public void onBackPressed() {
        if (tab != T_HOME) { tab = T_HOME; render(); } else super.onBackPressed();
    }

    // ============================ NAVIGASI ============================

    private View buildNav() {
        LinearLayout nav = Ui.hbox(this);
        nav.setBackground(Ui.round(Ui.WHITE, Ui.dp(this, 999)));
        if (Build.VERSION.SDK_INT >= 28) { nav.setOutlineSpotShadowColor(Ui.MAROON_DARK); nav.setOutlineAmbientShadowColor(Ui.MAROON_DARK); }
        if (Build.VERSION.SDK_INT >= 21) nav.setElevation(Ui.dp(this, 10));
        nav.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
        int[] icons = {R.drawable.ic_home, R.drawable.ic_list, R.drawable.ic_badge, R.drawable.ic_settings};
        String[] labels = {"Beranda", "Jurnal", "Lencana", "Atur"};
        for (int i = 0; i < 5; i++) {
            if (i == 2) {
                FrameLayout fab = new FrameLayout(this);
                fab.setBackground(Ui.oval(Ui.MAROON));
                if (Build.VERSION.SDK_INT >= 21) fab.setElevation(Ui.dp(this, 6));
                fab.setContentDescription("Catat cash");
                ImageView plus = new ImageView(this);
                plus.setImageDrawable(Ui.tinted(this, R.drawable.ic_plus, Ui.WHITE));
                fab.addView(plus, new FrameLayout.LayoutParams(Ui.dp(this, 28), Ui.dp(this, 28), Gravity.CENTER));
                fab.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { openCash(); } });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 60), Ui.dp(this, 60));
                lp.setMargins(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
                nav.addView(fab, lp);
                continue;
            }
            final int idx = i < 2 ? i : i - 1;
            FrameLayout btn = new FrameLayout(this);
            btn.setContentDescription(labels[idx]);
            ImageView iv = new ImageView(this);
            btn.addView(iv, new FrameLayout.LayoutParams(Ui.dp(this, 24), Ui.dp(this, 24), Gravity.CENTER));
            btn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                tab = idx; if (idx == T_LIST && !"PENDING".equals(filter)) filter = "ALL"; render(); scroll.scrollTo(0, 0);
            }});
            navIcons[idx] = iv;
            navBtns[idx] = btn;
            iv.setTag(icons[idx]);
            nav.addView(btn, new LinearLayout.LayoutParams(0, Ui.dp(this, 52), 1));
        }
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, Ui.dp(this, 74), Gravity.BOTTOM);
        lp.setMargins(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 16));
        nav.setLayoutParams(lp);
        return nav;
    }

    private void openCash() {
        startActivity(new Intent(this, CashActivity.class));
    }

    private void render() {
        for (int i = 0; i < 4; i++) {
            boolean on = i == tab;
            navIcons[i].setImageDrawable(Ui.tinted(this, (Integer) navIcons[i].getTag(), on ? Ui.MAROON : Ui.SOFT));
            navBtns[i].setBackground(on ? Ui.round(Ui.ROSE, Ui.dp(this, 999)) : null);
        }
        content.removeAllViews();
        if (tab == T_HOME) renderHome();
        else if (tab == T_LIST) renderList();
        else if (tab == T_BADGE) renderBadges();
        else renderSettings();
    }

    // ============================ BAGIAN UMUM ============================

    /** Area atas dengan lingkaran dekorasi. */
    private FrameLayout topArea(LinearLayout inner) {
        FrameLayout f = new FrameLayout(this);
        View b1 = new View(this);
        b1.setBackground(Ui.oval(Ui.ROSE));
        FrameLayout.LayoutParams l1 = new FrameLayout.LayoutParams(Ui.dp(this, 220), Ui.dp(this, 220), Gravity.END | Gravity.TOP);
        l1.setMargins(0, -Ui.dp(this, 70), -Ui.dp(this, 60), 0);
        f.addView(b1, l1);
        View b2 = new View(this);
        b2.setBackground(Ui.oval(0xFFFFEFD9));
        FrameLayout.LayoutParams l2 = new FrameLayout.LayoutParams(Ui.dp(this, 140), Ui.dp(this, 140), Gravity.START | Gravity.TOP);
        l2.setMargins(-Ui.dp(this, 70), Ui.dp(this, 40), 0, 0);
        f.addView(b2, l2);
        f.addView(inner, new FrameLayout.LayoutParams(-1, -2));
        f.setClipChildren(true);
        return f;
    }

    private LinearLayout pageHeader(String small, String big, View right) {
        LinearLayout row = Ui.hbox(this);
        row.setPadding(Ui.dp(this, 20), Ui.dp(this, 22), Ui.dp(this, 16), Ui.dp(this, 4));
        LinearLayout col = Ui.vbox(this);
        col.addView(Ui.text(this, small, 13, Ui.MUTED, 700));
        col.addView(Ui.title(this, big, 25, Ui.MAROON_DARK));
        row.addView(col, Ui.weight(1));
        if (right != null) row.addView(right);
        return row;
    }

    private View monthPill() {
        LinearLayout p = Ui.hbox(this);
        p.setBackground(Ui.round(Ui.WHITE, Ui.dp(this, 999)));
        if (Build.VERSION.SDK_INT >= 21) p.setElevation(Ui.dp(this, 2));
        ImageView prev = Ui.icon(this, R.drawable.ic_back, Ui.MAROON, 18);
        ImageView next = Ui.icon(this, R.drawable.ic_chevron, Ui.MAROON, 18);
        FrameLayout fp = new FrameLayout(this), fn = new FrameLayout(this);
        fp.addView(prev, new FrameLayout.LayoutParams(Ui.dp(this, 18), Ui.dp(this, 18), Gravity.CENTER));
        fn.addView(next, new FrameLayout.LayoutParams(Ui.dp(this, 18), Ui.dp(this, 18), Gravity.CENTER));
        fp.setContentDescription("Bulan sebelumnya");
        fn.setContentDescription("Bulan berikutnya");
        fp.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { shiftMonth(-1); } });
        fn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { shiftMonth(1); } });
        p.addView(fp, new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 44)));
        p.addView(Ui.text(this, Finance.fmt("MMM yyyy", Finance.startOfMonth(year, month)), 13, Ui.MAROON_DARK, 800));
        p.addView(fn, new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 44)));
        return p;
    }

    private void shiftMonth(int d) {
        Calendar c = Calendar.getInstance();
        c.clear(); c.set(year, month, 1); c.add(Calendar.MONTH, d);
        year = c.get(Calendar.YEAR); month = c.get(Calendar.MONTH);
        render();
    }

    private long monthEnd() {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(Finance.startOfMonth(year, month));
        c.add(Calendar.MONTH, 1);
        return c.getTimeInMillis();
    }

    private LinearLayout sectionTitle(String t, String right, View.OnClickListener l) {
        LinearLayout r = Ui.hbox(this);
        r.setPadding(Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 6));
        r.addView(Ui.title(this, t, 18, Ui.MAROON_DARK), Ui.weight(1));
        if (right != null) {
            TextView rt = Ui.text(this, right, 13, l != null ? Ui.MAROON : Ui.MUTED, 800);
            if (l != null) { rt.setOnClickListener(l); rt.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), 0, Ui.dp(this, 8)); }
            r.addView(rt);
        }
        content.addView(r);
        return r;
    }

    private static String shortRp(long v) {
        if (v >= 1_000_000) return String.format(java.util.Locale.US, "%.1fjt", v / 1_000_000.0).replace(".0jt", "jt").replace('.', ',');
        if (v >= 1000) return (v / 1000) + "rb";
        return String.valueOf(v);
    }

    // ============================ BERANDA ============================

    private void renderHome() {
        Db db = Db.get(this);
        long now = System.currentTimeMillis();
        long d0 = Finance.startOfDay(now), d1 = d0 + 86_400_000L;
        long m0 = Finance.startOfMonth(year, month), m1 = monthEnd();

        LinearLayout top = Ui.vbox(this);
        // Lv chip
        LinearLayout lv = Ui.hbox(this);
        lv.setBackground(Ui.round(Ui.WHITE, Ui.dp(this, 999)));
        if (Build.VERSION.SDK_INT >= 21) lv.setElevation(Ui.dp(this, 2));
        lv.setPadding(Ui.dp(this, 6), 0, Ui.dp(this, 14), 0);
        FrameLayout star = new FrameLayout(this);
        star.setBackground(Ui.oval(Ui.BUTTER));
        ImageView si = Ui.icon(this, R.drawable.ic_star, 0, 16);
        star.addView(si, new FrameLayout.LayoutParams(Ui.dp(this, 16), Ui.dp(this, 16), Gravity.CENTER));
        lv.addView(star, new LinearLayout.LayoutParams(Ui.dp(this, 30), Ui.dp(this, 30)));
        TextView lvT = Ui.text(this, "Lv." + Game.level(this), 13, Ui.MAROON_DARK, 900);
        lvT.setPadding(Ui.dp(this, 6), 0, 0, 0);
        lv.addView(lvT);
        lv.setMinimumHeight(Ui.dp(this, 44));
        lv.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { tab = T_BADGE; render(); } });
        top.addView(pageHeader(Finance.fmt("EEEE, d MMMM", now), "Halo, Pemburu Hemat!", lv));
        top.addView(heroCard(db.sum("IN", m0, m1, null), db.sum("OUT", m0, m1, null), m0));
        content.addView(topArea(top));

        if (!listenerEnabled()) {
            content.addView(alertCard(R.drawable.ic_bell, Ui.PEACH, "Baca notifikasi belum aktif",
                    "Ketuk untuk mengaktifkan supaya transaksi bank & e-wallet tercatat otomatis.",
                    new View.OnClickListener() { @Override public void onClick(View v) { tab = T_SET; render(); } }));
        }

        // Misi
        LinearLayout mc = Ui.card(this);
        mc.setPadding(Ui.dp(this, 18), Ui.dp(this, 16), Ui.dp(this, 18), Ui.dp(this, 8));
        List<Game.Mission> ms = Game.missions(this);
        int done = 0;
        for (Game.Mission m : ms) if (m.done) done++;
        LinearLayout mh = Ui.hbox(this);
        mh.addView(Ui.title(this, "Misi hari ini", 18, Ui.MAROON_DARK), Ui.weight(1));
        mh.addView(Ui.text(this, done + " / " + ms.size() + " selesai", 12, Ui.MUTED, 800));
        mc.addView(mh);
        for (final Game.Mission m : ms) mc.addView(missionRow(m));
        content.addView(mc);

        // Hari ini
        sectionTitle("Hari ini", db.query("ts>=? AND ts<?", new String[]{String.valueOf(d0), String.valueOf(d1)}, null).size() + " transaksi", null);
        LinearLayout tiles = Ui.hbox(this);
        tiles.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), 0);
        tiles.setGravity(Gravity.TOP);
        LinearLayout t1 = Ui.vbox(this);
        t1.setBackground(Ui.round(Ui.ROSE, Ui.dp(this, 24)));
        t1.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
        t1.addView(Ui.text(this, "Uang keluar", 12, Ui.MAROON_DARK, 800));
        t1.addView(Ui.number(this, Finance.rupiah(db.sum("OUT", d0, d1, null)), 21, Ui.MAROON_DARK));
        t1.addView(Ui.text(this, "Masuk " + Finance.rupiah(db.sum("IN", d0, d1, null)), 12, Ui.MUTED, 700));
        LinearLayout t2 = Ui.vbox(this);
        t2.setBackground(Ui.round(Ui.BUTTER, Ui.dp(this, 24)));
        t2.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
        long cash = db.sum("OUT", d0, d1, Finance.CASH);
        long limit = Finance.prefs(this).getLong("cash_limit", 0);
        t2.addView(Ui.text(this, "Uang cash", 12, Ui.BUTTER_INK, 800));
        t2.addView(Ui.number(this, Finance.rupiah(cash), 21, 0xFF5E4408));
        if (limit > 0) {
            t2.addView(progress(Math.min(1f, (float) cash / limit), Ui.WHITE, cash > limit ? Ui.OUT : Ui.GOLD, 8));
            t2.addView(Ui.text(this, cash <= limit ? "Masih aman, sisa " + shortRp(limit - cash) : "Lewat batas " + shortRp(cash - limit),
                    12, cash <= limit ? Ui.BUTTER_INK : Ui.OUT, 700));
        } else {
            t2.addView(Ui.text(this, "Belum ada batas harian", 12, Ui.BUTTER_INK, 700));
        }
        t2.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { openCash(); } });
        LinearLayout.LayoutParams w1 = Ui.weight(1); w1.rightMargin = Ui.dp(this, 5);
        LinearLayout.LayoutParams w2 = Ui.weight(1); w2.leftMargin = Ui.dp(this, 5);
        tiles.addView(t1, w1);
        tiles.addView(t2, w2);
        content.addView(tiles);

        // Jejak 7 hari
        LinearLayout wk = Ui.card(this);
        wk.setLayoutParams(Ui.margins(this, -1, -2, 16, 14, 16, 7));
        long[] vals = new long[7];
        long max = 1, sum = 0;
        for (int i = 0; i < 7; i++) {
            long s = d0 - (6 - i) * 86_400_000L;
            vals[i] = db.sum("OUT", s, s + 86_400_000L, null);
            max = Math.max(max, vals[i]);
            sum += vals[i];
        }
        LinearLayout wh = Ui.hbox(this);
        wh.addView(Ui.title(this, "Jejak 7 hari", 18, Ui.MAROON_DARK), Ui.weight(1));
        wh.addView(Ui.text(this, "rata-rata " + shortRp(sum / 7), 12, Ui.MUTED, 700));
        wk.addView(wh);
        LinearLayout chart = Ui.hbox(this);
        chart.setGravity(Gravity.BOTTOM);
        chart.setPadding(0, Ui.dp(this, 12), 0, 0);
        for (int i = 0; i < 7; i++) {
            long s = d0 - (6 - i) * 86_400_000L;
            boolean today = i == 6;
            LinearLayout col = Ui.vbox(this);
            col.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
            TextView v = Ui.text(this, vals[i] == 0 ? "" : shortRp(vals[i]), 10, today ? Ui.MAROON_DARK : Ui.SOFT, 800);
            v.setGravity(Gravity.CENTER);
            col.addView(v);
            View barv = new View(this);
            barv.setBackground(Ui.round(today ? Ui.MAROON : 0xFFF6D3DA, Ui.dp(this, 999)));
            int h = (int) (Ui.dp(this, 96) * vals[i] / max);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(Ui.dp(this, 22), Math.max(Ui.dp(this, 8), h));
            blp.topMargin = Ui.dp(this, 4);
            col.addView(barv, blp);
            TextView lbl = Ui.text(this, Finance.fmt("EEE", s), 11, today ? Ui.MAROON_DARK : Ui.SOFT, today ? 900 : 700);
            lbl.setGravity(Gravity.CENTER);
            lbl.setPadding(0, Ui.dp(this, 6), 0, 0);
            col.addView(lbl);
            chart.addView(col, new LinearLayout.LayoutParams(0, Ui.dp(this, 150), 1));
        }
        wk.addView(chart);
        content.addView(wk);

        // Donat kategori
        Map<String, Long> cats = db.groupBy("category", "OUT", m0, m1);
        long out = db.sum("OUT", m0, m1, null);
        if (!cats.isEmpty()) {
            LinearLayout dc = Ui.card(this);
            dc.addView(Ui.title(this, "Hasil buruan " + Finance.fmt("MMMM", m0), 18, Ui.MAROON_DARK));
            LinearLayout row = Ui.hbox(this);
            row.setPadding(0, Ui.dp(this, 14), 0, 0);
            FrameLayout donutBox = new FrameLayout(this);
            DonutView dv = new DonutView(this);
            List<String> names = new ArrayList<>();
            List<Long> vs = new ArrayList<>();
            long rest = 0;
            int k = 0;
            for (Map.Entry<String, Long> e : cats.entrySet()) {
                if (k < 5) { names.add(e.getKey()); vs.add(e.getValue()); } else rest += e.getValue();
                k++;
            }
            if (rest > 0) { names.add("Sisanya"); vs.add(rest); }
            float[] fv = new float[vs.size()];
            for (int i = 0; i < fv.length; i++) fv[i] = vs.get(i);
            dv.set(fv, Ui.CHART);
            donutBox.addView(dv, new FrameLayout.LayoutParams(-1, -1));
            LinearLayout mid = Ui.vbox(this);
            mid.setGravity(Gravity.CENTER);
            mid.addView(Ui.text(this, "Total", 11, Ui.MUTED, 700));
            mid.addView(Ui.number(this, shortRp(out), 16, Ui.MAROON_DARK));
            donutBox.addView(mid, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
            row.addView(donutBox, new LinearLayout.LayoutParams(Ui.dp(this, 132), Ui.dp(this, 132)));
            LinearLayout leg = Ui.vbox(this);
            leg.setPadding(Ui.dp(this, 16), 0, 0, 0);
            for (int i = 0; i < names.size(); i++) {
                LinearLayout lr = Ui.hbox(this);
                lr.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
                View dot = new View(this);
                dot.setBackground(Ui.oval(Ui.CHART[i % Ui.CHART.length]));
                lr.addView(dot, new LinearLayout.LayoutParams(Ui.dp(this, 12), Ui.dp(this, 12)));
                TextView nm = Ui.text(this, Ui.shortCat(names.get(i)), 13, Ui.INK, 700);
                nm.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 4), 0);
                nm.setSingleLine(true);
                nm.setEllipsize(TextUtils.TruncateAt.END);
                lr.addView(nm, Ui.weight(1));
                lr.addView(Ui.text(this, (vs.get(i) * 100 / Math.max(1, out)) + "%", 13, Ui.MAROON_DARK, 900));
                leg.addView(lr);
            }
            row.addView(leg, Ui.weight(1));
            dc.addView(row);

            // per sumber dana
            Map<String, Long> src = db.groupBy("source", "OUT", m0, m1);
            if (src.size() > 1) {
                dc.addView(Ui.space(this, 16));
                dc.addView(Ui.text(this, "Dari dompet mana", 13, Ui.MUTED, 800));
                for (Map.Entry<String, Long> e : src.entrySet()) {
                    LinearLayout sr = Ui.hbox(this);
                    sr.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 2));
                    sr.addView(Ui.text(this, Finance.CASH.equals(e.getKey()) ? "Cash" : e.getKey(), 13, Ui.INK, 700), Ui.weight(1));
                    sr.addView(Ui.text(this, Finance.rupiah(e.getValue()), 13, Ui.MAROON_DARK, 800));
                    dc.addView(sr);
                    dc.addView(progress((float) e.getValue() / Math.max(1, out), Ui.MIST,
                            Finance.CASH.equals(e.getKey()) ? Ui.GOLD : 0xFFF3A9B9, 7));
                }
            }
            content.addView(dc);
        }

        // Terakhir
        List<Db.Tx> recent = db.query(null, null, "5");
        if (!recent.isEmpty()) {
            sectionTitle("Terakhir", "Lihat semua", new View.OnClickListener() { @Override public void onClick(View v) { tab = T_LIST; filter = "ALL"; render(); scroll.scrollTo(0, 0); } });
            LinearLayout rc = Ui.card(this);
            rc.setPadding(Ui.dp(this, 14), Ui.dp(this, 4), Ui.dp(this, 14), Ui.dp(this, 4));
            rc.setLayoutParams(Ui.margins(this, -1, -2, 16, 0, 16, 7));
            for (Db.Tx t : recent) rc.addView(txRow(t, true));
            content.addView(rc);
        } else {
            LinearLayout empty = Ui.card(this);
            empty.setGravity(Gravity.CENTER_HORIZONTAL);
            empty.addView(Ui.icon(this, R.drawable.mascot_peek, 0, 96));
            TextView et = Ui.text(this, "Belum ada buruan. Transaksi dari bank & e-wallet akan muncul otomatis, dan uang cash bisa dicatat lewat tombol +.", 14, Ui.MUTED, 700);
            et.setGravity(Gravity.CENTER);
            empty.addView(et);
            content.addView(empty);
        }
    }

    private View heroCard(long in, long out, long m0) {
        FrameLayout hero = new FrameLayout(this);
        hero.setBackground(Ui.round(Ui.MAROON, Ui.dp(this, 32)));
        if (Build.VERSION.SDK_INT >= 28) { hero.setOutlineSpotShadowColor(Ui.MAROON); hero.setOutlineAmbientShadowColor(Ui.MAROON); }
        if (Build.VERSION.SDK_INT >= 21) { hero.setElevation(Ui.dp(this, 8)); hero.setClipToOutline(true); }
        View blob = new View(this);
        blob.setBackground(Ui.oval(0x1AFFFFFF));
        FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(Ui.dp(this, 170), Ui.dp(this, 170), Gravity.END | Gravity.BOTTOM);
        bl.setMargins(0, 0, -Ui.dp(this, 30), -Ui.dp(this, 40));
        hero.addView(blob, bl);
        View blob2 = new View(this);
        blob2.setBackground(Ui.oval(0x14FFFFFF));
        FrameLayout.LayoutParams bl2 = new FrameLayout.LayoutParams(Ui.dp(this, 70), Ui.dp(this, 70), Gravity.TOP);
        bl2.setMargins(Ui.dp(this, 150), -Ui.dp(this, 30), 0, 0);
        hero.addView(blob2, bl2);

        LinearLayout in_ = Ui.vbox(this);
        in_.setPadding(Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 18));
        LinearLayout tagRow = Ui.hbox(this);
        TextView tag = Ui.text(this, "KARTU PEMBURU", 11, Ui.WHITE, 900);
        tag.setLetterSpacing(0.1f);
        tag.setBackground(Ui.round(0x2EFFFFFF, Ui.dp(this, 999)));
        tag.setPadding(Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 4));
        tagRow.addView(tag);
        TextView rank = Ui.text(this, "  " + Game.rank(Game.level(this)), 12, 0xDDFFFFFF, 800);
        tagRow.addView(rank);
        in_.addView(tagRow);

        LinearLayout mid = Ui.hbox(this);
        mid.setGravity(Gravity.BOTTOM);
        LinearLayout bal = Ui.vbox(this);
        bal.setPadding(0, Ui.dp(this, 12), 0, 0);
        bal.addView(Ui.text(this, "Sisa uang " + Finance.fmt("MMMM", m0), 13, 0xE0FFFFFF, 700));
        TextView big = Ui.number(this, Finance.rupiah(in - out), 31, Ui.WHITE);
        bal.addView(big);
        mid.addView(bal, Ui.weight(1));
        ImageView mascot = Ui.icon(this, R.drawable.mascot_happy, 0, 100);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(Ui.dp(this, 100), Ui.dp(this, 100));
        mlp.setMargins(0, -Ui.dp(this, 14), -Ui.dp(this, 8), -Ui.dp(this, 6));
        mid.addView(mascot, mlp);
        in_.addView(mid);

        LinearLayout pills = Ui.hbox(this);
        pills.setPadding(0, Ui.dp(this, 12), 0, 0);
        pills.addView(heroPill("Dapat", "+" + Finance.rupiah(in)), weightM(1, 0, 5));
        pills.addView(heroPill("Terpakai", "-" + Finance.rupiah(out)), weightM(1, 5, 0));
        in_.addView(pills);

        LinearLayout sr = Ui.hbox(this);
        sr.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 6));
        sr.addView(Ui.icon(this, R.drawable.ic_flame, 0xFFFFC79B, 15));
        int st = Game.streak(this);
        TextView stT = Ui.text(this, st > 0 ? " Streak catat " + st + " hari" : " Mulai streak hari ini!", 12, Ui.WHITE, 800);
        sr.addView(stT, Ui.weight(1));
        sr.addView(Ui.text(this, Game.levelXp(this) + " / " + Game.XP_PER_LEVEL + " XP", 12, 0xE0FFFFFF, 800));
        in_.addView(sr);
        in_.addView(progress((float) Game.levelXp(this) / Game.XP_PER_LEVEL, 0x38FFFFFF, 0xFFFFD7A8, 10));
        hero.addView(in_);

        LinearLayout wrap = Ui.vbox(this);
        wrap.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 4));
        wrap.addView(hero);
        LinearLayout mp = Ui.hbox(this);
        mp.setGravity(Gravity.END);
        mp.setPadding(0, Ui.dp(this, 10), 0, 0);
        mp.addView(monthPill());
        wrap.addView(mp);
        return wrap;
    }

    private LinearLayout.LayoutParams weightM(float w, int l, int r) {
        LinearLayout.LayoutParams lp = Ui.weight(w);
        lp.leftMargin = Ui.dp(this, l);
        lp.rightMargin = Ui.dp(this, r);
        return lp;
    }

    private View heroPill(String label, String val) {
        LinearLayout p = Ui.vbox(this);
        p.setBackground(Ui.round(0x29FFFFFF, Ui.dp(this, 20)));
        p.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        p.addView(Ui.text(this, label, 12, 0xE6FFFFFF, 700));
        TextView v = Ui.text(this, val, 15, Ui.WHITE, 900);
        v.setSingleLine(true);
        v.setEllipsize(TextUtils.TruncateAt.END);
        p.addView(v);
        return p;
    }

    private View progress(float f, int track, int fill, int hDp) {
        LinearLayout t = Ui.hbox(this);
        t.setBackground(Ui.round(track, Ui.dp(this, 999)));
        View v = new View(this);
        v.setBackground(Ui.round(fill, Ui.dp(this, 999)));
        f = Math.max(0f, Math.min(1f, f));
        t.addView(v, new LinearLayout.LayoutParams(0, Ui.dp(this, hDp), Math.max(0.0001f, f)));
        t.addView(new View(this), new LinearLayout.LayoutParams(0, Ui.dp(this, hDp), Math.max(0.0001f, 1 - f)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Ui.dp(this, hDp));
        lp.topMargin = Ui.dp(this, 6);
        lp.bottomMargin = Ui.dp(this, 2);
        t.setLayoutParams(lp);
        return t;
    }

    private View alertCard(int icon, int[] colors, String title, String desc, View.OnClickListener l) {
        LinearLayout a = Ui.hbox(this);
        a.setBackground(Ui.round(0xFFFFF4EC, Ui.dp(this, 24)));
        a.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        a.setLayoutParams(Ui.margins(this, -1, -2, 16, 10, 16, 2));
        a.addView(Ui.iconTile(this, icon, colors, 42, 14));
        LinearLayout tx = Ui.vbox(this);
        tx.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 6), 0);
        tx.addView(Ui.text(this, title, 14, Ui.INK, 900));
        tx.addView(Ui.text(this, desc, 12, Ui.MUTED, 700));
        a.addView(tx, Ui.weight(1));
        a.addView(Ui.icon(this, R.drawable.ic_chevron, colors[1], 18));
        a.setOnClickListener(l);
        return a;
    }

    private View missionRow(final Game.Mission m) {
        LinearLayout r = Ui.hbox(this);
        r.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        r.addView(Ui.iconTile(this, m.done ? R.drawable.ic_check : m.icon, m.done ? Ui.MINT : m.colors, 42, 15));
        LinearLayout mid = Ui.vbox(this);
        mid.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 8), 0);
        TextView t = Ui.text(this, m.title, 14, Ui.INK, 800);
        if (m.done) { t.setPaintFlags(t.getPaintFlags() | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG); t.setAlpha(0.55f); }
        mid.addView(t);
        mid.addView(Ui.text(this, m.sub, 12, Ui.MUTED, 600));
        r.addView(mid, Ui.weight(1));
        TextView xp = Ui.text(this, m.xp, 12, m.done ? Ui.IN : m.colors[1], 900);
        xp.setBackground(Ui.round(m.done ? Ui.MINT[0] : m.colors[0], Ui.dp(this, 999)));
        xp.setPadding(Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 4));
        r.addView(xp);
        if (!m.done && m.action != null) {
            r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                if ("CASH".equals(m.action)) openCash();
                else if ("SETTINGS".equals(m.action)) { tab = T_SET; render(); }
                else {
                    List<Db.Tx> p = Db.get(MainActivity.this).query("status=0", null, "1");
                    if (!p.isEmpty()) startActivity(new Intent(MainActivity.this, PopupActivity.class).putExtra("id", p.get(0).id));
                }
            }});
        }
        return r;
    }

    private View txRow(final Db.Tx t, boolean compact) {
        LinearLayout r = Ui.hbox(this);
        r.setPadding(0, Ui.dp(this, 11), 0, Ui.dp(this, 11));
        boolean out = "OUT".equals(t.type);
        boolean move = Finance.CAT_MOVE.equals(t.category);
        r.addView(Ui.iconTile(this, Ui.catIcon(t.category), Ui.catColors(t.category), 46, 18));
        LinearLayout mid = Ui.vbox(this);
        mid.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 8), 0);
        String title = t.note != null && !t.note.isEmpty() ? t.note : t.category;
        TextView tt = Ui.text(this, title, 14, Ui.INK, 800);
        tt.setSingleLine(true);
        tt.setEllipsize(TextUtils.TruncateAt.END);
        mid.addView(tt);
        LinearLayout sub = Ui.hbox(this);
        boolean cash = Finance.CASH.equals(t.source);
        TextView src = Ui.text(this, cash ? "Cash" : t.source, 11, cash ? Ui.BUTTER_INK : 0xFF5C434A, 800);
        src.setBackground(Ui.round(cash ? Ui.BUTTER : Ui.MIST, Ui.dp(this, 6)));
        src.setPadding(Ui.dp(this, 6), Ui.dp(this, 1), Ui.dp(this, 6), Ui.dp(this, 1));
        src.setSingleLine(true);
        sub.addView(src);
        TextView st = Ui.text(this, "  " + Ui.shortCat(t.category) + " · " + Finance.fmt("HH.mm", t.ts), 12, Ui.MUTED, 600);
        st.setSingleLine(true);
        st.setEllipsize(TextUtils.TruncateAt.END);
        sub.addView(st, Ui.weight(1));
        mid.addView(sub);
        if (t.status == 0) mid.addView(Ui.text(this, "● Perlu dicek", 11, Ui.MAROON, 900));
        r.addView(mid, Ui.weight(1));
        r.addView(Ui.text(this, (move ? "" : out ? "-" : "+") + Finance.rupiah(t.amount), 14,
                move ? Ui.SOFT : out ? Ui.OUT : Ui.IN, 900));
        r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            startActivity(new Intent(MainActivity.this, PopupActivity.class).putExtra("id", t.id));
        }});
        return r;
    }

    // ============================ JURNAL ============================

    private void renderList() {
        long m0 = Finance.startOfMonth(year, month), m1 = monthEnd();
        Db db = Db.get(this);
        LinearLayout top = Ui.vbox(this);
        top.addView(pageHeader("Semua transaksi", "Jurnal Buruan", monthPill()));
        LinearLayout sum = Ui.hbox(this);
        sum.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), 0);
        sum.addView(miniStat("Masuk", shortRp(db.sum("IN", m0, m1, null)), Ui.IN), weightM(1, 0, 4));
        sum.addView(miniStat("Keluar", shortRp(db.sum("OUT", m0, m1, null)), Ui.OUT), weightM(1, 4, 4));
        sum.addView(miniStat("Cash", shortRp(db.sum("OUT", m0, m1, Finance.CASH)), Ui.BUTTER_INK), weightM(1, 4, 0));
        top.addView(sum);
        content.addView(topArea(top));

        Ui.Flow chips = new Ui.Flow(this);
        chips.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 4));
        String[][] fs = {{"ALL", "Semua"}, {"OUT", "Keluar"}, {"IN", "Masuk"}, {"CASH", "Cash"}, {"PENDING", "Perlu dicek"}};
        for (final String[] f : fs) {
            TextView ch = Ui.chip(this, f[1], f[0].equals(filter));
            ch.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { filter = f[0]; render(); } });
            chips.addView(ch);
        }
        content.addView(chips);

        List<Db.Tx> list = "PENDING".equals(filter) ? db.query("status=0", null, null) : db.between(m0, m1, filter);
        if (list.isEmpty()) {
            LinearLayout empty = Ui.vbox(this);
            empty.setGravity(Gravity.CENTER_HORIZONTAL);
            empty.setPadding(Ui.dp(this, 30), Ui.dp(this, 30), Ui.dp(this, 30), 0);
            empty.addView(Ui.icon(this, R.drawable.mascot_peek, 0, 110));
            TextView e = Ui.text(this, "PENDING".equals(filter) ? "Semua sudah dicek. Mantap!" : "Jurnal masih kosong.\nYuk mulai berburu!", 15, Ui.MUTED, 800);
            e.setGravity(Gravity.CENTER);
            empty.addView(e);
            content.addView(empty);
            return;
        }
        long curDay = -1;
        LinearLayout card = null;
        for (Db.Tx t : list) {
            long day = Finance.startOfDay(t.ts);
            if (day != curDay) {
                curDay = day;
                long dayOut = 0;
                for (Db.Tx x : list) if (Finance.startOfDay(x.ts) == day && "OUT".equals(x.type) && !Finance.CAT_MOVE.equals(x.category)) dayOut += x.amount;
                LinearLayout dh = Ui.hbox(this);
                dh.setPadding(Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 20), Ui.dp(this, 6));
                long today = Finance.startOfDay(System.currentTimeMillis());
                String lbl = day == today ? "Hari ini · " : day == today - 86_400_000L ? "Kemarin · " : "";
                dh.addView(Ui.text(this, lbl + Finance.fmt("EEEE, d MMM", t.ts), 13, 0xFF5C434A, 900), Ui.weight(1));
                if (dayOut > 0) dh.addView(Ui.text(this, "-" + Finance.rupiah(dayOut), 12, Ui.MUTED, 700));
                content.addView(dh);
                card = Ui.card(this);
                card.setPadding(Ui.dp(this, 14), Ui.dp(this, 2), Ui.dp(this, 14), Ui.dp(this, 2));
                card.setLayoutParams(Ui.margins(this, -1, -2, 16, 0, 16, 0));
                content.addView(card);
            }
            card.addView(txRow(t, false));
        }
    }

    private View miniStat(String label, String val, int color) {
        LinearLayout l = Ui.vbox(this);
        l.setBackground(Ui.round(Ui.WHITE, Ui.dp(this, 22)));
        l.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        l.addView(Ui.text(this, label, 11, Ui.MUTED, 700));
        l.addView(Ui.number(this, val, 15, color));
        return l;
    }

    // ============================ LENCANA ============================

    private void renderBadges() {
        LinearLayout top = Ui.vbox(this);
        top.addView(pageHeader("Perjalananmu", "Lencana Pemburu", null));
        LinearLayout hero = Ui.hbox(this);
        hero.setBackground(Ui.round(Ui.MAROON, Ui.dp(this, 32)));
        if (Build.VERSION.SDK_INT >= 21) hero.setElevation(Ui.dp(this, 8));
        hero.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 20), Ui.dp(this, 16));
        hero.addView(Ui.icon(this, R.drawable.mascot_happy, 0, 92));
        LinearLayout col = Ui.vbox(this);
        col.setPadding(Ui.dp(this, 12), 0, 0, 0);
        int lv = Game.level(this);
        col.addView(Ui.text(this, Game.rank(lv), 13, 0xE6FFFFFF, 800));
        col.addView(Ui.number(this, "Level " + lv, 28, Ui.WHITE));
        col.addView(progress((float) Game.levelXp(this) / Game.XP_PER_LEVEL, 0x38FFFFFF, 0xFFFFD7A8, 10));
        col.addView(Ui.text(this, (Game.XP_PER_LEVEL - Game.levelXp(this)) + " XP lagi ke level " + (lv + 1), 12, 0xE6FFFFFF, 700));
        hero.addView(col, Ui.weight(1));
        LinearLayout wrap = Ui.vbox(this);
        wrap.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), 0);
        wrap.addView(hero);
        top.addView(wrap);
        content.addView(topArea(top));

        LinearLayout stats = Ui.hbox(this);
        stats.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), 0);
        stats.addView(miniStat("Streak", Game.streak(this) + " hari", Ui.OUT), weightM(1, 0, 4));
        stats.addView(miniStat("Terbaik", Math.max(Game.streak(this), Finance.prefs(this).getInt("best_streak", 0)) + " hari", Ui.MAROON_DARK), weightM(1, 4, 4));
        stats.addView(miniStat("Total XP", String.valueOf(Game.xp(this)), Ui.BUTTER_INK), weightM(1, 4, 0));
        content.addView(stats);

        sectionTitle("Koleksi lencana", null, null);
        Ui.Grid g = new Ui.Grid(this, 2, 10);
        g.setPadding(0, 0, 0, 0);
        for (Game.Badge b : Game.badges(this)) {
            LinearLayout c = Ui.vbox(this);
            c.setGravity(Gravity.CENTER_HORIZONTAL);
            c.setBackground(Ui.round(b.unlocked ? Ui.WHITE : 0xFFF9EEEF, Ui.dp(this, 26)));
            c.setPadding(Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 14));
            FrameLayout tile = Ui.iconTile(this, b.icon, b.unlocked ? b.colors : new int[]{0xFFEFE3E5, 0xFFC4AFB3}, 56, 28);
            c.addView(tile);
            TextView n = Ui.text(this, b.name, 14, b.unlocked ? Ui.INK : Ui.SOFT, 900);
            n.setGravity(Gravity.CENTER);
            n.setPadding(0, Ui.dp(this, 8), 0, 0);
            c.addView(n);
            TextView d = Ui.text(this, b.unlocked ? b.desc : "Terkunci · " + b.desc, 12, Ui.MUTED, 600);
            d.setGravity(Gravity.CENTER);
            c.addView(d);
            g.addView(c);
        }
        LinearLayout gw = Ui.vbox(this);
        gw.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), 0);
        gw.addView(g, new LinearLayout.LayoutParams(-1, -2));
        content.addView(gw);

        LinearLayout how = Ui.card(this);
        how.setLayoutParams(Ui.margins(this, -1, -2, 16, 14, 16, 7));
        how.addView(Ui.title(this, "Cara dapat XP", 17, Ui.MAROON_DARK));
        String[] ways = {"Cek transaksi dari notifikasi  +10 XP", "Catat uang cash  +20 XP", "Tekan \"Tidak ada\" di pengingat cash  +5 XP", "Catat transaksi manual  +10 XP"};
        for (String w : ways) {
            TextView t = Ui.text(this, "•  " + w, 13, Ui.INK, 700);
            t.setPadding(0, Ui.dp(this, 6), 0, 0);
            how.addView(t);
        }
        content.addView(how);
    }

    // ============================ ATUR ============================

    private boolean listenerEnabled() {
        String s = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        return s != null && s.contains(new ComponentName(this, NotifListener.class).flattenToString());
    }

    private LinearLayout section(int icon, int[] colors, String title, String desc) {
        LinearLayout card = Ui.card(this);
        LinearLayout h = Ui.hbox(this);
        h.addView(Ui.iconTile(this, icon, colors, 40, 14));
        TextView tt = Ui.title(this, title, 17, Ui.MAROON_DARK);
        tt.setPadding(Ui.dp(this, 12), 0, 0, 0);
        h.addView(tt, Ui.weight(1));
        card.addView(h);
        if (desc != null) {
            TextView d = Ui.text(this, desc, 13, Ui.MUTED, 600);
            d.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 4));
            d.setLineSpacing(0, 1.15f);
            card.addView(d);
        }
        content.addView(card);
        return card;
    }

    private Switch toggle(LinearLayout parent, String label, final String key, boolean def, final Runnable after) {
        final Switch s = new Switch(this);
        s.setText(label);
        s.setTextSize(14);
        s.setTextColor(Ui.INK);
        s.setTypeface(Ui.font(this, false, 700));
        s.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        if (Build.VERSION.SDK_INT >= 23) {
            int[][] st = {{android.R.attr.state_checked}, {}};
            s.setThumbTintList(new android.content.res.ColorStateList(st, new int[]{Ui.MAROON, 0xFFFFFFFF}));
            s.setTrackTintList(new android.content.res.ColorStateList(st, new int[]{0xFFF3A9B9, 0xFFE3D2D5}));
        }
        s.setChecked(Finance.prefs(this).getBoolean(key, def));
        s.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton b, boolean on) {
                Finance.prefs(MainActivity.this).edit().putBoolean(key, on).apply();
                if (after != null) after.run();
            }
        });
        parent.addView(s, new LinearLayout.LayoutParams(-1, -2));
        return s;
    }

    private TextView action(LinearLayout parent, String label, boolean primary, View.OnClickListener l) {
        TextView b = Ui.button(this, label, primary ? Ui.MAROON : Ui.ROSE, primary ? Ui.WHITE : Ui.MAROON_DARK);
        b.setTextSize(14);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, 8);
        parent.addView(b, lp);
        return b;
    }

    private void renderSettings() {
        LinearLayout top = Ui.vbox(this);
        top.addView(pageHeader("Pengaturan", "Atur Petualangan", null));
        top.addView(Ui.space(this, 8));
        content.addView(topArea(top));
        final Context ctx = this;

        // 1. Akses notifikasi
        boolean on = listenerEnabled();
        LinearLayout s1 = section(R.drawable.ic_bell, on ? Ui.MINT : Ui.PEACH, on ? "Baca notifikasi: aktif" : "Baca notifikasi: belum aktif",
                on ? "Transaksi dari aplikasi bank & e-wallet akan tercatat otomatis."
                   : "1. Ketuk tombol di bawah, cari \"CatatUang\", lalu aktifkan.\n" +
                     "2. Kalau tombolnya abu-abu atau muncul \"Setelan terbatas\": ketuk \"Buka info aplikasi\" → menu ⋮ di pojok kanan atas → " +
                     "\"Izinkan setelan terbatas\", lalu ulangi langkah 1.");
        action(s1, on ? "Buka pengaturan akses notifikasi" : "Aktifkan akses notifikasi", !on, new View.OnClickListener() { @Override public void onClick(View v) {
            startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
        }});
        if (!on) action(s1, "Buka info aplikasi", false, new View.OnClickListener() { @Override public void onClick(View v) {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
        }});
        toggle(s1, "Catat otomatis dari notifikasi", "tracking", true, null);
        toggle(s1, "Baca juga aplikasi lain di luar daftar (eksperimen)", "all_apps", false, null);

        // 2. Pop-up
        LinearLayout s2 = section(R.drawable.ic_popup, Ui.PINK, "Pop-up transaksi",
                "Setiap ada transaksi muncul notifikasi pop-up dengan tombol Oke / Ubah / Bukan. Nyalakan opsi di bawah supaya si kucing langsung muncul di atas aplikasi lain.");
        toggle(s2, "Pop-up layar di atas aplikasi lain", "overlay_popup", false, new Runnable() { @Override public void run() {
            if (Finance.prefs(ctx).getBoolean("overlay_popup", false) && Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(ctx)) {
                Toast.makeText(ctx, "Izinkan \"Tampilkan di atas aplikasi lain\" untuk CatatUang", Toast.LENGTH_LONG).show();
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
            }
        }});
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0) {
            action(s2, "Izinkan CatatUang menampilkan notifikasi", true, new View.OnClickListener() { @Override public void onClick(View v) {
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
            }});
        }
        action(s2, "Coba pop-up contoh", false, new View.OnClickListener() { @Override public void onClick(View v) {
            String raw = "Pembayaran QRIS berhasil Rp 25.000 di Warung Contoh";
            long id = Db.get(ctx).insertCaptured("test." + System.currentTimeMillis(), "Contoh", 25000 + (System.currentTimeMillis() % 7) * 500,
                    "OUT", "Makan & Minum", "Warung Contoh", raw);
            if (id > 0) Notifier.onCaptured(ctx, id);
            Toast.makeText(ctx, "Pop-up contoh dikirim. Pilih \"Bukan transaksi\" untuk menghapusnya.", Toast.LENGTH_LONG).show();
        }});

        // 3. Pengingat cash
        LinearLayout s3 = section(R.drawable.ic_clock, Ui.YELLOW, "Pengingat uang cash",
                "Si kucing akan menanyakan pengeluaran cash di jam yang kamu pilih. Ketuk jam untuk menghapusnya.");
        toggle(s3, "Pengingat aktif", "remind_on", true, new Runnable() { @Override public void run() { Notifier.scheduleAll(ctx); } });
        Ui.Flow times = new Ui.Flow(this);
        times.setPadding(0, Ui.dp(this, 6), 0, 0);
        final List<Integer> ts = Notifier.reminderTimes(this);
        for (final Integer m : ts) {
            TextView ch = Ui.chip(this, Notifier.hhmm(m).replace(':', '.') + "   ✕", true);
            ch.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                ts.remove(m); Notifier.setReminderTimes(ctx, ts); render();
            }});
            times.addView(ch);
        }
        TextView add = Ui.chip(this, "+ Tambah jam", false);
        add.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            new TimePickerDialog(ctx, new TimePickerDialog.OnTimeSetListener() {
                @Override public void onTimeSet(TimePicker tp, int h, int mi) {
                    int val = h * 60 + mi;
                    if (!ts.contains(val) && ts.size() < 6) ts.add(val);
                    Notifier.setReminderTimes(ctx, ts);
                    render();
                }
            }, 21, 0, true).show();
        }});
        times.addView(add);
        s3.addView(times);
        action(s3, "Coba pengingat sekarang", false, new View.OnClickListener() { @Override public void onClick(View v) { Notifier.showReminder(ctx); } });

        // 4. Batas
        LinearLayout s4 = section(R.drawable.ic_shield, Ui.MINT, "Batas jajan harian",
                "Isi 0 untuk mematikan. Kamu akan diingatkan kalau batasnya terlewati.");
        final EditText cashLim = moneyField(s4, "Batas uang cash per hari", "cash_limit");
        final EditText allLim = moneyField(s4, "Batas total pengeluaran per hari", "daily_limit");
        action(s4, "Simpan batas", true, new View.OnClickListener() { @Override public void onClick(View v) {
            SharedPreferences p = Finance.prefs(ctx);
            boolean first = p.getLong("cash_limit", 0) == 0 && Ui.moneyValue(cashLim) > 0 && !p.getBoolean("limit_xp", false);
            p.edit().putLong("cash_limit", Ui.moneyValue(cashLim)).putLong("daily_limit", Ui.moneyValue(allLim)).apply();
            if (first) { p.edit().putBoolean("limit_xp", true).apply(); Game.addXp(ctx, 15); }
            Toast.makeText(ctx, first ? "Batas disimpan  +15 XP" : "Batas disimpan", Toast.LENGTH_SHORT).show();
            render();
        }});

        // 5. Baterai
        LinearLayout s5 = section(R.drawable.ic_battery, Ui.LILAC, "Supaya tidak dimatikan sistem",
                "HP Xiaomi, Oppo, Vivo, Realme, Samsung dan lainnya kadang mematikan aplikasi demi hemat baterai, sehingga notifikasi tidak terbaca dan pengingat tidak muncul. " +
                "Matikan optimasi baterai untuk CatatUang, lalu aktifkan \"Mulai otomatis\" atau \"Autostart\" kalau ada.");
        if (Build.VERSION.SDK_INT >= 23) {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            boolean ignoring = pm.isIgnoringBatteryOptimizations(getPackageName());
            action(s5, ignoring ? "Optimasi baterai sudah dimatikan" : "Matikan optimasi baterai", !ignoring, new View.OnClickListener() { @Override public void onClick(View v) {
                try {
                    startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName())));
                } catch (Exception e) {
                    startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
                }
            }});
        }
        if (Build.VERSION.SDK_INT >= 31) {
            android.app.AlarmManager am = (android.app.AlarmManager) getSystemService(ALARM_SERVICE);
            if (!am.canScheduleExactAlarms()) {
                action(s5, "Izinkan alarm tepat waktu (untuk pengingat)", true, new View.OnClickListener() { @Override public void onClick(View v) {
                    startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + getPackageName())));
                }});
            }
        }

        // 6. Notif gagal dibaca
        List<String[]> missed = Db.get(this).missed();
        if (!missed.isEmpty()) {
            LinearLayout s6 = section(R.drawable.ic_search, Ui.SKY, "Notifikasi belum terbaca (" + missed.size() + ")",
                    "Notifikasi dari aplikasi keuangan yang ada nominalnya tapi tidak dikenali. Ketuk untuk mencatat manual, tahan lama untuk menghapus.");
            for (final String[] m : missed) {
                TextView t = Ui.text(this, m[2] + " · " + Finance.fmt("d MMM HH.mm", Long.parseLong(m[1])) + "\n" + m[3], 13, Ui.INK, 600);
                t.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
                t.setBackground(Ui.round(Ui.BLUSH, Ui.dp(this, 18)));
                t.setMaxLines(4);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.topMargin = Ui.dp(this, 8);
                t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                    Db.get(ctx).deleteMissed(m[0]);
                    startActivity(new Intent(ctx, PopupActivity.class).putExtra("src", m[2]).putExtra("raw", m[3]));
                }});
                t.setOnLongClickListener(new View.OnLongClickListener() { @Override public boolean onLongClick(View v) {
                    Db.get(ctx).deleteMissed(m[0]); render(); return true;
                }});
                s6.addView(t, lp);
            }
        }

        // 7. Uji pembaca
        LinearLayout s7 = section(R.drawable.ic_flask, Ui.PEACH, "Uji pembaca notifikasi", "Tempel teks notifikasi bank atau e-wallet untuk melihat hasil bacaannya.");
        final EditText test = Ui.input(this, "Contoh: Pembayaran berhasil Rp25.000 di Indomaret");
        test.setSingleLine(false);
        test.setMinLines(2);
        test.setBackground(Ui.round(Ui.BLUSH, Ui.dp(this, 20)));
        s7.addView(test, Ui.margins(this, -1, -2, 0, 6, 0, 0));
        final TextView res = Ui.text(this, "", 14, Ui.INK, 700);
        res.setPadding(0, Ui.dp(this, 8), 0, 0);
        action(s7, "Baca", false, new View.OnClickListener() { @Override public void onClick(View v) {
            String raw = test.getText().toString();
            Parser.Result r = Parser.parse(raw, false);
            if (r == null) res.setText("Tidak dikenali sebagai transaksi.");
            else res.setText(("OUT".equals(r.type) ? "Keluar " : "Masuk ") + Finance.rupiah(r.amount) +
                    (r.merchant != null ? "\nKe/dari: " + r.merchant : "") + "\nKategori: " + Finance.guessCategory(r.type, raw));
        }});
        s7.addView(res);

        // 8. Data
        LinearLayout s8 = section(R.drawable.ic_export, Ui.GREY, "Data", "Semua data hanya tersimpan di HP ini.");
        action(s8, "Ekspor bulan ini (CSV)", false, new View.OnClickListener() { @Override public void onClick(View v) { exportCsv(); } });
        action(s8, "Daftar aplikasi yang didukung", false, new View.OnClickListener() { @Override public void onClick(View v) {
            java.util.TreeSet<String> names = new java.util.TreeSet<>();
            for (Object[] o : Finance.KNOWN.values()) names.add((String) o[0]);
            new AlertDialog.Builder(ctx).setTitle("Aplikasi yang dibaca")
                    .setMessage(TextUtils.join(", ", names) + "\n\nAplikasi lain bisa ikut dibaca dengan mengaktifkan opsi \"Baca juga aplikasi lain\".")
                    .setPositiveButton("OK", null).show();
        }});
        TextView ver = Ui.text(this, "CatatUang 1.1 · Pemburu Hemat", 12, Ui.SOFT, 700);
        ver.setGravity(Gravity.CENTER);
        ver.setPadding(0, Ui.dp(this, 14), 0, 0);
        content.addView(ver);
    }

    private EditText moneyField(LinearLayout parent, String label, String key) {
        TextView l = Ui.text(this, label, 13, Ui.MUTED, 800);
        l.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 4));
        parent.addView(l);
        EditText e = Ui.money(this);
        e.setTextSize(18);
        e.setTextColor(Ui.MAROON_DARK);
        e.setBackground(Ui.round(Ui.BLUSH, Ui.dp(this, 999)));
        long v = Finance.prefs(this).getLong(key, 0);
        if (v > 0) e.setText(String.valueOf(v));
        parent.addView(e, new LinearLayout.LayoutParams(-1, -2));
        return e;
    }

    private void exportCsv() {
        long m0 = Finance.startOfMonth(year, month);
        List<Db.Tx> list = Db.get(this).between(m0, monthEnd(), "ALL");
        StringBuilder sb = new StringBuilder("Tanggal,Jam,Jenis,Nominal,Kategori,Sumber,Catatan\n");
        for (int i = list.size() - 1; i >= 0; i--) {
            Db.Tx t = list.get(i);
            sb.append(Finance.fmt("yyyy-MM-dd", t.ts)).append(',').append(Finance.fmt("HH:mm", t.ts)).append(',')
                    .append("OUT".equals(t.type) ? "Keluar" : "Masuk").append(',').append(t.amount).append(',')
                    .append(csv(t.category)).append(',').append(csv(t.source)).append(',').append(csv(t.note)).append('\n');
        }
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_SUBJECT, "CatatUang " + Finance.fmt("MMMM yyyy", m0));
        i.putExtra(Intent.EXTRA_TEXT, sb.toString());
        startActivity(Intent.createChooser(i, "Kirim CSV"));
    }

    private static String csv(String s) {
        if (s == null) return "";
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

}
