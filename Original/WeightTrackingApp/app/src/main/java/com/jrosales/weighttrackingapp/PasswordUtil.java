package com.jrosales.weighttrackingapp;

import java.security.MessageDigest;

/*
 * PasswordUtil
 *
 * This class is used to hash passwords.
 * Real passwords in the database are not stored.
 * They are converted into a secure SHA-256 hash.
 *
 * That way, even if someone sees the database,
 * they will not see the real password.
 */
public class PasswordUtil {

    /*
     * sha256()
     * Takes a normal password string and converts it into
     * a SHA-256 hashed string.
     */
    public static String sha256(String input) {
        try {
            // Create a MessageDigest object for SHA-256
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            // Convert the input string into bytes and hash it
            byte[] bytes = digest.digest(input.getBytes());

            // We need to convert the byte array into a readable hex string
            StringBuilder sb = new StringBuilder();

            for (byte b : bytes) {
                // Convert each byte to hex
                String hex = Integer.toHexString(0xff & b);

                // If the hex value is only 1 character, add a leading 0
                if (hex.length() == 1) {
                    sb.append('0');
                }

                sb.append(hex);
            }

            // Return the final hashed string
            return sb.toString();

        } catch (Exception e) {
            // If something goes wrong, return empty string
            return "";
        }
    }
}
