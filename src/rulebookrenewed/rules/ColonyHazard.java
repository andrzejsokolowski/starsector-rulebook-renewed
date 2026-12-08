package rulebookrenewed.rules;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.econ.MarketAPI;

import rulebookrenewed.RuleSpec;

/**
 * Hazard rating of the player's colonies up (Harsh Worlds) or down (Gentle Worlds), in hazard points.
 * Gentle Worlds' golden level (1.5.0) holds every colony's hazard at the rule's value (25%), whatever its
 * conditions say.
 */
public final class ColonyHazard implements RuleEffect {

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        String id = RuleEffect.modId(rule);
        boolean fixed = rule.isGolden(level) && !rule.hard;
        // Harsh Worlds' golden level (1.7.0, the author's alternative): at least the value, more if the planet has it.
        boolean floor = rule.isGolden(level) && rule.hard;
        float flat = -RuleEffect.playerSign(rule) * value / 100f;
        for (MarketAPI market : Global.getSector().getEconomy().getMarketsCopy()) {
            if (!market.isPlayerOwned()) {
                market.getHazard().unmodifyFlat(id);
                continue;
            }
            if (fixed) {
                market.getHazard().unmodifyFlat(id);
                flat = value / 100f - market.getHazardValue();
            } else if (floor) {
                // Since 1.8.0 level III's rise too, then at least the value (the same pattern as Busy Lanes).
                market.getHazard().unmodifyFlat(id);
                float now = market.getHazardValue();
                flat = Math.max(now + rule.value(rule.levels) / 100f, value / 100f) - now;
            }
            market.getHazard().modifyFlat(id, flat, rule.name);
        }
    }

    @Override
    public void unapplyCampaign(RuleSpec rule) {
        String id = RuleEffect.modId(rule);
        for (MarketAPI market : Global.getSector().getEconomy().getMarketsCopy()) {
            market.getHazard().unmodifyFlat(id);
        }
    }
}
