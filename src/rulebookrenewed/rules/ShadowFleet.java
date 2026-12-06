package rulebookrenewed.rules;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.fleet.MutableFleetStatsAPI;

import rulebookrenewed.RuleSpec;

/**
 * Helpful challenge reward: while its transponder is off, the player's fleet is seen from closer. Checked
 * every frame, so it follows the transponder at once. One effect only since 1.2.0 (before, it was always on
 * and also raised sensor range; that sensor bonus is cleared here for old saves).
 */
public final class ShadowFleet implements RuleEffect {

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        advanceCampaign(rule, 0f, level, value);
    }

    @Override
    public void advanceCampaign(RuleSpec rule, float amount, int level, float value) {
        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        if (fleet == null) return;
        String id = RuleEffect.modId(rule);
        MutableFleetStatsAPI stats = fleet.getStats();
        stats.getSensorRangeMod().unmodify(id);
        if (fleet.isTransponderOn()) stats.getDetectedRangeMod().unmodify(id);
        else Scale.by(stats.getDetectedRangeMod(), id, value, -1f, rule.name);
    }

    @Override
    public void unapplyCampaign(RuleSpec rule) {
        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        if (fleet == null) return;
        String id = RuleEffect.modId(rule);
        fleet.getStats().getSensorRangeMod().unmodify(id);
        fleet.getStats().getDetectedRangeMod().unmodify(id);
    }
}