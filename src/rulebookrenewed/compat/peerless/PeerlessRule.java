package rulebookrenewed.compat.peerless;

import java.util.Map;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.util.Misc;

import peerlessrenewed.PeerlessData;
import rulebookrenewed.RuleSpec;
import rulebookrenewed.rules.RuleEffect;

/**
 * Helpful, only with Peerless Skills - Renewed: grants Peerless points (the rule's value), once per campaign.
 * The rule catalog leaves this row out when that mod is not enabled, so this class is never loaded without it.
 *
 * Since 1.7.0 the save keeps how many points were given (before, a Boolean that counts as one), and every refresh
 * pays what the current level still owes: raising the rule to its golden level (3 points) later gives the rest.
 */
public final class PeerlessRule implements RuleEffect {

    /** Sector persistent data: the points given in this campaign. */
    private static final String PAID_KEY = "rbr_peerlessRulePaid";

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        Map<String, Object> data = Global.getSector().getPersistentData();
        Object stored = data.get(PAID_KEY);
        int paid = stored instanceof Number ? ((Number) stored).intValue() : stored != null ? 1 : 0;
        int owed = Math.max(1, Math.round(value)) - paid;
        if (owed <= 0) return;
        data.put(PAID_KEY, paid + owed);
        PeerlessData.addPoints(owed);
        try {
            Global.getSector().getCampaignUI().addMessage("Gained " + owed + (owed == 1 ? " Peerless point" : " Peerless points"),
                    Misc.getHighlightColor());
        } catch (Throwable ignored) {
            // No campaign UI yet.
        }
    }
}
