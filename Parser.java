package com.catatuang.app;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Membaca nominal, jenis (masuk/keluar) dan merchant dari teks notifikasi bank / e-wallet. */
public final class Parser {

    public static final class Result {
        public long amount;
        public String type;      // "OUT" atau "IN"
        public String merchant;  // bisa null
        @Override public String toString() { return type + " " + amount + " " + merchant; }
    }

    private static final Pattern AMOUNT = Pattern.compile(
            "(?i)(?:rp\\.?|idr)\\s*:?\\s*([0-9]{1,3}(?:[.,][0-9]{3})+|[0-9]+)(?:[.,]([0-9]{1,2}))?(?![0-9])");

    private static final Pattern MERCHANT = Pattern.compile(
            "(?i)(?:^|[\\s,(])(?:di merchant|merchant|di|ke|kepada|dari|pada merchant|at|to|from|penerima|tujuan)\\s*:?\\s+([A-Za-z0-9&'@./\\- ]{2,60})");

    private static final String[] NOT_AMOUNT_BEFORE = {
            "saldo", "sisa", "biaya", "admin", "fee", "limit", "minimal", "min.", "maks", "hingga", "s.d", "s/d", "sampai", "total saldo"};

    private static final String[] PROMO = {
            "diskon", "promo", "voucher", "dapatkan", "hemat", "gratis", "kupon", "klaim", "ayo ", "yuk", "buruan",
            "cashback hingga", "s.d.", "khusus", "penawaran", "pinjaman", "tagihan kamu", "jatuh tempo", "segera bayar",
            "menunggu pembayaran", "belum dibayar", "kode otp", "otp", "jangan berikan", "verifikasi"};

    private static final String[] DONE = {"berhasil", "sukses", "telah", "sudah", "success", "successful", "diterima", "masuk"};

    private static final String[] IN_WORDS = {
            "transfer masuk", "dana masuk", "uang masuk", "saldo masuk", "menerima", "diterima dari", "terima dari",
            "kamu terima", "anda terima", "anda menerima", "received", "incoming", "kredit", " cr ", "(cr)", "refund",
            "pengembalian dana", "dikembalikan", "cashback", "gaji", "kiriman dari", "mendapat", "mendapatkan saldo",
            "isi saldo berhasil", "top up berhasil", "topup berhasil", "top-up berhasil"};

    private static final String[] OUT_WORDS = {
            "pembayaran", "membayar", "bayar ", "dibayar", "keluar", "debit", " db ", "(db)", "transfer ke", "kirim uang",
            "mengirim", "dikirim ke", "pembelian", "membeli", "beli ", "tarik tunai", "penarikan", "payment", "paid",
            "purchase", "qris", "potong", "autodebet", "auto debet", "transaksi kartu", "belanja", "transfer keluar",
            "transfer berhasil", "transfer sukses", "pengiriman", "sent"};

    private static final String[] TXN = {
            "transaksi", "transfer", "pembayaran", "bayar", "berhasil", "sukses", "debit", "kredit", "masuk", "keluar",
            "terima", "menerima", "kirim", "top up", "topup", "top-up", "isi saldo", "tarik", "qris", "payment", "received", "paid",
            "refund", "cashback", "pembelian", "belanja"};

    private Parser() {}

    public static Result parse(String rawText, boolean isWallet) {
        if (rawText == null) return null;
        String text = rawText.replace('\n', ' ').replace(' ', ' ').trim();
        String low = " " + text.toLowerCase(Locale.ROOT) + " ";

        if (!containsAny(low, TXN)) return null;
        if (containsAny(low, PROMO) && !containsAny(low, DONE)) return null;
        if (low.contains("otp") || low.contains("kode verifikasi")) return null;

        long amount = findAmount(text);
        if (amount <= 0) return null;

        String type = detectType(low, isWallet);
        if (type == null) return null;

        Result r = new Result();
        r.amount = amount;
        r.type = type;
        r.merchant = findMerchant(text);
        return r;
    }

