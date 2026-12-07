package rulebookrenewed.rules;

import java.util.Map;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;

import rulebookrenewed.RuleSpec;

/**
 * Positive, only with Omega Core Everywhere: puts Omega cores in the player's hold, once per campaign.
 * The save keeps how many were given (before 1.7.0 a Boolean, which counts as one), so raising the rule to its
 * golden level (3 cores) later gives only the rest.
 */
public final class OmegaShard implements RuleEffect {

    private static final String DONE_KEY = "rbr_omegaShardGiven";

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        Map<String, Object> data = Global.getSector().getPersistentData();
        Object stored = data.get(DONE_KEY);
        int given = stored instanceof Number ? ((Number) stored).intValue() : stored != null ? 1 : 0;
        int owed = Math.max(1, Math.round(value)) - given;
        if (owed <= 0) return;
        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        if (fleet == null) return;
        fleet.getCargo().addCommodity("omega_core", owed);
        data.put(DONE_KEY, given + owed);
        try {
            Global.getSector().getCampaignUI().addMessage("Omega Shard: " + (owed == 1 ? "an Omega core was" : owed + " Omega cores were")
                    + " added to your cargo.");
        } catch (Throwable ignored) {
            // No campaign UI yet.
        }
    }
}
