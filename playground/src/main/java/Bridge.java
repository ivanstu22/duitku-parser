import id.duitku.lab.NotificationParser;
import org.teavm.jso.JSExport;

public final class Bridge {
    public static void main(String[] args) {}

    @JSExport
    public static String parseNotification(String pkg, String text) {
        NotificationParser.Result r = NotificationParser.parse(pkg, text == null || text.length() > 2048 ? text : text.trim());
        return r.kind().name() + ":" + r.amountIdr();
    }
}
