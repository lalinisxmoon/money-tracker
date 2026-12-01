package com.catatuang.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.provider.Settings;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public final class Notifier {
    private Notifier() {}

    static final String CH_TX = "tx_popup";
    static final String CH_REMIND = "cash_reminder";

    static void channels(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        NotificationChannel a = new NotificationChannel(CH_TX, "Transaksi terdeteksi", NotificationManager.IMPORTANCE_HIGH);
        a.setDescription("Pop-up saat ada transaksi dari bank / e-wallet");
        nm.createNotificationChannel(a);
        NotificationChannel b = new NotificationChannel(CH_REMIND, "Pengingat uang cash", NotificationManager.IMPORTANCE_HIGH);
        b.setDescription("Pengingat harian untuk mencatat pengeluaran cash");
        nm.createNotificationChannel(b);
    }

    private static int flags() {
        return PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
    }

    private static Notification.Builder builder(Context c, String ch) {
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, ch) : new Notification.Builder(c);
        b.setSmallIcon(R.drawable.ic_stat).setColor(0xFFA14D62).setAutoCancel(true);
        if (Build.VERSION.SDK_INT < 26) b.setPriority(Notification.PRIORITY_HIGH).setDefaults(Notification.DEFAULT_ALL);
        return b;
    }

    /** Dipanggil saat transaksi baru tertangkap dari notifikasi. */
    static void onCaptured(Context c, long id) {
        Db.Tx t = Db.get(c).find(id);
        if (t == null) return;
        SharedPreferences p = Finance.prefs(c);

        // Pop-up layar penuh (di atas aplikasi lain) jika diizinkan
        if (p.getBoolean("overlay_popup", false) && Build.VERSION.SDK_INT >= 23 && Settings.canDrawOverlays(c)) {
            try {
                Intent i = new Intent(c, PopupActivity.class).putExtra("id", id)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
                c.startActivity(i);
            } catch (Exception ignored) {}
        }

        // Notifikasi heads-up (selalu muncul) dengan tombol cepat
        channels(c);
        boolean out = "OUT".equals(t.type);
        String title = "Buruan baru! " + (out ? "-" : "+") + Finance.rupiah(t.amount) + " · " + t.source;
        String text = (t.note != null && !t.note.isEmpty() ? t.note + " — " : "") + "Kategori: " + t.category;

        Intent open = new Intent(c, PopupActivity.class).putExtra("id", id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent pOpen = PendingIntent.getActivity(c, (int) id, open, flags());
        PendingIntent pOk = PendingIntent.getBroadcast(c, (int) id * 10 + 1,
                new Intent(c, ActionReceiver.class).setAction(ActionReceiver.ACT_CONFIRM).putExtra("id", id), flags());
        PendingIntent pDel = PendingIntent.getBroadcast(c, (int) id * 10 + 2,
                new Intent(c, ActionReceiver.class).setAction(ActionReceiver.ACT_DELETE).putExtra("id", id), flags());

        Notification.Builder b = builder(c, CH_TX)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text + "\n\n" + t.raw))
                .setContentIntent(pOpen)
                .addAction(0, "Oke +10 XP", pOk)
                .addAction(0, "Ubah", pOpen)
                .addAction(0, "Bukan", pDel);
        if (Build.VERSION.SDK_INT >= 21) b.setCategory(Notification.CATEGORY_MESSAGE);
        notify(c, (int) (1000 + id), b.build());

        if (out) checkLimit(c, t);
    }

    /** Peringatan jika pengeluaran hari ini melewati batas. */
    static void checkLimit(Context c, Db.Tx t) {
        SharedPreferences p = Finance.prefs(c);
        long day = Finance.startOfDay(System.currentTimeMillis());
        long end = day + 86_400_000L;
        boolean cash = Finance.CASH.equals(t.source);
        long limit = p.getLong(cash ? "cash_limit" : "daily_limit", 0);
        if (limit <= 0) return;
        long spent = Db.get(c).sum("OUT", day, end, cash ? Finance.CASH : null);
        if (spent < limit) return;
        String key = (cash ? "warned_cash_" : "warned_all_") + day;
        if (p.getBoolean(key, false)) return;
        p.edit().putBoolean(key, true).apply();
        channels(c);
        String what = cash ? "uang cash" : "total pengeluaran";
        Notification.Builder b = builder(c, CH_REMIND)
                .setContentTitle("Waduh, batas jajan terlewati")
                .setContentText("Hari ini " + what + " sudah " + Finance.rupiah(spent) + " (batas " + Finance.rupiah(limit) + ")")
                .setContentIntent(PendingIntent.getActivity(c, 7, new Intent(c, MainActivity.class), flags()));
        notify(c, cash ? 901 : 902, b.build());
    }

    /** Pengingat harian untuk mencatat cash. */
    static void showReminder(Context c) {
        channels(c);
        long day = Finance.startOfDay(System.currentTimeMillis());
        long cash = Db.get(c).sum("OUT", day, day + 86_400_000L, Finance.CASH);
        int pending = Db.get(c).pendingCount();
        String text = cash > 0
                ? "Cash hari ini " + Finance.rupiah(cash) + ". Masih ada yang belum dicatat?"
                : "Tadi jajan pakai uang cash? Catat sebentar biar streak tetap nyala.";
        if (pending > 0) text += "\n" + pending + " transaksi dari notifikasi belum dicek.";

        PendingIntent pAdd = PendingIntent.getActivity(c, 21,
                new Intent(c, CashActivity.class).putExtra("reminder", true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), flags());
        PendingIntent pNone = PendingIntent.getBroadcast(c, 22,
                new Intent(c, ActionReceiver.class).setAction(ActionReceiver.ACT_NO_CASH), flags());
        PendingIntent pApp = PendingIntent.getActivity(c, 23, new Intent(c, MainActivity.class), flags());

        Notification.Builder b = builder(c, CH_REMIND)
                .setContentTitle("Psst… tadi jajan pakai cash?")
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(pAdd)
                .addAction(0, "Catat cash", pAdd)
                .addAction(0, "Tidak ada", pNone)
                .addAction(0, "Buka", pApp);
        notify(c, 900, b.build());

        if (Finance.prefs(c).getBoolean("overlay_popup", false) && Build.VERSION.SDK_INT >= 23 && Settings.canDrawOverlays(c)) {
            try {
                c.startActivity(new Intent(c, CashActivity.class).putExtra("reminder", true)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK));
            } catch (Exception ignored) {}
        }
    }

    static void cancel(Context c, int id) {
        ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(id);
    }

    private static void notify(Context c, int id, Notification n) {
        try {
            ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(id, n);
        } catch (SecurityException ignored) {}
    }

    // ------------------- jadwal pengingat -------------------

    /** Jam pengingat dalam menit sejak 00:00, contoh [750, 1260] = 12:30 & 21:00 */
    static List<Integer> reminderTimes(Context c) {
        List<Integer> l = new ArrayList<>();
        String s = Finance.prefs(c).getString("remind_times", "1260");
        for (String p : s.split(",")) {
            try { if (!p.trim().isEmpty()) l.add(Integer.parseInt(p.trim())); } catch (NumberFormatException ignored) {}
        }
        java.util.Collections.sort(l);
        return l;
    }

    static void setReminderTimes(Context c, List<Integer> l) {
        StringBuilder sb = new StringBuilder();
        for (Integer i : l) { if (sb.length() > 0) sb.append(','); sb.append(i); }
        Finance.prefs(c).edit().putString("remind_times", sb.toString()).apply();
        scheduleAll(c);
    }

    static void scheduleAll(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        for (int i = 0; i < 6; i++) am.cancel(alarmIntent(c, i));
        if (!Finance.prefs(c).getBoolean("remind_on", true)) return;
        List<Integer> times = reminderTimes(c);
        for (int i = 0; i < times.size() && i < 6; i++) schedule(c, am, i, times.get(i));
    }

    static void scheduleIndex(Context c, int idx) {
        List<Integer> times = reminderTimes(c);
        if (idx < times.size() && Finance.prefs(c).getBoolean("remind_on", true)) {
            schedule(c, (AlarmManager) c.getSystemService(Context.ALARM_SERVICE), idx, times.get(idx));
        }
    }

    private static PendingIntent alarmIntent(Context c, int idx) {
        Intent i = new Intent(c, ActionReceiver.class).setAction(ActionReceiver.ACT_REMIND).putExtra("idx", idx);
        return PendingIntent.getBroadcast(c, 500 + idx, i, flags());
    }

    private static void schedule(Context c, AlarmManager am, int idx, int minutes) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, minutes / 60);
        cal.set(Calendar.MINUTE, minutes % 60);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis() + 5000) cal.add(Calendar.DAY_OF_YEAR, 1);
        PendingIntent pi = alarmIntent(c, idx);
        long at = cal.getTimeInMillis();
        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } else if (Build.VERSION.SDK_INT >= 23) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, at, pi);
            }
        } catch (SecurityException e) {
            am.set(AlarmManager.RTC_WAKEUP, at, pi);
        }
    }

    static String hhmm(int minutes) {
        return String.format(java.util.Locale.US, "%02d:%02d", minutes / 60, minutes % 60);
    }
}
