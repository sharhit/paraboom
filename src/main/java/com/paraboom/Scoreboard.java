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

    /**
     * Skor tablosundaki para miktari; bulunamazsa -1.
     * Once kaliplari dener (ayar dosyasindan degistirilebilir).
     */
    public static long balance(List<Pattern> patterns) {
        for (String line : lines()) {
            for (Pattern p : patterns) {
                Matcher m = p.matcher(line);
                if (m.find()) {
                    long v = MoneyParser.parseAmount(m.group("amount"));
                    if (v >= 0) return v;
                }
            }
        }
        return -1;
    }
}
