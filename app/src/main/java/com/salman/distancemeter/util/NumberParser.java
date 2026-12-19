package com.salman.distancemeter.util;

public final class NumberParser {

    private NumberParser() {
    }

    /**
     * Parses a decimal number typed by the user. Accepts Arabic-Indic digits and
     * both "." and "," as decimal separators. Returns NaN when the text is not a number.
     */
    public static double parse(CharSequence text) {
        if (text == null) {
            return Double.NaN;
        }
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= '\u0660' && c <= '\u0669') {
                sb.append((char) ('0' + (c - '\u0660')));
            } else if (c >= '\u06F0' && c <= '\u06F9') {
                sb.append((char) ('0' + (c - '\u06F0')));
            } else if (c == ',' || c == '\u066B' || c == '\u066C') {
                sb.append('.');
            } else if (c == '\u2212') {
                sb.append('-');
            } else if (!Character.isWhitespace(c)) {
                sb.append(c);
            }
        }
        String s = sb.toString();
        if (s.isEmpty() || s.equals("-") || s.equals(".") || s.equals("-.")) {
            return Double.NaN;
        }
        try {
            double v = Double.parseDouble(s);
            if (Double.isInfinite(v)) {
                return Double.NaN;
            }
            return v;
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }
}
