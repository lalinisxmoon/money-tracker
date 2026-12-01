package com.catatuang.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/** XP, level, streak, misi harian dan lencana. Semua disimpan lokal. */
final class Game {
    private Game() {}

    static final int XP_PER_LEVEL = 500;

    static int xp(Context c) { return Finance.prefs(c).getInt("xp", 0); }
    static int level(Context c) { return 1 + xp(c) / XP_PER_LEVEL; }
    static int levelXp(Context c) { return xp(c) % XP_PER_LEVEL; }

    static void addXp(Context c, int n) {
        SharedPreferences p = Finance.prefs(c);
        p.edit().putInt("xp", p.getInt("xp", 0) + n).apply();
    }

    /** Dipanggil saat mencatat cash atau menekan "Tidak ada" → menjaga streak. */
    static void markCashChecked(Context c) {
        SharedPreferences p = Finance.prefs(c);
        long today = Finance.startOfDay(System.currentTimeMillis());
        long last = p.getLong("streak_day", 0);
        int streak = p.getInt("streak", 0);
        if (last == today) return;
        streak = (last == today - 86_400_000L || (last > 0 && Math.abs(last - (today - 86_400_000L)) < 3_600_000L)) ? streak + 1 : 1;
        p.edit().putLong("streak_day", today).putInt("streak", streak)
                .putInt("best_streak", Math.max(streak, p.getInt("best_streak", 0))).apply();
    }

    static boolean cashCheckedToday(Context c) {
        return Finance.prefs(c).getLong("streak_day", 0) == Finance.startOfDay(System.currentTimeMillis());
    }

    static int streak(Context c) {
        SharedPreferences p = Finance.prefs(c);
        long today = Finance.startOfDay(System.currentTimeMillis());
        long last = p.getLong("streak_day", 0);
        if (last == today || Math.abs(last - (today - 86_400_000L)) < 3_600_000L) return p.getInt("streak", 0);
        return 0;
    }

    static String rank(int level) {
        if (level >= 20) return "Pemburu Legenda";
        if (level >= 10) return "Pemburu Ahli";
        if (level >= 5) return "Pemburu Andal";
        if (level >= 2) return "Pemburu Muda";
        return "Pemburu Pemula";
    }

    // ---------------- Misi ----------------
    static final class Mission {
        String title, sub, xp;
        boolean done;
        int icon;
        int[] colors;
        String action; // "PENDING", "CASH", null
    }

    static List<Mission> missions(Context c) {
        List<Mission> l = new ArrayList<>();
        Db db = Db.get(c);
        int pending = db.pendingCount();

        Mission m1 = new Mission();
        m1.done = pending == 0;
        m1.title = m1.done ? "Semua transaksi sudah dicek" : "Cek " + pending + " transaksi baru";
        m1.sub = m1.done ? "Mantap, tidak ada yang tertinggal" : "Dari notifikasi bank / e-wallet";
        m1.xp = m1.done ? "Beres" : "+10 XP/item";
        m1.icon = R.drawable.ic_bell;
        m1.colors = Ui.PINK;
        m1.action = "PENDING";
        l.add(m1);

        Mission m2 = new Mission();
        m2.done = cashCheckedToday(c);
        m2.title = "Catat uang cash hari ini";
        java.util.List<Integer> times = Notifier.reminderTimes(c);
        m2.sub = m2.done ? "Sudah dicatat" : (times.isEmpty() ? "Biar streak tetap nyala" : "Sebelum jam " + Notifier.hhmm(times.get(times.size() - 1)).replace(':', '.'));
        m2.xp = m2.done ? "Beres" : "+20 XP";
        m2.icon = R.drawable.ic_cash;
        m2.colors = Ui.YELLOW;
        m2.action = "CASH";
        l.add(m2);

        long limit = Finance.prefs(c).getLong("cash_limit", 0);
        long d0 = Finance.startOfDay(System.currentTimeMillis());
        Mission m3 = new Mission();
        m3.icon = R.drawable.ic_target;
        m3.colors = Ui.MINT;
        if (limit > 0) {
            long spent = db.sum("OUT", d0, d0 + 86_400_000L, Finance.CASH);
            m3.title = "Jajan cash di bawah " + Finance.rupiah(limit);
            m3.done = false;
            m3.sub = spent <= limit ? "Masih aman, sisa " + Finance.rupiah(limit - spent) : "Kelewatan " + Finance.rupiah(spent - limit) + " — besok lagi ya";
            m3.xp = spent <= limit ? "Jaga!" : "Gagal";
        } else {
            m3.title = "Pasang batas jajan cash";
            m3.sub = "Atur di menu Atur";
            m3.done = false;
            m3.xp = "+15 XP";
            m3.action = "SETTINGS";
        }
        l.add(m3);
        return l;
    }

    // ---------------- Lencana ----------------
    static final class Badge {
        String name, desc;
        boolean unlocked;
        int icon;
        int[] colors;
        Badge(String n, String d, boolean u, int i, int[] c) { name = n; desc = d; unlocked = u; icon = i; colors = c; }
    }

    static List<Badge> badges(Context c) {
        SharedPreferences p = Finance.prefs(c);
        int best = Math.max(p.getInt("best_streak", 0), streak(c));
        int lv = level(c);
        int total = Db.get(c).query(null, null, null).size();
        boolean limitSet = p.getLong("cash_limit", 0) > 0;
        List<Badge> l = new ArrayList<>();
        l.add(new Badge("Langkah Pertama", "Catat transaksi pertama", total >= 1, R.drawable.cat_bag, Ui.PINK));
        l.add(new Badge("Rajin Mencatat", "50 transaksi tercatat", total >= 50, R.drawable.ic_list, Ui.LILAC));
        l.add(new Badge("Api Kecil", "Streak 3 hari", best >= 3, R.drawable.ic_flame, Ui.PEACH));
        l.add(new Badge("Api Membara", "Streak 7 hari", best >= 7, R.drawable.ic_flame, Ui.PEACH));
        l.add(new Badge("Api Abadi", "Streak 30 hari", best >= 30, R.drawable.ic_flame, Ui.PEACH));
        l.add(new Badge("Penjaga Dompet", "Pasang batas jajan cash", limitSet, R.drawable.ic_shield, Ui.MINT));
        l.add(new Badge("Pemburu Andal", "Capai level 5", lv >= 5, R.drawable.ic_star, Ui.YELLOW));
        l.add(new Badge("Pemburu Ahli", "Capai level 10", lv >= 10, R.drawable.ic_badge, Ui.SKY));
        return l;
    }
}
