package com.yoderman.volumetest;

import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Locale;

/** What has happened lately, newest first, for the screen to show. */
final class Log {
    private static final ArrayDeque<String> LINES = new ArrayDeque<>();
    static Runnable onChange;

    static void add(String line) {
        LINES.addFirst(new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date()) + "  " + line);
        while (LINES.size() > 40) LINES.removeLast();
        if (onChange != null) onChange.run();
    }

    static String text() {
        return String.join("\n", LINES);
    }
}
