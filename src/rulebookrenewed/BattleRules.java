package rulebookrenewed;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.fs.starfarer.api.GameState;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;

/**
 * Combat rules for one battle, set by another mod (2.2.0; Gladiator Society - Renewed's arena challenges and
 * boss replays). The contract is sector memory {@code $rbr_battleRules}, a string
 * {@code "<mode>;<rule id>=<level>;..."}:
 * <ul>
 * <li>{@code replace}: every Combat rule the campaign has on is off for the battle; only the listed ones count.</li>
 * <li>{@code add}: the listed ones go on top of the campaign's (levels add up), and a listed rule switches its
 * mirror or conflicting rules off for the battle.</li>
 * </ul>
 * Only rules of the Combat section are touched: Economy and Exploration rules and their lasting effects never
 * change, and the campaign's picks ({@link RuleState}) are never written. Levels go up to the rule's golden level
 * whether or not the player has unlocked it. The list counts only while the player is in a battle (an
 * encounter or combat), so a key left behind by a crash or an uninstalled mod does nothing. Never rename the key
 * or change the format: other mods write it by name, with no code link.
 */
public final class BattleRules {

    public static final String KEY = "$rbr_battleRules";
    public static final String REPLACE = "replace";
    public static final String ADD = "add";
    private static final String COMBAT = "Combat";

    private static final Logger LOG = Global.getLogger(BattleRules.class);

    private static String parsedFrom;
    private static String mode = ADD;
    private static Map<String, Integer> set = Collections.emptyMap();
    /** Player ships got battle-level buffs: put the campaign's back when the battle ends. */
    private static boolean playerChanged;
    /** While the campaign's levels go back on (rules that read their own level, like Flagship, see the campaign's). */
    private static boolean restoring;

    private BattleRules() {}

    /** Whether a battle-only list is in force now. */
    public static boolean active() {
        if (Global.getSector() == null) return false;
        Object raw = Global.getSector().getMemoryWithoutUpdate().get(KEY);
        if (!(raw instanceof String) || ((String) raw).trim().isEmpty()) return false;
        CampaignFleetAPI player = Global.getSector().getPlayerFleet();
        boolean inBattle = Global.getCurrentState() == GameState.COMBAT || (player != null && player.getBattle() != null);
        if (!inBattle) return false;
        parse((String) raw);
        return true;
    }

    private static void parse(String raw) {
        if (raw.equals(parsedFrom)) return;
        parsedFrom = raw;
        Map<String, Integer> out = new LinkedHashMap<>();
        String newMode = ADD;
        String[] parts = raw.split(";");
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i].trim();
            if (part.isEmpty()) continue;
            if (i == 0 && !part.contains("=")) {
                newMode = REPLACE.equalsIgnoreCase(part) ? REPLACE : ADD;
                continue;
            }
            int eq = part.indexOf('=');
            if (eq <= 0) continue;
            try {
                out.put(part.substring(0, eq).trim(), Integer.parseInt(part.substring(eq + 1).trim()));
            } catch (NumberFormatException e) {
                LOG.warn("Rule Book: battle rule list has a bad level: " + part);
            }
        }
        mode = newMode;
        set = out;
    }

    /** The level a rule has in the battle now: the campaign's, changed by the battle-only list for Combat rules. */
    public static int level(RuleSpec rule) {
        int campaign = RuleState.level(rule);
        if (restoring || !COMBAT.equals(rule.section) || !active()) return campaign;
        Integer listed = set.get(rule.id);
        if (REPLACE.equals(mode)) return listed == null ? 0 : clamp(rule, listed);
        // add: up to the top normal level, never into a golden level the campaign does not already have.
        if (listed != null) return Math.max(campaign, Math.min(rule.levels, campaign + Math.max(0, listed)));
        for (String id : set.keySet()) {
            RuleSpec other = RuleCatalog.get(id);
            if (other != null && set.get(id) > 0 && RuleManager.excludes(rule, other)) return 0;
        }
        return campaign;
    }

    private static int clamp(RuleSpec rule, int level) {
        return Math.max(0, Math.min(rule.topLevel(), level));
    }

    /** Puts the battle's levels of the player-ship rules on these ships before they are built. */
    public static void preparePlayer(List<FleetMemberAPI> members) {
        if (members == null || members.isEmpty() || !active()) return;
        for (RuleSpec rule : RuleCatalog.all()) {
            if (!COMBAT.equals(rule.section) || !rule.effect.changesPlayerMembers()) continue;
            int battle = level(rule);
            if (battle == RuleState.level(rule) && !REPLACE.equals(mode) && !set.containsKey(rule.id)) continue;
            try {
                rule.effect.applyToMembersForBattle(rule, members, battle, rule.value(battle));
                playerChanged = true;
            } catch (Throwable t) {
                LOG.error("Rule Book: rule " + rule.id + " failed on a ship for a battle", t);
            }
        }
        for (FleetMemberAPI m : members) {
            try {
                m.updateStats();
            } catch (Throwable ignored) {
            }
        }
    }

    /** After a battle with a battle-only list: the player's ships get the campaign's levels back. */
    public static void restorePlayer() {
        if (!playerChanged || Global.getSector() == null) return;
        playerChanged = false;
        restoring = true;
        try {
            for (RuleSpec rule : RuleCatalog.all()) {
                if (!COMBAT.equals(rule.section) || !rule.effect.changesPlayerMembers()) continue;
                int level = RuleState.level(rule);
                try {
                    if (level > 0) rule.effect.applyCampaign(rule, level, rule.value(level));
                    else rule.effect.unapplyCampaign(rule);
                } catch (Throwable t) {
                    LOG.error("Rule Book: rule " + rule.id + " failed to come back after a battle", t);
                }
            }
        } finally {
            restoring = false;
        }
    }
}
