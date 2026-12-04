package com.paraboom;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Sagdaki skor tablosunu (sidebar) okur ve oradaki para miktarini bulur. */
public final class Scoreboard {

    private Scoreboard() {}

    /** Sidebar'daki tum satirlar (renk kodsuz duz metin). */
    public static List<String> lines() {
        List<String> out = new ArrayList<>();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return out;

        net.minecraft.world.scores.Scoreboard sb = mc.level.getScoreboard();
        Objective obj = sb.getDisplayObjective(DisplaySlot.SIDEBAR);
        if (obj == null) return out;

        for (PlayerScoreEntry e : sb.listPlayerScores(obj)) {
            if (e.owner().startsWith("#")) continue;
            Component text;
            if (e.display() != null) {
                text = e.display();
            } else {
                PlayerTeam team = sb.getPlayersTeam(e.owner());
                text = PlayerTeam.formatNameForTeam(team, e.ownerName());
            }
            out.add(text.getString().replaceAll("§.", "").trim());
        }
        return out;
    }

    /** value = okunan para, step = gosterimin hassasiyeti ("45K" -> 1000, "1.23M" -> 10000, "12,345" -> 1) */
    public record Reading(long value, long step) {}

    /** Skor tablosundaki para miktari; bulunamazsa null. */
    public static Reading balance(List<Pattern> patterns) {
        for (String line : lines()) {
            for (Pattern p : patterns) {
                Matcher m = p.matcher(line);
                if (m.find()) {
                    String raw = m.group("amount");
                    long v = MoneyParser.parseAmount(raw);
                    if (v >= 0) return new Reading(v, step(raw));
                }
            }
        }
        return null;
    }

    static long step(String raw) {
        String s = raw.trim().toLowerCase(java.util.Locale.ROOT).replace(" ", "");
        if (s.isEmpty()) return 1;
        double mult;
        switch (s.charAt(s.length() - 1)) {
            case 'k' -> mult = 1e3;
            case 'm' -> mult = 1e6;
            case 'b' -> mult = 1e9;
            case 't' -> mult = 1e12;
            default -> { return 1; }
        }
        s = s.substring(0, s.length() - 1);
        int sep = Math.max(s.lastIndexOf('.'), s.lastIndexOf(','));
        int decimals = sep < 0 ? 0 : s.length() - sep - 1;
        return Math.max(1L, (long) (mult / Math.pow(10, decimals)));
    }
}
