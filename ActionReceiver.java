package com.catatuang.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class ActionReceiver extends BroadcastReceiver {
    static final String ACT_CONFIRM = "com.catatuang.app.CONFIRM";
    static final String ACT_DELETE = "com.catatuang.app.DELETE";
    static final String ACT_REMIND = "com.catatuang.app.REMIND";
    static final String ACT_NO_CASH = "com.catatuang.app.NO_CASH";

    @Override
    public void onReceive(Context c, Intent i) {
        String a = i.getAction();
        if (a == null) return;
        long id = i.getLongExtra("id", -1);
        switch (a) {
            case ACT_CONFIRM:
                if (id > 0) {
                    Db.Tx t = Db.get(c).find(id);
                    if (t != null && t.status == 0) Game.addXp(c, 10);
                    Db.get(c).confirm(id);
                    Notifier.cancel(c, (int) (1000 + id));
                }
                break;
            case ACT_DELETE:
                if (id > 0) { Db.get(c).delete(id); Notifier.cancel(c, (int) (1000 + id)); }
                break;
            case ACT_REMIND:
                Notifier.showReminder(c);
                Notifier.scheduleIndex(c, i.getIntExtra("idx", 0));
                break;
            case ACT_NO_CASH:
                if (!Game.cashCheckedToday(c)) Game.addXp(c, 5);
                Game.markCashChecked(c);
                Notifier.cancel(c, 900);
                break;
            default: // BOOT_COMPLETED, MY_PACKAGE_REPLACED, TIME_SET, TIMEZONE_CHANGED, exact alarm permission
                Notifier.scheduleAll(c);
        }
    }
}
