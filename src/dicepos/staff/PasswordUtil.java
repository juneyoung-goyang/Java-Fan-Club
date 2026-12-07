package dicepos.staff;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

// 비밀번호 솔트 + SHA-256 (① 김재민)
public class PasswordUtil {

    public static String newSalt() {
        byte[] bytes = new byte[8];
        new SecureRandom().nextBytes(bytes);
        return toHex(bytes);
    }

    // SHA-256(솔트 + 비밀번호) → 64자리 16진수
    public static String hash(String password, String salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] result = md.digest((salt + password).getBytes(StandardCharsets.UTF_8));
            return toHex(result);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
