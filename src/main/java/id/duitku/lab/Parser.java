package id.duitku.lab;

import id.duitku.lab.NotificationParser.Kind;
import static id.duitku.lab.NotificationParser.Kind.*;
import id.duitku.lab.NotificationParser.Result;
import java.util.*;
import java.util.regex.*;
final class Parser {
    static final int FLIP=5;
    static final int OVO=11,UOB_BANK=12,CUSTOM=100;
    static final String[] apps={"BCA mobile","myBCA","GoPay","DANA","ShopeePay","Flip","Kartu BCA · Gmail","Kartu UOB","Kartu UOB · Gmail","Kartu BCA","Kartu UOB","OVO","UOB","Kartu UOB · Grab","Kartu BCA · Grab"};
    static boolean wallet(int app){return app==2 || app==3 || app==4 || app==OVO;}
    static int index(String pkg){
        switch(pkg){
            case "com.bca": return 0;
            case "com.bca.mybca.omni.android": return 1;
            case "com.gojek.gopay": return 2;
            case "ovo.id": return OVO;
            case "id.dana": return 3;
            case "com.shopeepay.id": return 4;
            case "com.uob.id.digitalbank": return CardRules.UOB;
            case "com.grabtaxi.passenger": return CardRules.GRAB;
            case "id.flip": return FLIP;
            default:return -1;
        }
    }
    private static final Pattern DANA_PENDING=Pattern.compile(
        "(?i)\\b(?:selesaikan (?:sebelum|pembayaran|transaksi)|lanjutkan pembayaran|bayar sebelum|menunggu pembayaran|pembayaran (?:tertunda|pending)|pending payment|pending|belum dibayar)\\b");
    static boolean danaPending(String text){
        return DANA_PENDING.matcher(text.replace('\u00a0',' ').replaceAll("\\s+"," ")).find();
    }
    static boolean danaProtection(String title,String body){
        return title.trim().equalsIgnoreCase("DANA Protection") &&
            !amount.matcher(body.toLowerCase(Locale.ROOT)).find();
    }
    static boolean danaSender(String text){
        return text.toLowerCase(Locale.ROOT).matches(".*\\bpemasukan sebesar .*\\bdari (?:\\*{2}pay \\*{2}bit \\*{3}[^ ]+|(?:pt )?espay debit [^ ]+.*) di kategori transfer rekening\\.?$");
    }
    static int peer(String text){
        Matcher m=Pattern.compile("(?i)\\b(?:ke|dari|via|melalui|tujuan|from|to|top[ -]?up|isi saldo)\\s+(?:rekening\\s+)?(?:bank\\s+)?(bca|bank central asia|go[ -]?pay|dana|ovo|uob|shopee[ -]?pay)\\b").matcher(text);
        if(!m.find())return -1;
        String name=m.group(1).toLowerCase(Locale.ROOT).replaceAll("[ -]","");
        if(name.equals("bca") || name.equals("bankcentralasia"))return 0;
        if(name.equals("gopay"))return 2;
        if(name.equals("dana"))return 3;
        if(name.equals("uob"))return UOB_BANK;
        if(name.equals("ovo"))return OVO;
        return 4;
    }
    static final Pattern amount=Pattern.compile("(?:rp\\.?|idr)\\s*([0-9]+(?:[.,][0-9]+)*)(?![\\d.,]*\\d)");
    static boolean flipConfirmed(String t){
        if(t.matches(".*\\b(belum|akan|tidak|batal|refund|dikembalikan|kedaluwarsa|expired|pembatalan|harus|silakan|permintaan|pembayaran diterima|dana diterima|dalam proses|top up|isi saldo|bayar tagihan|jangan|ingat|menanti)\\b.*"))return false;
        return t.matches(".*\\b(transfer(?:mu|anmu|an)?|kirim uang|pengiriman uang|uangmu|uang kamu|transaksi|dikirim|terkirim)\\b.*")
            && t.matches(".*\\b(berhasil|sukses|selesai|terkirim|sudah sampai|telah sampai|telah dikirim|sudah dikirim|completed|successful)\\b.*");
    }

