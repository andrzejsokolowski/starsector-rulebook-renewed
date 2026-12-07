package rulebookrenewed.rules;

import java.util.Map;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignClockAPI;
import com.fs.starfarer.api.characters.MutableCharacterStatsAPI;

import rulebookrenewed.RuleSpec;

/**
 * Hard: every day a share of the player's bonus experience (the stored experience story points give) is
 * lost. Adapted from Same Old Story in Unofficial Rule Book by DemonX3 (MIT licence, see CREDITS.txt).
 */
public final class SameOldStory implements RuleEffect {

    /** Game timestamp of the last daily loss, kept in the save. */
    private static final String LAST_KEY = "rbr_sameOldStoryLast";

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        if (rule.isGolden(level)) {
            // Golden level (1.7.0, the author's alternative): no bonus experience at all, ever.
            Global.getSector().getPlayerStats().setBonusXp(0L);
            return;
        }
        Map<String, Object> data = Global.getSector().getPersistentData();
        CampaignClockAPI clock = Global.getSector().getClock();
        Object last = data.get(LAST_KEY);
        if (!(last instanceof Long)) {
            data.put(LAST_KEY, clock.getTimestamp()); // switched on now: the first loss comes in a day
            return;
        }
        long lastTime = (Long) last;
        float elapsed = clock.getElapsedDaysSince(lastTime);
        int days = (int) elapsed;
        if (days < 1) return;
        // Move the mark forward by whole days only, so the part of a day left over is not lost each time.
        long now = clock.getTimestamp();
        data.put(LAST_KEY, lastTime + (long) ((now - lastTime) * (days / elapsed)));
        MutableCharacterStatsAPI stats = Global.getSector().getPlayerStats();
        long bonus = stats.getBonusXp();
        if (bonus <= 0L) return;
        double keep = Math.pow(1.0 - value / 100.0, Math.min(days, 30));
        stats.setBonusXp((long) (bonus * keep));
    }

    @Override
    public void unapplyCampaign(RuleSpec rule) {
        if (RuleEffect.isOff(rule)) Global.getSector().getPersistentData().remove(LAST_KEY);
    }

    @Override
    public void advanceCampaign(RuleSpec rule, float amount, int level, float value) {
        if (!rule.isGolden(level)) return;
        MutableCharacterStatsAPI stats = Global.getSector().getPlayerStats();
        if (stats != null && stats.getBonusXp() > 0L) stats.setBonusXp(0L);
    }
}
