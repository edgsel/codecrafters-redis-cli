package redis.util;

import java.security.SecureRandom;

public class RandomStringGeneratorUtil {

    private RandomStringGeneratorUtil() {}

    private static final String CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private static final int STRING_LENGTH = 40;

    public static String generateRandomString() {
        SecureRandom secureRandom = new SecureRandom();
        StringBuilder sb = new StringBuilder(STRING_LENGTH);

        for (int i = 0; i < STRING_LENGTH; i++) {
            int randomIdx = secureRandom.nextInt(CHARACTERS.length());
            sb.append(CHARACTERS.charAt(randomIdx));
        }

        return sb.toString();
    }
}