    static int resolveSource(int app,String text){
        if(app==CardRules.UOB){
            String t=text.toLowerCase(Locale.ROOT);
            if(!CardRules.mentions(t) && !CardRules.bill(t) && !t.matches(".*\\b(card|kartu|limit|tagihan)\\b.*"))app=UOB_BANK;
        }
        return app;
    }
    static String read(String raw){return read(raw,-1);}
    static String read(String raw,int app){
        Result result=parse(raw,app);
        if(result==null)return null;
        if(result.amountIdr()==0)return "";
        return result.kind().label+" · Rp"+String.format(Locale.GERMANY,"%,d",result.amountIdr());
    }
    static Result parse(String raw,int app){
        if(app==3 && danaPending(raw))return null;
        if(CardRules.isGrab(app))return null; // Only accept a confirmed, locally paired receipt.
        String t=raw.toLowerCase(Locale.ROOT).replace('\u00a0',' ').replaceAll("\\s+"," ");
        if(t.matches(".*(otp|\\bpin\\b|password|verification|verifikasi|kode|rahasia|passcode|login|one.time|jangan bagikan|otorisasi|sandi|validasi|kode akses).*"))return null;
        if(t.matches(".*(promo|diskon|voucher|hemat|hingga|buruan|klaim sekarang|klaim hadiah|kesempatan menang|berkesempatan|yuk bayar|yuk transfer|bayar sekarang|ayo bayar|ayo transfer|cashback s[.]?d[.]?|dapatkan|minimal belanja|kesempatan|gagal|failed|pending|belum diterima|belum masuk|ditolak|tidak sukses|unsuccessful|declined|cancelled|canceled|akan diproses|akan didebet|akan didebit|akan dikredit|terjadwal|dijadwalkan|masih dalam proses|mohon konfirmasi|harap konfirmasi|permohonan|tertunda|diproses|dibatalkan|belum berhasil|tidak berhasil|menunggu|permintaan|tagihan jatuh tempo).*"))return null;
        if(app==2 && t.matches(".*\\b(belum dikirim|tidak terkirim|akan dikirim|transfer dijadwalkan|belum terkirim|silakan transfer|coba lagi)\\b.*"))return null;
        if(app==FLIP && !flipConfirmed(t))return null;
        boolean card=CardRules.isCard(app) || ((app==0 || app==1) && (CardRules.mentions(t) || CardRules.bill(t)));
        Kind cardFlow=card?CardRules.flow(t):null;
        if(card && cardFlow==null)return null;
        if(card && t.matches(".*\\b(?:usd|sgd|eur|jpy|aud|gbp)\\s*[0-9].*"))return null;
        Matcher m=amount.matcher(t);
        if(!m.find())return new Result(UNRESOLVED,0);
        String a=m.group(1);
        // Explicit optional groups avoid a bounded-repeat mismatch in TeaVM 0.14.1.
        if(m.find() || !a.matches("(?:\\d{1,12}|\\d{1,3}\\.\\d{3}(?:\\.\\d{3})?(?:\\.\\d{3})?|\\d{1,3},\\d{3}(?:,\\d{3})?(?:,\\d{3})?)(?:[.,]00)?"))return new Result(UNRESOLVED,0);
        a=a.replaceFirst("[.,]00$","").replace(".","").replace(",","");
        long n=Long.parseLong(a);
        if(n==0)return new Result(UNRESOLVED,0);
        if(card)return new Result(cardFlow,n);
        if(app==FLIP)return new Result(FLIP_RECEIPT,n);
        if(app==4 && t.matches(".*\\btransfer masuk\\s+(?:rp\\.?|idr)\\s*[0-9.,]+\\s+dari\\s+.+")
                && !t.matches(".*\\b(belum|akan|batal|tidak|refund|dikembalikan)\\b.*"))
            return new Result(INCOME,n);
        if(app==UOB_BANK){
            if(t.matches(".*\\b(?:usd|sgd|eur|jpy|aud|gbp|points?|poin|refund|reversal|belum|akan|card|kartu|tagihan|limit)\\b.*"))return null;
            if(t.matches(".*\\b(?:transfer masuk|dana masuk|uang masuk|dikreditkan|credited|menerima transfer|transfer received|transfer dari|transfer berhasil dari)\\b.*"))return new Result(INCOME,n);
            if(t.matches(".*\\b(?:didebit|didebet|debited|transfer keluar|transfer berhasil|transfer sukses|payment successful)\\b.*"))return new Result(EXPENSE,n);
        }
        if(app==OVO){
            if(t.matches(".*\\b(belum|akan|tidak|batal|refund|dikembalikan|points?|poin|menunggu|permintaan)\\b.*"))return null;
            if(t.matches(".*\\b(top[ -]?up|isi saldo)\\b.*") && t.matches(".*\\b(berhasil|sukses|diterima|masuk)\\b.*"))return new Result(TOP_UP,n);
            boolean sent=t.matches(".*\\b(pembayaran|bayar|pembelian|transfer ke|dikirim ke|terkirim ke|mengirim|transfer berhasil .*ke)\\b.*");
            boolean received=t.matches(".*\\b(transfer masuk|menerima|dana masuk|uang masuk|saldo masuk|transfer dari|kiriman dari|diterima dari)\\b.*");
            if(sent && received)return new Result(UNKNOWN_DIRECTION,n);
            if(received)return new Result(INCOME,n);
            if(sent && t.matches(".*\\b(berhasil|sukses|terkirim|telah dikirim|sudah dikirim)\\b.*"))return new Result(EXPENSE,n);
        }
        if(app==3){
            if(t.matches(".*\\b(?:rp\\.?|idr)\\s*[0-9.,]+ (?:telah|sudah|berhasil) dibayar ke .{1,80} dengan (?:credit card|kartu kredit)(?:\\s*💸)?[.!]?\\s*")
                && !t.matches(".*\\b(belum|tidak|refund|dikembalikan|batal)\\b.*"))
                return new Result(DANA_CARD_RECEIPT,n);
            if(t.matches(".*\\b(belum|akan|tidak|jangan|batal|refund|dikembalikan)\\b.*"))return null;
            if(t.matches(".*\\b(?:rp\\.?|idr)\\s*[0-9.,]+\\s+(?:telah|sudah|berhasil) dikirim ke .+"))
                return new Result(EXPENSE,n);
            if(t.matches(".*\\b(transfer masuk|uang masuk|saldo masuk|telah diterima|sudah diterima|menerima uang)\\b.*"))
                return new Result(INCOME,n);
        }
        if(app==2){
            if(t.matches(".*\\b(refund|dikembalikan|pengembalian dana)\\b.*"))return new Result(UNKNOWN_DIRECTION,n);
            boolean received=t.matches(".*\\b(diterima|terima uang|menerima|masuk|kiriman dari|dikirim dari|transfer dari)\\b.*");
            boolean sent=t.matches(".*\\b((?:udah|sudah|telah|berhasil) (?:di)?kirim(?:kan)? ke|terkirim ke|dikirim ke|transfer berhasil .* ke|berhasil transfer ke)\\b.*");
            if(sent && received)return new Result(UNKNOWN_DIRECTION,n);
            if(sent)return new Result(EXPENSE,n);
            if(received && t.matches(".*\\b(berhasil|diterima|masuk|menerima|udah|sudah|telah)\\b.*"))return new Result(INCOME,n);
        }
        if(app==0 || app==1){
            Kind flow=bcaFlow(t.replaceFirst("^(?:catatan finansial|bca mobile|mybca)\\s*[:\\-]?\\s*",""));
            if(flow!=null)return new Result(flow,n);
        }
        boolean in=t.matches(".*(diterima|menerima|masuk|credited|received|dikreditkan|terima uang|mendapat kiriman).*");
        boolean out=t.matches(".*(bayar|pembelian|debit|mengirim|kirim uang|terkirim|keluar|paid|payment|sent|transfer ke|transfer keluar|transfer .* ke |berkurang).*");
        boolean top=t.matches(".*(top.?up|isi saldo).*");
        if(!in && !out && !top && !t.matches(".*(transaksi|transfer|qris).*"))return new Result(UNRESOLVED,0);
        Kind type=top?TOP_UP:in==out?UNKNOWN_DIRECTION:in?INCOME:EXPENSE;
        if(!t.matches(".*(berhasil|sukses|successful|diterima|menerima|terkirim|received|dikreditkan|didebit|paid|telah masuk).*"))type=UNKNOWN_STATUS;
        return new Result(type,n);
    }

