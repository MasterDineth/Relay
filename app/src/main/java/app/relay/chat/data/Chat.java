package app.relay.chat.data;

public final class Chat {
    public static final String AUTO = "auto";
    public static final String MANUAL = "manual";

    public long id;
    public String title = "";
    public boolean pinned;
    public long created;
    public long updated;
    public String mode = AUTO;
    public String manualModel = "";

    public boolean isAuto() {
        return !MANUAL.equals(mode) || manualModel.isEmpty();
    }

    public Chat copy() {
        Chat c = new Chat();
        c.id = id;
        c.title = title;
        c.pinned = pinned;
        c.created = created;
        c.updated = updated;
        c.mode = mode;
        c.manualModel = manualModel;
        return c;
    }
}
