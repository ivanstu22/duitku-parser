import id.duitku.lab.NotificationParser;

public class Example {
    public static void main(String[] args) {
        NotificationParser.Result result = NotificationParser.parse(
            "id.dana", "Pembayaran berhasil Rp12.345");
        System.out.println(result.kind() + " " + result.amountIdr());
    }
}
