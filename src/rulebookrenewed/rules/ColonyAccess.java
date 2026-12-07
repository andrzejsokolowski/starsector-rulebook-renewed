package rulebookrenewed.rules;

import com.fs.starfarer.api.campaign.econ.MarketAPI;

import rulebookrenewed.RuleSpec;
import rulebookrenewed.RuleState;

/**
 * Accessibility of the player's colonies down (Remote Colonies) or up (Busy Lanes), in points.
 * Remote Colonies' golden level (1.5.0): accessibility can never be above the rule's value (20%).
 */
public final class ColonyAccess extends MarketRule {

    @Override
    protected boolean playerMarkets() {
        return true;
    }

    @Override
    protected void modify(MarketAPI market, String id, float value, RuleSpec rule) {
        if (rule.hard && rule.isGolden(RuleState.level(rule))) {
            market.getAccessibilityMod().unmodify(id);
            float now = market.getAccessibilityMod().computeEffective(0f);
            float cap = value / 100f;
            if (now > cap) market.getAccessibilityMod().modifyFlat(id, cap - now, rule.name);
            return;
        }
        if (!rule.hard && rule.isGolden(RuleState.level(rule))) {
            // Busy Lanes' golden level (1.7.0, the author's alternative): never below the value (100%).
            market.getAccessibilityMod().unmodify(id);
            float now = market.getAccessibilityMod().computeEffective(0f);
            float floor = value / 100f;
            if (now < floor) market.getAccessibilityMod().modifyFlat(id, floor - now, rule.name);
            return;
        }
        market.getAccessibilityMod().modifyFlat(id, RuleEffect.playerSign(rule) * value / 100f, rule.name);
    }

    @Override
    protected void clear(MarketAPI market, String id) {
        market.getAccessibilityMod().unmodify(id);
    }
}