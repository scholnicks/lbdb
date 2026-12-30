package net.scholnick.lbdb.util;

import org.apache.commons.text.similarity.LevenshteinDistance;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Stream;

/**
 * NullSafe provides utility methods for null-safe operations.
 */
public final class NullSafe {
    /** Checks if a string is null or empty (after trimming). */
    public static boolean isEmpty(String s) {
        if (s == null) return true;
        return s.trim().isEmpty();
    }

    /** Checks if a collection is null or empty. */
    public static boolean isEmpty(Collection<?> c) {
        return c == null || c.isEmpty();
    }

    /** Checks if an array is null or empty. */
    public static <T> boolean isEmpty(T[] array) {
        return array == null || array.length == 0;
    }

    /** Checks if a byte array is null or empty. */
    public static boolean isEmpty(byte[] array) {
        return array == null || array.length == 0;
    }

    /** Returns a stream from a collection, or an empty stream if the collection is null or empty. */
    public static <T> Stream<T> stream(Collection<T> c) {
        return isEmpty(c) ? Stream.empty() : c.stream();
    }

    /** Returns an empty list if the collection is null or empty, otherwise returns a new list with the collection's elements. */
    public static <T>List<T> nvl(List<T> c) {
        return isEmpty(c) ? List.of() : c;
    }

    /** Trims a string, returning an empty string if null. */
    public static String trim(String s) {
        return s == null ? "" : s.trim();
    }

    /** Compares two comparable objects, handling nulls safely. */
    public static <T extends Comparable<? super T>> int compare(T o1, T o2) {
        if (o1 == null && o2 == null) return 0;
        if (o1 != null && o2 == null) return 1;
        if (o1 == null) return -1;
        return o1.compareTo(o2);
    }

    /** Checks if two strings are "close" to each other, ignoring case and whitespace. */
    public static boolean isClose(String s1, String s2) {
        if (s1 == null || s2 == null) return false;

        return LevenshteinDistance.getDefaultInstance().apply(
            s1.replaceAll("\\s*","").trim().toLowerCase(),
            s2.replaceAll("\\s*","").trim().toLowerCase()
        ) < 2;
    }

    /** Retrieves a password from the system's password manager using the 'pass' command. */
    public static String getPassword(String entry) {
        try {
            Process process = new ProcessBuilder("/opt/homebrew/bin/pass", entry)
                .redirectError(ProcessBuilder.Redirect.INHERIT)
                .start();

            String password;
            try (var reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                password = reader.readLine();
            }

            int exitCode = process.waitFor();
            if (exitCode != 0) {
                throw new IOException("pass failed with exit code: " + exitCode);
            }

            if (password == null || password.isEmpty()) {
                throw new IOException("No password returned for: " + entry);
            }

            return password;
        }
        catch (IOException | InterruptedException e) {
            throw new ApplicationException(e);
        }
    }

    private NullSafe() {}
}
