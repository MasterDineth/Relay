package app.relay.chat.core.route;

/** Cheap token estimator (no tokenizer on device): ~4 chars per token for Latin text, ~1 per wide char. */
public final class Tokens {
    private Tokens() {}

    public static int estimate(String s) {
        if (s == null || s.isEmpty()) return 0;
        int ascii = 0;
        int wide = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c < 0x250) ascii++;
            else wide++;
        }
        return (int) Math.ceil(ascii / 3.8 + wide * 0.9);
    }
}
