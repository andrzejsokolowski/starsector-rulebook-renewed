package rulebookrenewed.rules;

import java.util.Map;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.util.Misc;

import rulebookrenewed.RuleSpec;

/**
 * Positive, only with Gambling Den: credits won in any of its games are raised by a percent. Gambling Den
 * (1.7.1 on) counts every credit it pays out as a prize in the save's persistent data ("gd_creditsWon");
 * this rule pays the percent of what that counter grew by since the last look, a few times a day. It reads
 * only that number, never Gambling Den's classes. Before 1.1.0 it paid a fixed sum per slot machine win.
 */
public final class GamblingWinnings implements RuleEffect {

    private static final String WON_KEY = "gd_creditsWon";
    private static final String SEEN_KEY = "rbr_gamblingCreditsSeen";
    /** Gambling Den 1.8.0 lets every game start and take no tokens while this is Boolean.TRUE (golden level, 1.7.0). */
    private static final String FREE_PLAY_KEY = "gd_freePlay";
    /** The pre-1.1.0 key (slot machine wins seen); dropped on the first look. */
    private static final String OLD_SEEN_KEY = "rbr_gamblingWinsSeen";

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        Map<String, Object> data = Global.getSector().getPersistentData();
        data.remove(OLD_SEEN_KEY);
        if (rule.isGolden(level)) data.put(FREE_PLAY_KEY, Boolean.TRUE);
        else data.remove(FREE_PLAY_KEY);
        Object stored = data.get(WON_KEY);
        long won = stored instanceof Number ? ((Number) stored).longValue() : 0L;
        Object seen = data.get(SEEN_KEY);
        data.put(SEEN_KEY, won);
        // The first look only sets the mark: credits won before the rule was on earn nothing.
        if (!(seen instanceof Number) || won <= ((Number) seen).longValue()) return;
        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        if (fleet == null) return;
        long amount = Math.round((won - ((Number) seen).longValue()) * value / 100.0);
        if (amount <= 0) return;
        fleet.getCargo().getCredits().add(amount);
        try {
            Global.getSector().getCampaignUI().addMessage(rule.name + ": " + Misc.getDGSCredits(amount) + " on top of your winnings.",
                    Misc.getPositiveHighlightColor());
        } catch (Throwable ignored) {
            // No campaign UI yet.
        }
    }

    @Override
    public void unapplyCampaign(RuleSpec rule) {
        Map<String, Object> data = Global.getSector().getPersistentData();
        data.remove(SEEN_KEY);
        data.remove(OLD_SEEN_KEY);
        data.remove(FREE_PLAY_KEY);
    }
}
