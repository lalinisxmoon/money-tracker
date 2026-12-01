package com.catatuang.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Db extends SQLiteOpenHelper {

    public static final class Tx {
        public long id, ts, amount;
        public String type, category, source, note, raw, pkg;
        public int status; // 0 = perlu dicek, 1 = sudah oke
    }

    private static Db inst;
    public static synchronized Db get(Context c) {
        if (inst == null) inst = new Db(c.getApplicationContext());
        return inst;
    }

    private Db(Context c) { super(c, "catatuang.db", null, 1); }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE tx (id INTEGER PRIMARY KEY AUTOINCREMENT, ts INTEGER, amount INTEGER, type TEXT, " +
                "category TEXT, source TEXT, note TEXT, raw TEXT, pkg TEXT, status INTEGER DEFAULT 1, hash TEXT)");
        db.execSQL("CREATE INDEX tx_ts ON tx(ts)");
        db.execSQL("CREATE TABLE missed (id INTEGER PRIMARY KEY AUTOINCREMENT, ts INTEGER, pkg TEXT, source TEXT, raw TEXT)");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int o, int n) {}

    /** Simpan transaksi dari notifikasi. Return id, atau -1 kalau duplikat. */
    public synchronized long insertCaptured(String pkg, String source, long amount, String type, String category,
                                            String merchant, String raw) {
        SQLiteDatabase db = getWritableDatabase();
        long now = System.currentTimeMillis();
        String hash = Integer.toHexString((pkg + "|" + raw).hashCode());

        // 1. Notifikasi yang sama muncul ulang (update notif) dalam 30 menit
        if (exists(db, "hash=? AND ts>?", hash, String.valueOf(now - 30 * 60_000L))) return -1;
        // 2. Aplikasi berbeda melaporkan transaksi yang sama (mis. Gojek & GoPay) dalam 3 menit
        //    (contoh: Gojek & GoPay, atau notif aplikasi bank & SMS bank)
        if (exists(db, "amount=? AND type=? AND ts>? AND pkg IS NOT NULL AND pkg!=?", String.valueOf(amount), type,
                String.valueOf(now - 3 * 60_000L), pkg)) return -1;

        // 3. Arah berlawanan dengan nominal sama dalam 5 menit = pindah dana antar akun sendiri (top up dll)
        String opp = "IN".equals(type) ? "OUT" : "IN";
        Cursor c = db.query("tx", new String[]{"id"}, "amount=? AND type=? AND ts>? AND pkg IS NOT NULL AND pkg!=?",
                new String[]{String.valueOf(amount), opp, String.valueOf(now - 5 * 60_000L), pkg}, null, null, "ts DESC", "1");
        long oppId = -1;
        if (c.moveToFirst()) oppId = c.getLong(0);
        c.close();
        if (oppId > 0) {
            ContentValues cv = new ContentValues();
            cv.put("category", Finance.CAT_MOVE);
            db.update("tx", cv, "id=?", new String[]{String.valueOf(oppId)});
            category = Finance.CAT_MOVE;
        }

        ContentValues v = new ContentValues();
        v.put("ts", now);
        v.put("amount", amount);
        v.put("type", type);
        v.put("category", category);
        v.put("source", source);
        v.put("note", merchant == null ? "" : merchant);
        v.put("raw", raw);
        v.put("pkg", pkg);
        v.put("status", 0);
        v.put("hash", hash);
        return db.insert("tx", null, v);
    }

    private boolean exists(SQLiteDatabase db, String where, String... args) {
        Cursor c = db.query("tx", new String[]{"id"}, where, args, null, null, null, "1");
        boolean r = c.moveToFirst();
        c.close();
        return r;
    }

    public synchronized long save(Tx t) {
        ContentValues v = new ContentValues();
        v.put("ts", t.ts);
        v.put("amount", t.amount);
        v.put("type", t.type);
        v.put("category", t.category);
        v.put("source", t.source);
        v.put("note", t.note == null ? "" : t.note);
        v.put("status", 1);
        if (t.id > 0) {
            getWritableDatabase().update("tx", v, "id=?", new String[]{String.valueOf(t.id)});
            return t.id;
        }
        v.put("raw", t.raw);
        v.put("pkg", t.pkg);
        return getWritableDatabase().insert("tx", null, v);
    }

    public synchronized void confirm(long id) {
        ContentValues v = new ContentValues();
        v.put("status", 1);
        getWritableDatabase().update("tx", v, "id=?", new String[]{String.valueOf(id)});
    }

    public synchronized void delete(long id) {
        getWritableDatabase().delete("tx", "id=?", new String[]{String.valueOf(id)});
    }

    public Tx find(long id) {
        List<Tx> l = query("id=?", new String[]{String.valueOf(id)}, null);
        return l.isEmpty() ? null : l.get(0);
    }

    public List<Tx> between(long from, long to, String filter) {
        String w = "ts>=? AND ts<?";
        if ("OUT".equals(filter) || "IN".equals(filter)) w += " AND type='" + filter + "'";
        else if ("CASH".equals(filter)) w += " AND source='" + Finance.CASH + "'";
        else if ("PENDING".equals(filter)) w += " AND status=0";
        return query(w, new String[]{String.valueOf(from), String.valueOf(to)}, null);
    }

    public List<Tx> query(String where, String[] args, String limit) {
        List<Tx> out = new ArrayList<>();
        Cursor c = getReadableDatabase().query("tx", null, where, args, null, null, "ts DESC", limit);
        while (c.moveToNext()) {
            Tx t = new Tx();
            t.id = c.getLong(c.getColumnIndexOrThrow("id"));
            t.ts = c.getLong(c.getColumnIndexOrThrow("ts"));
            t.amount = c.getLong(c.getColumnIndexOrThrow("amount"));
            t.type = c.getString(c.getColumnIndexOrThrow("type"));
            t.category = c.getString(c.getColumnIndexOrThrow("category"));
            t.source = c.getString(c.getColumnIndexOrThrow("source"));
            t.note = c.getString(c.getColumnIndexOrThrow("note"));
            t.raw = c.getString(c.getColumnIndexOrThrow("raw"));
            t.pkg = c.getString(c.getColumnIndexOrThrow("pkg"));
            t.status = c.getInt(c.getColumnIndexOrThrow("status"));
            out.add(t);
        }
        c.close();
        return out;
    }

    /** Jumlah nominal (tanpa "Pindah Dana"). source boleh null. */
    public long sum(String type, long from, long to, String source) {
        String w = "type=? AND ts>=? AND ts<? AND category!=?";
        List<String> a = new ArrayList<>();
        a.add(type); a.add(String.valueOf(from)); a.add(String.valueOf(to)); a.add(Finance.CAT_MOVE);
        if (source != null) { w += " AND source=?"; a.add(source); }
        Cursor c = getReadableDatabase().rawQuery("SELECT COALESCE(SUM(amount),0) FROM tx WHERE " + w, a.toArray(new String[0]));
        long r = c.moveToFirst() ? c.getLong(0) : 0;
        c.close();
        return r;
    }

    public Map<String, Long> groupBy(String col, String type, long from, long to) {
        Map<String, Long> m = new LinkedHashMap<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT " + col + ", SUM(amount) s FROM tx WHERE type=? AND ts>=? AND ts<? " +
                        "AND category!=? GROUP BY " + col + " ORDER BY s DESC",
                new String[]{type, String.valueOf(from), String.valueOf(to), Finance.CAT_MOVE});
        while (c.moveToNext()) m.put(c.getString(0), c.getLong(1));
        c.close();
        return m;
    }

    public int pendingCount() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM tx WHERE status=0", null);
        int r = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return r;
    }

    // ---- notifikasi keuangan yang gagal dibaca (untuk dicek manual) ----
    public synchronized void addMissed(String pkg, String source, String raw) {
        SQLiteDatabase db = getWritableDatabase();
        Cursor c = db.query("missed", new String[]{"id"}, "raw=?", new String[]{raw}, null, null, null, "1");
        boolean dup = c.moveToFirst();
        c.close();
        if (dup) return;
        ContentValues v = new ContentValues();
        v.put("ts", System.currentTimeMillis());
        v.put("pkg", pkg);
        v.put("source", source);
        v.put("raw", raw);
        db.insert("missed", null, v);
        db.execSQL("DELETE FROM missed WHERE id NOT IN (SELECT id FROM missed ORDER BY ts DESC LIMIT 40)");
    }

    public List<String[]> missed() {
        List<String[]> l = new ArrayList<>();
        Cursor c = getReadableDatabase().query("missed", new String[]{"id", "ts", "source", "raw", "pkg"}, null, null, null, null, "ts DESC");
        while (c.moveToNext()) l.add(new String[]{c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4)});
        c.close();
        return l;
    }

    public synchronized void deleteMissed(String id) {
        getWritableDatabase().delete("missed", "id=?", new String[]{id});
    }
}
