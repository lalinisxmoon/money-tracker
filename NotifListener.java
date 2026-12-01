package com.catatuang.app;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Membaca notifikasi dari aplikasi bank & e-wallet. */
public class NotifListener extends NotificationListenerService {

    private static final ExecutorService IO = Executors.newSingleThreadExecutor();

    @Override
    public void onNotificationPosted(final StatusBarNotification sbn) {
        try {
            final String pkg = sbn.getPackageName();
            if (pkg == null || pkg.equals(getPackageName())) return;
            if (!Finance.prefs(this).getBoolean("tracking", true)) return;

            boolean known = Finance.isKnown(pkg);
            boolean allApps = Finance.prefs(this).getBoolean("all_apps", false);
            if (!known && !(allApps && !Finance.IGNORED.contains(pkg))) return;

            Notification n = sbn.getNotification();
            if (n == null) return;
            if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
            if ((n.flags & Notification.FLAG_ONGOING_EVENT) != 0) return;

            Bundle e = n.extras;
            if (e == null) return;
            CharSequence title = e.getCharSequence(Notification.EXTRA_TITLE);
            CharSequence big = e.getCharSequence(Notification.EXTRA_BIG_TEXT);
            CharSequence text = e.getCharSequence(Notification.EXTRA_TEXT);
            String body = big != null && big.length() > 0 ? big.toString() : (text == null ? "" : text.toString());
            final String raw = ((title == null ? "" : title + " · ") + body).trim();
            if (raw.length() < 4) return;

            IO.execute(new Runnable() {
                @Override public void run() { handle(pkg, raw); }
            });
        } catch (Throwable ignored) {
        }
    }

    private void handle(String pkg, String raw) {
        String source = Finance.appName(this, pkg);
        Parser.Result r = Parser.parse(raw, Finance.isWallet(pkg));
        if (r == null) {
            // simpan notif yang kelihatannya transaksi tapi gagal dibaca, supaya bisa dicek manual
            String low = raw.toLowerCase(Locale.ROOT);
            if (Finance.isKnown(pkg) && (low.contains("rp") || low.contains("idr")) && !low.contains("otp")
                    && !low.contains("promo") && !low.contains("diskon")) {
                Db.get(this).addMissed(pkg, source, raw);
            }
            return;
        }
        String cat = Finance.guessCategory(r.type, raw + " " + (r.merchant == null ? "" : r.merchant));
        long id = Db.get(this).insertCaptured(pkg, source, r.amount, r.type, cat, r.merchant, raw);
        if (id > 0) Notifier.onCaptured(this, id);
    }
}
