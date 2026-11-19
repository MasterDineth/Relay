package app.relay.chat.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Stores the API key encrypted with a hardware-backed Android Keystore key; falls back to plain storage if that fails. */
public final class SecureStore {
    private static final String ALIAS = "relay_key_v1";
    private final SharedPreferences sp;

    public SecureStore(Context c) {
        sp = c.getApplicationContext().getSharedPreferences("relay_secure", Context.MODE_PRIVATE);
    }

    public boolean hasKey() {
        return !getKey().isEmpty();
    }

    public String getKey() {
        String enc = sp.getString("k_enc", "");
        if (!enc.isEmpty()) {
            try {
                return decrypt(enc);
            } catch (Exception e) {
                return "";
            }
        }
        return sp.getString("k_plain", "");
    }

    public void setKey(String key) {
        String k = key == null ? "" : key.trim();
        SharedPreferences.Editor ed = sp.edit();
        try {
            ed.putString("k_enc", encrypt(k)).remove("k_plain");
        } catch (Exception e) {
            ed.putString("k_plain", k).remove("k_enc");
        }
        ed.apply();
    }

    public void clear() {
        sp.edit().clear().apply();
    }

    /** "sk-or-v1-••••••••xxxx" or "Not configured" for display; never the whole key. */
    public static String mask(String key) {
        if (key == null || key.trim().isEmpty()) return "Not configured";
        String trimmed = key.trim();
        if (trimmed.length() <= 12) return "\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022";
        return trimmed.substring(0, 9) + "\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022" + trimmed.substring(trimmed.length() - 4);
    }

    private static SecretKey secretKey() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias(ALIAS)) return (SecretKey) ks.getKey(ALIAS, null);
        KeyGenerator kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        kg.init(new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build());
        return kg.generateKey();
    }

    private static String encrypt(String plain) throws Exception {
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, secretKey());
        byte[] iv = c.getIV();
        byte[] ct = c.doFinal(plain.getBytes(StandardCharsets.UTF_8));
        return Base64.encodeToString(iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(ct, Base64.NO_WRAP);
    }

    private static String decrypt(String stored) throws Exception {
        int sep = stored.indexOf(':');
        byte[] iv = Base64.decode(stored.substring(0, sep), Base64.NO_WRAP);
        byte[] ct = Base64.decode(stored.substring(sep + 1), Base64.NO_WRAP);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, secretKey(), new GCMParameterSpec(128, iv));
        return new String(c.doFinal(ct), StandardCharsets.UTF_8);
    }
}
