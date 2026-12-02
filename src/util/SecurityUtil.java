package util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;

/**
 * Enterprise cryptographic utility providing PBKDF2WithHmacSHA256 salted password hashing,
 * constant-time verification, legacy SHA-256 verification compatibility, and CSRF token generation.
 */
public class SecurityUtil {

    private static final String PBKDF2_PREFIX = "PBKDF2$";
    private static final String PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int PBKDF2_ITERATIONS = 65536;
    private static final int KEY_LENGTH_BITS = 256;
    private static final int SALT_BYTES = 16;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    /**
     * Hashes a plaintext password using salted PBKDF2WithHmacSHA256.
     * Format: PBKDF2$iterations$base64Salt$base64DerivedKey
     */
    public static String hashPassword(String password) {
        if (password == null) return "";
        byte[] salt = new byte[SALT_BYTES];
        SECURE_RANDOM.nextBytes(salt);
        byte[] derived = derivePbkdf2(password.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS);
        return PBKDF2_PREFIX + PBKDF2_ITERATIONS + "$"
                + Base64.getEncoder().encodeToString(salt) + "$"
                + Base64.getEncoder().encodeToString(derived);
    }

    /**
     * Verifies a plaintext password against either PBKDF2WithHmacSHA256 or legacy SHA-256 hashes
     * using constant-time byte comparisons.
     */
    public static boolean verifyPassword(String plainPassword, String storedHash) {
        if (plainPassword == null || storedHash == null || storedHash.isBlank()) {
            return false;
        }

        if (storedHash.startsWith(PBKDF2_PREFIX)) {
            String[] parts = storedHash.split("\\$");
            if (parts.length != 4) return false;
            try {
                int iterations = Integer.parseInt(parts[1]);
                byte[] salt = Base64.getDecoder().decode(parts[2]);
                byte[] expected = Base64.getDecoder().decode(parts[3]);
                byte[] actual = derivePbkdf2(plainPassword.toCharArray(), salt, iterations, expected.length * 8);
                return MessageDigest.isEqual(actual, expected);
            } catch (Exception e) {
                return false;
            }
        }

        // Legacy SHA-256 fallback (for seamless migration of pre-existing seed rows)
        String sha = hashLegacySha256(plainPassword);
        return MessageDigest.isEqual(
                sha.getBytes(StandardCharsets.UTF_8),
                storedHash.toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }

    /**
     * Returns true if the stored hash uses legacy SHA-256 and should be upgraded to PBKDF2 on login.
     */
    public static boolean needsPasswordUpgrade(String storedHash) {
        return storedHash != null && !storedHash.startsWith(PBKDF2_PREFIX);
    }

    /**
     * Generates a cryptographically strong URL-safe CSRF token.
     */
    public static String generateCsrfToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * Constant-time CSRF token validation.
     */
    public static boolean isValidCsrfToken(String expected, String provided) {
        if (expected == null || expected.isBlank() || provided == null || provided.isBlank()) {
            return false;
        }
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                provided.getBytes(StandardCharsets.UTF_8)
        );
    }

    /**
     * Validates session CSRF token on mutating POST requests.
     */
    public static boolean validateRequestCsrf(jakarta.servlet.http.HttpServletRequest req) {
        jakarta.servlet.http.HttpSession session = req.getSession(false);
        if (session == null) return false;
        String expected = (String) session.getAttribute("csrfToken");
        if (expected == null || expected.isBlank()) return false;
        String provided = req.getParameter("csrfToken");
        if (provided == null || provided.isBlank()) {
            provided = req.getHeader("X-CSRF-Token");
        }
        return isValidCsrfToken(expected, provided);
    }

    private static byte[] derivePbkdf2(char[] password, byte[] salt, int iterations, int keyLengthBits) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, keyLengthBits);
            SecretKeyFactory skf = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM);
            return skf.generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new RuntimeException("PBKDF2WithHmacSHA256 not available", e);
        }
    }

    private static String hashLegacySha256(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encodedHash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : encodedHash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }
}