    private static final Pattern DIARY=Pattern.compile(
        "(?i)\\b(pengeluaran|pemasukan|income|expense|expenditure)\\s+(?:sebesar\\s+|of\\s+)?(?:idr|rp\\.?)\\s*[0-9.,]+(?:\\s+(?:dari|ke|from|to)\\s+.{1,100}?)?\\s+(?:di kategori|pada kategori|in (?:the )?category)\\s+([\\p{L}][\\p{L} &/\\-]{1,54})[.!]?$");
    static String category(String raw){
        Matcher m=DIARY.matcher(raw.replace('\u00a0',' ').replaceAll("\\s+"," ").trim());
        return m.find()?m.group(2).trim():"";
    }
    // A debit/credit posted to a deposit account is stronger evidence than
    // the generic words "transfer", "kartu debit" or "kartu kredit".
    private static Kind bcaFlow(String t){

        if(t.matches(".*\\b(akan |harap |silakan |segera lakukan|jatuh tempo|sisa tagihan|dalam proses|belum |tidak dapat|tidak sukses|not successful).*"))return UNKNOWN_STATUS;
        Matcher diary=DIARY.matcher(t.trim());
        if(diary.find())return diary.group(1).matches("pemasukan|income")?INCOME:EXPENSE;
        if(t.matches(".*(top.?up|isi saldo).*"))return TOP_UP;
        if(t.matches(".*\\bpengeluaran sebesar\\b.*"))return EXPENSE;
        if(t.matches(".*\\bpemasukan sebesar\\b.*"))return INCOME;
        boolean refund=t.matches(".*\\b(refund|pengembalian dana|dana kembali|dikembalikan)\\b.*");
        boolean plus=t.matches(".*\\b(dikredit(?:kan)?|credited|ditransfer ke rekening anda|transfer (?:dana )?masuk|transfer dari|dana masuk|uang masuk|saldo bertambah|penerimaan dana|menerima|diterima|received|incoming transfer|credit transaction|transaksi (?:cr|kredit)|(?<!kartu )kredit(?: masuk)?(?: sebesar)? (?=rp|idr)|mutasi kredit|kredit masuk|kredit rekening|kredit sebesar)\\b.*")
            ||t.matches("^(kredit|cr)\\b.*");
        boolean minus=t.matches(".*\\b(dideb[ei]t(?:kan)?|debited|pendeb[ei]tan|transfer (?:dana )?keluar|dana keluar|uang keluar|saldo berkurang|penarikan tunai|tarik tunai|mengirim(?:kan)?|terkirim|outgoing transfer|debit transaction|transaksi (?:db|deb[ei]t)|(?<!kartu )deb[ei]t(?: keluar)?(?: sebesar)? (?=rp|idr)|mutasi deb[ei]t|deb[ei]t rekening|deb[ei]t sebesar)\\b.*")
            ||t.matches("^(deb[ei]t|db)\\b.*");
        if(refund)return minus?UNKNOWN_DIRECTION:t.matches(".*(berhasil|sukses|dikembalikan|dikreditkan|diterima).*")?INCOME:UNKNOWN_STATUS;
        if(plus && minus)return UNKNOWN_DIRECTION;
        if(plus)return INCOME;
        if(minus)return EXPENSE;
        if(t.matches(".*\\b(transfer|trf|kirim uang)\\b.*\\b(ke|kepada|to)\\b.*") && !t.contains("rekening anda"))return EXPENSE;
        if(t.matches(".*\\b(pembayaran|pembelian|pembelanjaan|transaksi qris|bayar qris|transaksi kartu debit)\\b.*"))return EXPENSE;
        if(t.matches(".*\\b(qris|paid)\\b.*(sukses|berhasil|successful).*"))return EXPENSE;
        return null;
    }
}
