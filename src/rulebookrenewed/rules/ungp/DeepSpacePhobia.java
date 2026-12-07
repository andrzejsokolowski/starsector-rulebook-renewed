package rulebookrenewed.rules.ungp;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.fleet.MutableFleetStatsAPI;

import rulebookrenewed.RuleSpec;
import rulebookrenewed.rules.RuleEffect;
import rulebookrenewed.rules.Scale;

/**
 * In hyperspace the player's fleet is seen from farther away (hard, Deep Space Phobia) or from closer
 * (helpful, Pilgrim's Blessing). Checked every frame, so it starts and ends with the jump. One effect only
 * since 1.2.0 (before, the hard side also halved sensor range; cleared here for old saves). Adapted from
 * Deep Space Phobia in Unofficial New Game Plus by Originem.
 */
public final class DeepSpacePhobia implements RuleEffect {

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
        // Pilgrim's Blessing's golden level (1.5.0): while the transponder is off, in systems too.
        // Pilgrim's Blessing's golden level: since 1.7.0 undetectable in hyperspace (value 100); 1.5.0 to 1.6.0 had
        // "transponder off anywhere", which was Shadow Fleet level III.
        boolean covered = fleet.isInHyperspace();
        if (covered) {
            // Seen from farther away hurts the player: a helpful rule pushes the range down.
            Scale.by(stats.getDetectedRangeMod(), id, value, -RuleEffect.playerSign(rule), rule.name);
        } else {
            stats.getDetectedRangeMod().unmodify(id);
        }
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