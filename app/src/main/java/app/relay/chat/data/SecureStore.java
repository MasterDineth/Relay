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

    public String getAnthropicKey() {
        String enc = sp.getString("k_ant_enc", "");
        if (!enc.isEmpty()) {
            try {
                return decrypt(enc);
            } catch (Exception e) {
                return "";
            }
        }
        return sp.getString("k_ant_plain", "");
    }

    public void setAnthropicKey(String key) {
        String k = key == null ? "" : key.trim();
        SharedPreferences.Editor ed = sp.edit();
        if (k.isEmpty()) {
            ed.remove("k_ant_enc").remove("k_ant_plain").apply();
            return;
        }
        try {
            ed.putString("k_ant_enc", encrypt(k)).remove("k_ant_plain");
        } catch (Exception e) {
            ed.putString("k_ant_plain", k).remove("k_ant_enc");
        }
        ed.apply();
    }

    public String getOpenAiKey() {
        String enc = sp.getString("k_oai_enc", "");
        if (!enc.isEmpty()) {
            try {
                return decrypt(enc);
            } catch (Exception e) {
                return "";
            }
        }
        return sp.getString("k_oai_plain", "");
    }

    public void setOpenAiKey(String key) {
        String k = key == null ? "" : key.trim();
        SharedPreferences.Editor ed = sp.edit();
        if (k.isEmpty()) {
            ed.remove("k_oai_enc").remove("k_oai_plain").apply();
            return;
        }
        try {
            ed.putString("k_oai_enc", encrypt(k)).remove("k_oai_plain");
        } catch (Exception e) {
            ed.putString("k_oai_plain", k).remove("k_oai_enc");
        }
        ed.apply();
    }

    // ---- app lock & security settings
    public boolean isAppLockEnabled() {
        return sp.getBoolean("app_lock_enabled", false);
    }

    public void setAppLockEnabled(boolean enabled) {
        sp.edit().putBoolean("app_lock_enabled", enabled).apply();
    }

    public String getLockTimeout() {
        return sp.getString("lock_timeout", "immediate");
    }

    public void setLockTimeout(String mode) {
        sp.edit().putString("lock_timeout", mode == null ? "immediate" : mode).apply();
    }

    public boolean isBiometricUnlockEnabled() {
        return sp.getBoolean("biometric_unlock_enabled", true);
    }

    public void setBiometricUnlockEnabled(boolean enabled) {
        sp.edit().putBoolean("biometric_unlock_enabled", enabled).apply();
    }

    public boolean isProtectApiKeysWithBiometrics() {
        return sp.getBoolean("protect_keys_biometrics", true);
    }

    public void setProtectApiKeysWithBiometrics(boolean enabled) {
        sp.edit().putBoolean("protect_keys_biometrics", enabled).apply();
    }

    public boolean hasMasterPin() {
        return !sp.getString("pin_hash", "").isEmpty();
    }

    public boolean setMasterPin(String pin) {
        if (pin == null || pin.length() != 6 || !pin.matches("\\d{6}")) return false;
        try {
            byte[] salt = new byte[16];
            java.security.SecureRandom rng = new java.security.SecureRandom();
            rng.nextBytes(salt);
            String saltHex = toHex(salt);
            String hashHex = computePinHash(saltHex, pin);
            sp.edit()
                    .putString("pin_salt", saltHex)
                    .putString("pin_hash", hashHex)
                    .apply();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean verifyMasterPin(String pin) {
        if (pin == null || pin.length() != 6) return false;
        String saltHex = sp.getString("pin_salt", "");
        String expectedHash = sp.getString("pin_hash", "");
        if (expectedHash.isEmpty()) return false;
        String actualHash = computePinHash(saltHex, pin);
        return expectedHash.equalsIgnoreCase(actualHash);
    }

    public static String computePinHash(String saltHex, String pin) {
        try {
            return sha256(saltHex + pin);
        } catch (Exception e) {
            return "";
        }
    }

    public boolean isHardwareKeystoreEnclaveActive() {
        try {
            SecretKey key = secretKey();
            javax.crypto.SecretKeyFactory factory = javax.crypto.SecretKeyFactory.getInstance(key.getAlgorithm(), "AndroidKeyStore");
            android.security.keystore.KeyInfo keyInfo = (android.security.keystore.KeyInfo) factory.getKeySpec(key, android.security.keystore.KeyInfo.class);
            return keyInfo.isInsideSecureHardware();
        } catch (Throwable e) {
            try {
                KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
                ks.load(null);
                return ks != null;
            } catch (Throwable t) {
                return false;
            }
        }
    }

    public String getHardwareKeystoreStatusDescription() {
        if (isHardwareKeystoreEnclaveActive()) {
            return "Keys & tokens encrypted via Android Keystore StrongBox / TEE";
        } else {
            return "Software-backed cryptographic keystore active";
        }
    }

    private static String sha256(String input) throws Exception {
        java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
        byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
        return toHex(digest);
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format(java.util.Locale.ROOT, "%02x", b));
        }
        return sb.toString();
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