    static long findAmount(String text) {
        Matcher m = AMOUNT.matcher(text);
        long fallback = -1;
        while (m.find()) {
            long v = toLong(m.group(1));
            if (v <= 0) continue;
            int s = Math.max(0, m.start() - 18);
            String before = text.substring(s, m.start()).toLowerCase(Locale.ROOT);
            if (containsAny(before, NOT_AMOUNT_BEFORE)) {
                if (fallback < 0 && !before.contains("saldo") && !before.contains("sisa")) fallback = -1;
                continue;
            }
            return v;
        }
        return fallback;
    }

    private static long toLong(String g) {
        String digits = g.replace(".", "").replace(",", "");
        if (digits.isEmpty() || digits.length() > 13) return -1;
        try { return Long.parseLong(digits); } catch (NumberFormatException e) { return -1; }
    }

    static String detectType(String low, boolean isWallet) {
        int in = score(low, IN_WORDS);
        int out = score(low, OUT_WORDS);

        boolean topup = low.contains("top up") || low.contains("topup") || low.contains("top-up") || low.contains("isi saldo");
        if (topup) {
            // Top up dilihat dari e-wallet = uang masuk; dilihat dari bank = uang keluar
            if (isWallet) in += 2; else out += 2;
        }
        // "transfer ... dari X" tanpa kata keluar → masuk
        if (low.contains(" dari ") && out == 0) in += 1;

        if (in == 0 && out == 0) {
            if (low.contains("transaksi") || low.contains("berhasil") || low.contains("sukses")) return "OUT";
            return null;
        }
        return in > out ? "IN" : "OUT";
    }

    private static int score(String low, String[] words) {
        int s = 0;
        for (String w : words) if (low.contains(w)) s++;
        return s;
    }

    private static final Pattern AN = Pattern.compile("(?i)\\ba\\.?\\s?n\\.?\\s+([A-Za-z][A-Za-z .'\\-]{1,40})");

    static String findMerchant(String text) {
        Matcher an = AN.matcher(text);
        if (an.find()) {
            String c = cut(an.group(1).trim(), new String[]{" berhasil", " sukses", " sebesar", " rp", " pada ", " tgl", " ."});
            c = c.replaceAll("[.\\-\\s]+$", "").trim();
            if (c.length() >= 2) return c;
        }
        Matcher m = MERCHANT.matcher(text);
        while (m.find()) {
            String c = m.group(1).trim();
            c = cut(c, new String[]{" sebesar", " senilai", " pada ", " tgl", " tanggal", " rp", " idr", " berhasil",
                    " sukses", " via ", " melalui", " dengan ", " no.", " ref", " saldo", " telah", " sudah", " jam ", " pukul",
                    " untuk ", " ."});
            c = c.replaceAll("[.\\-\\s]+$", "").trim();
            String lc = c.toLowerCase(Locale.ROOT);
            if (c.length() < 2) continue;
            if (lc.startsWith("rp") || lc.matches("^[0-9 .,:/-]+$")) continue;
            if (lc.startsWith("saldo") || lc.startsWith("rekening") || lc.startsWith("akun ")) continue;
            if (lc.equals("rekening") || lc.equals("akun") || lc.equals("anda") || lc.equals("kamu")) continue;
            if (c.length() > 40) c = c.substring(0, 40).trim();
            return c;
        }
        return null;
    }

    private static String cut(String s, String[] stops) {
        String low = " " + s.toLowerCase(Locale.ROOT);
        int best = low.length();
        for (String st : stops) {
            int i = low.indexOf(st, 1);
            if (i > 0 && i < best) best = i;
        }
        return s.substring(0, Math.max(0, best - 1));
    }

    static boolean containsAny(String low, String[] words) {
        for (String w : words) if (low.contains(w)) return true;
        return false;
    }
}
