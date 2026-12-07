package rulebookrenewed.rules;

import com.fs.starfarer.api.campaign.econ.MarketAPI;

import rulebookrenewed.RuleSpec;
import rulebookrenewed.RuleState;

/**
 * Stability of the player's colonies down (Restless Colonists) or up (Imperial Charter).
 * Restless Colonists' golden level (1.5.0): stability can never be above the rule's value (2).
 */
public final class ColonyStability extends MarketRule {

    @Override
    protected boolean playerMarkets() {
        return true;
    }

    @Override
    protected void modify(MarketAPI market, String id, float value, RuleSpec rule) {
        if (rule.hard && rule.isGolden(RuleState.level(rule))) {
            market.getStability().unmodify(id);
            float now = market.getStability().getModifiedValue();
            if (now > value) market.getStability().modifyFlat(id, value - now, rule.name);
            return;
        }
        if (!rule.hard && rule.isGolden(RuleState.level(rule))) {
            // Imperial Charter's golden level (1.7.0): stability is always the value.
            market.getStability().unmodify(id);
            market.getStability().modifyFlat(id, value - market.getStability().getModifiedValue(), rule.name);
            return;
        }
        market.getStability().modifyFlat(id, RuleEffect.playerSign(rule) * value, rule.name);
    }

    @Override
    protected void clear(MarketAPI market, String id) {
        market.getStability().unmodify(id);
    }
}