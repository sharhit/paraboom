package com.paraboom;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Sohbet mesajindan gelen para miktarini ve gondereni cikarir. */
public final class MoneyParser {

    public record Payment(long amount, String sender) {}

    private final List<Pattern> patterns = new ArrayList<>();

    public MoneyParser(List<String> regexes) {
        for (String r : regexes) {
            try {
                patterns.add(Pattern.compile(r, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
            } catch (Exception e) {
                ParaBoomClient.LOG.error("[ParaBoom] Gecersiz kalip atlandi: {}", r, e);
            }
        }
    }

    public Payment parse(String rawText) {
        // Renk kodlarini (§a, §l ...) temizle
        String text = rawText.replaceAll("§.", "").trim();
        for (Pattern p : patterns) {
            Matcher m = p.matcher(text);
            if (!m.find()) continue;

            String amountStr;
            try {
                amountStr = m.group("amount");
            } catch (IllegalArgumentException e) {
                continue;
            }
            long amount = parseAmount(amountStr);
            if (amount <= 0) continue;

            String sender = null;
            try {
                sender = m.group("sender");
            } catch (IllegalArgumentException ignored) {
            }
            return new Payment(amount, sender);
        }
        return null;
    }

    /** "10,000,000", "10.000.000", "10M", "1.5B", "2,5m", "$1,500.50" gibi yazimlari sayiya cevirir. */
    public static long parseAmount(String s) {
        if (s == null) return -1;
        s = s.trim().toLowerCase(Locale.ROOT).replace(" ", "");
        if (s.isEmpty()) return -1;

        double multiplier = 1;
        char last = s.charAt(s.length() - 1);
        boolean hasSuffix = true;
        switch (last) {
            case 'k' -> multiplier = 1e3;
            case 'm' -> multiplier = 1e6;
            case 'b' -> multiplier = 1e9;
            case 't' -> multiplier = 1e12;
            default -> hasSuffix = false;
        }
        if (hasSuffix) s = s.substring(0, s.length() - 1);
        if (s.isEmpty()) return -1;

        String normalized;
        if (hasSuffix) {
            // 1.5m veya 1,5m -> ondalik ayirici
            normalized = s.replace(',', '.');
            int firstDot = normalized.indexOf('.');
            if (firstDot != normalized.lastIndexOf('.')) {
                normalized = normalized.replace(".", "");
            }
        } else {
            int lastSep = Math.max(s.lastIndexOf('.'), s.lastIndexOf(','));
            if (lastSep >= 0 && s.length() - lastSep - 1 <= 2) {
                // Son ayiricidan sonra 1-2 hane varsa kurus/sent kismidir
                String intPart = s.substring(0, lastSep).replace(".", "").replace(",", "");
                normalized = intPart + "." + s.substring(lastSep + 1);
            } else {
                normalized = s.replace(".", "").replace(",", "");
            }
        }

        try {
            return (long) Math.floor(Double.parseDouble(normalized) * multiplier);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
