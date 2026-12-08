package rulebookrenewed;

import org.apache.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONObject;

import com.fs.starfarer.api.Global;

import achievementsrenewed.api.AchievementSpec;
import achievementsrenewed.api.Achievements;

/**
 * What the player has unlocked: achievements of Achievements - Renewed, which keeps them across saves.
 * Since 0.11.0 that mod also holds and checks the achievements that used to be Rule Book feats (ids
 * rbr_<feat id>); finished challenges stay here (rbr_challenge_<id>). Before 0.7.0 feats were kept in this
 * mod's own file in saves/common; that file is carried over once.
 */
public final class Unlocks {

    private static final Logger LOG = Global.getLogger(Unlocks.class);
    private static final String OLD_FILE = "rulebook_renewed_unlocks.json";

    private Unlocks() {}

    /**
     * How the picker names the achievement that opens a rule: the first sentence of its how-to, which is
     * the condition ("Finish the mission At The Gates."), without the walkthrough after it (1.2.0), else
     * its name.
     */
    public static String label(String achievementId) {
        AchievementSpec spec = Achievements.get(achievementId);
        if (spec == null) return achievementId;
        return spec.howTo.isEmpty() ? spec.name : firstSentence(spec.howTo);
    }

    static String firstSentence(String text) {
        int end = text.indexOf(". ");
        return end < 0 ? text.trim() : text.substring(0, end + 1).trim();
    }

    /**
     * Whether the player may pick this rule. Rules already active stay usable regardless. Cheat mode's
     * "Unlock all rules" opens every rule in this save without completing any achievement.
     */
    public static boolean isUnlocked(RuleSpec rule) {
        String id = rule.achievementId();
        if (id == null) return true;
        return RuleState.everythingUnlocked() || Achievements.isDone(id);
    }

    /**
     * Whether the rule's golden level can be picked: earned through its achievement or challenge, or opened
     * by cheat mode's "Unlock all rules". False for a rule without one.
     */
    public static boolean isGoldenUnlocked(RuleSpec rule) {
        return rule.hasGolden() && (RuleState.everythingUnlocked() || isGoldenEarned(rule));
    }

    /** How the picker names what an unlock column asks for: "the challenge X" or the achievement's condition. */
    public static String sourceOf(String unlock) {
        if (unlock == null || unlock.isEmpty()) return null;
        if (unlock.startsWith("challenge:")) {
            String id = unlock.substring(10);
            for (ChallengeSpec spec : Challenges.all()) if (spec.id.equals(id)) return "the challenge " + spec.name;
            return "a challenge";
        }
        if (unlock.startsWith("achievement:")) return label(unlock.substring(12));
        return null;
    }

    public static boolean isGoldenEarned(RuleSpec rule) {
        if (!rule.hasGolden()) return false;
        String unlock = goldenUnlockInUse(rule);
        // No option Achievements - Renewed has (its mod is not installed, or an older copy): the golden level opens
        // with the rule's own unlock (author, 2026-12-07: "If it's not available, unlock by default, or leave the
        // default unlock criteria").
        if (unlock == null) return isEarned(rule);
        String id = RuleSpec.achievementOf(unlock);
        return id != null && Achievements.isDone(id);
    }

    /**
     * What opens the golden level now. goldenUnlock lists options with `|` between them (1.8.0, author, 2026-12-08:
     * "spread out the conditions a lot. Especially around the modiverse [...] defaulting to (maybe even repeat) unlock
     * conditions"): usually another mod's quest first and a base-game achievement after it. The first challenge, or
     * the first achievement Achievements - Renewed has (rows about a missing mod are left out of it), counts; null
     * when there is none.
     */
    static String goldenUnlockInUse(RuleSpec rule) {
        for (String option : rule.goldenUnlock.split("\\|")) {
            String unlock = option.trim();
            if (unlock.startsWith("challenge:")) return unlock;
            if (unlock.startsWith("achievement:") && Achievements.get(unlock.substring(12)) != null) return unlock;
        }
        return null;
    }

    /** How the picker names what opens the golden level: the option in use, or the rule's own unlock when there is none. */
    public static String goldenSource(RuleSpec rule) {
        String unlock = goldenUnlockInUse(rule);
        if (unlock != null) return sourceOf(unlock);
        String own = sourceOf(rule.unlock);
        return own == null ? "nothing more: it opens with the rule" : own;
    }

    /** isUnlocked without the cheat: what the player has really earned. */
    public static boolean isEarned(RuleSpec rule) {
        String id = rule.achievementId();
        return id == null || Achievements.isDone(id);
    }

    /** Carries feats from the pre-0.7.0 file over to Achievements - Renewed, then removes the file. */
    public static void migrate() {
        try {
            if (!Global.getSettings().fileExistsInCommon(OLD_FILE)) return;
            String text = Global.getSettings().readTextFileFromCommon(OLD_FILE);
            JSONArray list = text == null || text.trim().isEmpty() ? null : new JSONObject(text).optJSONArray("feats");
            for (int i = 0; list != null && i < list.length(); i++) {
                String id = list.optString(i, "").trim();
                if (id.isEmpty() || id.equals("null")) continue;
                if (id.equals("level15")) Achievements.complete("acr_level15"); // now the base mod's achievement
                else Achievements.complete("rbr_" + id);
            }
            Global.getSettings().deleteTextFileFromCommon(OLD_FILE);
        } catch (Exception e) {
            LOG.error("Rule Book: could not carry over " + OLD_FILE, e);
        }
    }
}
