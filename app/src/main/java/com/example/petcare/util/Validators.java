package com.example.petcare.util;

import com.example.petcare.R;

import java.util.regex.Pattern;

/**
 * Small validation helpers shared by the login and register screens.
 */
public final class Validators {

    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private Validators() {
    }

    public static boolean isValidEmail(String email) {
        return email != null && EMAIL.matcher(email.trim()).matches();
    }

    /**
     * @return 0 when the password is valid, otherwise the string resource id
     * of the error message to show under the password field.
     */
    public static int passwordError(char[] password) {
        if (password == null || password.length < 8) {
            return R.string.error_password_length;
        }
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (char c : password) {
            if (Character.isLetter(c)) {
                hasLetter = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            }
        }
        if (!hasLetter || !hasDigit) {
            return R.string.error_password_chars;
        }
        return 0;
    }
}
