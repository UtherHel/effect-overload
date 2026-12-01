package dev.utherhel.effectoverload;

import java.nio.file.AccessDeniedException;
import java.nio.file.NoSuchFileException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Log messages for people: exceptions turned into a short reason, and warnings that are logged once per load. */
public final class LogText {
    private static final Set<String> warned = ConcurrentHashMap.newKeySet();

    private LogText() {
    }

    /**
     * A short, readable reason for {@code e}: without Java class names ("...Exception: "), Gson's "See https://..."
     * hint and line breaks; "an internal error" when there is no message at all.
     */
    public static String reason(Throwable e) {
        if (e instanceof NoSuchFileException) return "the file does not exist";
        if (e instanceof AccessDeniedException) return "access denied";
        if (e instanceof java.nio.charset.CharacterCodingException) return "it is not UTF-8 text";
        String message = null;
        for (Throwable t = e; t != null && message == null; t = t.getCause() == t ? null : t.getCause()) {
            String m = t.getMessage();
            if (m != null && !m.trim().isEmpty()) message = m;
        }
        if (message == null) return "an internal error";
        message = message.replaceAll("\\s*See https?://github\\.com/google/gson\\S*", "");
        message = message.replaceAll("(?:[a-zA-Z_$][\\w$]*\\.)+[A-Z][\\w$]*(?:Exception|Error): ", "");
        message = message.replaceAll("\\s*[\\r\\n]+\\s*", " ").trim();
        return message.isEmpty() ? "an internal error" : message;
    }

    /** The full stack trace of {@code e}, at debug level only (the warning before it already says what happened). */
    public static void debug(String what, Throwable e) {
        if (EffectOverload.LOGGER.isDebugEnabled()) EffectOverload.LOGGER.debug("Effect Overload: details of {}", what, e);
    }

    /** Logs a warning unless the same text was already logged since the last {@link #forgetWarnings()}. */
    public static void warnOnce(String message, Object... args) {
        StringBuilder key = new StringBuilder(message);
        for (Object a : args) key.append('\n').append(a);
        if (warned.add(key.toString())) EffectOverload.LOGGER.warn(message, args);
    }

    /** Lets every warning be logged again, e.g. when the settings are read again after /reload. */
    public static void forgetWarnings() {
        warned.clear();
    }
}
