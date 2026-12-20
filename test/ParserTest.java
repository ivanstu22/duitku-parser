import id.duitku.lab.NotificationParser;
import id.duitku.lab.NotificationParser.Kind;
import static id.duitku.lab.NotificationParser.Kind.*;

public class ParserTest {
    private static int count;

    private static void check(String pkg, String text, Kind kind, long amount) {
        NotificationParser.Result r = NotificationParser.parse(pkg, text);
        count++;
        if (Boolean.getBoolean("duitku.parity")) {
            System.out.println(encode(pkg) + "|" + encode(text) + "|" + r.kind() + ":" + r.amountIdr());
        }
        if (r.kind() != kind || r.amountIdr() != amount)
            throw new AssertionError("Case " + count + ": expected " + kind + " / " + amount
                + ", got " + r.kind() + " / " + r.amountIdr());
    }

    private static String encode(String value) {
        return value == null ? "-" : java.util.Base64.getEncoder()
            .encodeToString(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    public static void main(String[] args) {
        String dana = "id.dana";
        String paid = "Pembayaran berhasil Rp12.345";
        String uob = "com.uob.id.digitalbank";
        check(dana, paid, EXPENSE, 12345);
        check(dana, "Uang masuk Rp1.234.567", INCOME, 1234567);
        check(dana, "Rp75.000 sudah dibayar ke Toko Contoh dengan kartu kredit", DANA_CARD_RECEIPT, 75000);
        check("com.bca", "Pengeluaran sebesar IDR 1,250,000.00 di kategori Makanan.", EXPENSE, 1250000);
        check("com.bca.mybca.omni.android", "Pemasukan sebesar IDR 5.00 di kategori Transfer Rekening.", INCOME, 5);
        check("com.gojek.gopay", "Uang terkirim Rp8.000", EXPENSE, 8000);
        check("ovo.id", "Top up berhasil Rp10.000", TOP_UP, 10000);
        check("com.shopeepay.id", "Transfer masuk Rp2.000 dari Contoh", INCOME, 2000);
        check("id.flip", "Transfer berhasil Rp50.000 ke BCA", FLIP_RECEIPT, 50000);
        check(uob, "Transfer masuk Rp25.000", INCOME, 25000);
        check(uob, "UOB credit card purchase approved IDR 7,500.00", EXPENSE, 7500);
        check("com.bca", "Pembayaran kartu kredit berhasil Rp45.000", CARD_REPAYMENT, 45000);
        check("com.gojek.gopay", "Refund Rp55.000", UNKNOWN_DIRECTION, 55000);
        check(dana, "Transfer Rp10.000", UNKNOWN_STATUS, 10000);
        check(dana, paid + " saldo Rp88.000", UNRESOLVED, 0);
        check(dana, "Pembayaran berhasil Rp0", UNRESOLVED, 0);
        check(dana, "Pembayaran berhasil Rp5.23", UNRESOLVED, 0);
        check(dana, "Selesaikan pembayaran Rp10.000", IGNORED, 0);
        check(dana, "Promo " + paid, IGNORED, 0);
        check(dana, "OTP " + paid, IGNORED, 0);
        check(uob, "Credit card declined Rp50.000", IGNORED, 0);
        check("id.flip", "Transfer dalam proses Rp9.000", IGNORED, 0);
        check("other.app", paid, UNSUPPORTED, 0);
        check("com.grabtaxi.passenger", paid, UNSUPPORTED, 0);
        check(null, paid, UNSUPPORTED, 0);
        check(dana, null, IGNORED, 0);
        check(dana, "   ", IGNORED, 0);
        String boundary = String.format("%-2048s", paid);
        check(dana, boundary, EXPENSE, 12345);
        check(dana, boundary + " ", IGNORED, 0);
        System.out.println(count + " standalone parser checks passed");
    }
}
