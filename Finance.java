package com.catatuang.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class Finance {
    private Finance() {}

    public static final String CASH = "Cash";
    public static final String CAT_MOVE = "Pindah Dana";

    public static final String[] CAT_OUT = {
            "Makan & Minum", "Belanja", "Transport", "Tagihan & Pulsa", "Transfer Keluar", "Kesehatan",
            "Pendidikan", "Sedekah & Infaq", "Hiburan", "Keluarga", "Tarik Tunai", "Pindah Dana", "Lainnya"};
    public static final String[] CAT_IN = {
            "Gaji", "Transfer Masuk", "Usaha", "Hadiah", "Refund/Cashback", "Pindah Dana", "Lainnya"};

    /** Paket aplikasi bank & e-wallet Indonesia. true = e-wallet, false = bank. */
    public static final Map<String, Object[]> KNOWN = new HashMap<>();
    static {
        bank("com.bca", "BCA mobile");
        bank("com.bca.mybca.omni.android", "myBCA");
        bank("com.bcadigital.blu", "blu by BCA");
        bank("id.co.bri.brimo", "BRImo");
        bank("id.co.bri.ceria", "Ceria BRI");
        bank("id.bmri.livin", "Livin' Mandiri");
        bank("com.bankmandiri.livin", "Livin' Mandiri");
        bank("src.com.bni", "BNI Mobile");
        bank("id.bni.wondr", "wondr BNI");
        bank("com.bsm.activity2", "BSI Mobile");
        bank("co.id.bankbsi.superapp", "BYOND BSI");
        bank("id.co.cimbniaga.mobile.android", "OCTO CIMB");
        bank("net.myinfosys.PermataMobileX", "PermataMobile");
        bank("com.jago.digitalBanking", "Bank Jago");
        bank("id.co.bankbkemobile.digitalbank", "SeaBank");
        bank("com.btpn.dc", "Jenius");
        bank("id.co.btn.mobilebanking.android", "BTN Mobile");
        bank("id.co.btn.bale", "Bale BTN");
        bank("com.danamon.dbank", "D-Bank Danamon");
        bank("com.ocbcnisp.onemobileapp", "OCBC");
        bank("com.bnc.finance", "Neo Bank");
        bank("com.alloapp.yump", "Allo Bank");
        bank("id.superbank.app", "Superbank");
        bank("com.maybank2u.life", "Maybank");
        bank("id.co.bankmega.meganet", "Mega Mobile");
        bank("com.panin.mobile", "Panin");
        bank("id.co.bjb.digi", "DIGI bjb");
        bank("com.bankjatim.jconnect", "JConnect Bank Jatim");
        bank("id.co.bankdki.jakone", "JakOne Mobile");
        bank("com.muamalat.dim", "Muamalat DIN");
        bank("id.co.bankbtpnsyariah", "BTPN Syariah");
        bank("com.krom.bank", "Krom Bank");
        wallet("com.gojek.gopay", "GoPay");
        wallet("com.gojek.app", "Gojek/GoPay");
        wallet("id.dana", "DANA");
        wallet("ovo.id", "OVO");
        wallet("com.shopee.id", "ShopeePay");
        wallet("com.shopeepay.id", "ShopeePay");
        wallet("com.telkom.mwallet", "LinkAja");
        wallet("com.grabtaxi.passenger", "Grab/OVO");
        wallet("id.flip", "Flip");
        wallet("com.btpns.isaku", "i.saku");
        wallet("com.astrapay", "AstraPay");
        wallet("com.doku.wallet", "DOKU");
        wallet("com.tokopedia.tkpd", "Tokopedia");
        wallet("com.bukalapak.android", "Bukalapak");
        wallet("com.lazada.android", "Lazada");
        wallet("com.blibli.mobile", "Blibli");
        wallet("com.traveloka.android", "Traveloka");
        wallet("id.co.ottocash", "OttoCash");
        wallet("com.kredivo.userapp", "Kredivo");
        wallet("com.akulaku.android", "Akulaku");
        // SMS banking
        bank("com.google.android.apps.messaging", "SMS");
        bank("com.android.mms", "SMS");
        bank("com.samsung.android.messaging", "SMS");
        bank("com.android.messaging", "SMS");
    }
    private static void bank(String p, String n) { KNOWN.put(p, new Object[]{n, false}); }
    private static void wallet(String p, String n) { KNOWN.put(p, new Object[]{n, true}); }

    /** Aplikasi yang tidak pernah dibaca walau mode "semua aplikasi" aktif. */
    public static final Set<String> IGNORED = new HashSet<>();
    static {
        String[] ig = {"com.whatsapp", "com.whatsapp.w4b", "org.telegram.messenger", "org.thunderdog.challegram",
                "com.google.android.gm", "com.instagram.android", "com.facebook.katana", "com.facebook.orca",
                "com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.google.android.youtube", "jp.naver.line.android",
                "com.discord", "com.twitter.android", "android", "com.android.systemui", "com.google.android.gms",
                "com.android.vending", "com.microsoft.office.outlook", "com.google.android.apps.photos"};
        for (String s : ig) IGNORED.add(s);
    }

    public static boolean isKnown(String pkg) { return KNOWN.containsKey(pkg); }

    public static boolean isWallet(String pkg) {
        Object[] o = KNOWN.get(pkg);
        return o != null && (Boolean) o[1];
    }

    public static String appName(Context c, String pkg) {
        Object[] o = KNOWN.get(pkg);
        if (o != null) return (String) o[0];
        try {
            PackageManager pm = c.getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            return String.valueOf(pm.getApplicationLabel(ai));
        } catch (Exception e) {
            return pkg;
        }
    }

    public static String rupiah(long v) {
        String s = String.format(Locale.US, "%,d", Math.abs(v)).replace(',', '.');
        return (v < 0 ? "-Rp" : "Rp") + s;
    }

    public static String guessCategory(String type, String text) {
        String t = text == null ? "" : text.toLowerCase(Locale.ROOT);
        if ("IN".equals(type)) {
            if (has(t, "gaji", "salary", "payroll", "honor", "tunjangan")) return "Gaji";
            if (has(t, "cashback", "refund", "pengembalian", "dikembalikan")) return "Refund/Cashback";
            if (has(t, "top up", "topup", "top-up", "isi saldo")) return CAT_MOVE;
            return "Transfer Masuk";
        }
        if (has(t, "tarik tunai", "penarikan tunai", "atm")) return "Tarik Tunai";
        if (has(t, "top up", "topup", "top-up", "isi saldo")) return CAT_MOVE;
        if (has(t, "gofood", "grabfood", "shopeefood", "resto", "makan", "kopi", "coffee", "cafe", "kafe", "bakso", "warung",
                "mie", "ayam", "pizza", "burger", "mcd", "kfc", "chatime", "janji jiwa", "kenangan", "starbucks", "roti",
                "geprek", "sate", "nasi", "martabak", "es teh", "food")) return "Makan & Minum";
        if (has(t, "goride", "gocar", "grabbike", "grabcar", "gojek", "grab", "maxim", "bensin", "pertamina", "shell",
                "spbu", "parkir", "tol", "krl", "kai", "transjakarta", "mrt", "busway", "flazz", "e-toll", "etoll", "ojek"))
            return "Transport";
        if (has(t, "pln", "token", "listrik", "pulsa", "paket data", "kuota", "pdam", "bpjs", "indihome", "internet", "wifi",
                "telkomsel", "xl", "indosat", "tri ", "smartfren", "tagihan", "cicilan", "angsuran", "asuransi", "pajak"))
            return "Tagihan & Pulsa";
        if (has(t, "apotek", "kimia farma", "klinik", "rumah sakit", "dokter", "halodoc", "obat")) return "Kesehatan";
        if (has(t, "spp", "sekolah", "kursus", "buku", "gramedia", "uang pangkal")) return "Pendidikan";
        if (has(t, "infaq", "infak", "sedekah", "zakat", "donasi", "wakaf", "kitabisa", "masjid", "baznas")) return "Sedekah & Infaq";
        if (has(t, "netflix", "spotify", "bioskop", "cgv", "xxi", "game", "steam", "youtube premium")) return "Hiburan";
        if (has(t, "indomaret", "alfamart", "alfamidi", "superindo", "hypermart", "giant", "transmart", "tokopedia",
                "shopee", "lazada", "blibli", "tiktok shop", "pasar", "toko", "mart", "belanja", "pesanan", "order"))
            return "Belanja";
        if (has(t, "transfer", "kirim", "bi-fast", "bifast")) return "Transfer Keluar";
        return "Lainnya";
    }

    private static boolean has(String t, String... w) {
        for (String s : w) if (t.contains(s)) return true;
        return false;
    }

    public static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("catatuang", Context.MODE_PRIVATE);
    }

    public static long startOfDay(long ts) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ts);
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    public static long startOfMonth(int year, int month) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(year, month, 1, 0, 0, 0);
        return c.getTimeInMillis();
    }

    public static String fmt(String pattern, long ts) {
        return new SimpleDateFormat(pattern, new Locale("id", "ID")).format(ts);
    }
}
