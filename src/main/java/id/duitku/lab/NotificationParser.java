package id.duitku.lab;

/** Stateless recognition of a single Indonesian payment notification. */
public final class NotificationParser {
    private NotificationParser() {}

    public enum Kind {
        INCOME("Masuk"), EXPENSE("Keluar"), TOP_UP("Top up"),
        CARD_REPAYMENT("Pelunasan"), DANA_CARD_RECEIPT("Kartu DANA"),
        FLIP_RECEIPT("Bukti Flip"), UNKNOWN_DIRECTION("Cek arah"),
        UNKNOWN_STATUS("Cek status"), UNRESOLVED(""), IGNORED(""), UNSUPPORTED("");

        final String label;
        Kind(String label) { this.label = label; }
    }

    /** Immutable. Does not retain notification text or sender information. */
    public static final class Result {
        private final Kind kind;
        private final long amountIdr;

        Result(Kind kind, long amountIdr) {
            this.kind = kind;
            this.amountIdr = amountIdr;
        }

        public Kind kind() { return kind; }

        /** Whole rupiah, or zero when no reliable amount is available. */
        public long amountIdr() { return amountIdr; }
    }

    /**
     * Parse a package name and combined title/body. An unknown package never
     * falls back to generic parsing. Input is limited to 2048 UTF-16 units.
     * Receipts and uncertain results require reconciliation by the caller.
     */
    public static Result parse(String packageName, String text) {
        int app = packageName == null ? -1 : Parser.index(packageName);
        if (app < 0 || CardRules.isGrab(app)) return new Result(Kind.UNSUPPORTED, 0);
        if (text == null || text.length() > 2048 || text.trim().isEmpty())
            return new Result(Kind.IGNORED, 0);
        Result result = Parser.parse(text, Parser.resolveSource(app, text));
        return result == null ? new Result(Kind.IGNORED, 0) : result;
    }
}
