package id.duitku.lab;

import id.duitku.lab.NotificationParser.Kind;
import static id.duitku.lab.NotificationParser.Kind.*;

abstract class CardRules {
    static final int APP=6, UOB=7, UOB_MAIL=8, BCA_MANUAL=9, UOB_MANUAL=10, GRAB=13, GRAB_BCA=14;
    static boolean isGrab(int app){return app==GRAB || app==GRAB_BCA;}
    static boolean email(int app){return app==APP || app==UOB_MAIL;}
    static boolean isCard(int app){return isGrab(app) || app==UOB || email(app);}
    static boolean mentions(String t){
        return t.contains("kartu kredit") || t.contains("credit card") || t.contains("kartukreditbca");
    }
    static boolean bill(String t){
        return t.matches(".*\\b(pembayaran (?:tagihan )?kartu kredit|bayar (?:tagihan )?kartu kredit|pelunasan kartu kredit|credit card bill payment|pembayaran tagihan kk|(?:bayar|pembayaran|pelunasan) (?:tagihan )?(?:cc|kk)|(?:pembayaran|bayar) (?:tagihan )?(?:bca|uob) (?:credit card|kartu kredit))\\b.*");
    }
    static Kind flow(String t){
        if(!mentions(t) && !bill(t))return null;
        if(t.matches(".*\\b(cvv|cvc|otp|unsuccessful|not approved|not authorized|not authorised|tidak disetujui|dibatalkan|debit card|kartu debit|cash advance|tarik tunai|cashback|available credit|credit limit|pin|declined|ditolak|gagal|refund|pembatalan|reversal|dibatalkan|pengembalian|jatuh tempo|tagihan minimum|promo|penawaran|sisa limit|belum|tidak berhasil)\\b.*"))return null;
        if(bill(t))return t.matches(".*\\b(berhasil|diterima|lunas|sukses|pengeluaran sebesar|successful)\\b.*")?CARD_REPAYMENT:null;
        if(t.matches(".*\\b(tagihan|statement|minimum payment|angsuran|cicilan|akan dibebankan)\\b.*"))return null;
        return t.matches(".*\\b(terima kasih telah bertransaksi|berhasil|disetujui|telah bertransaksi|approved|successful|pembelanjaan|anda melakukan transaksi|transaksi sebesar|was used|has been used|telah digunakan|telah melakukan transaksi|thank you for using)\\b.*")?EXPENSE:null;
    }
}
