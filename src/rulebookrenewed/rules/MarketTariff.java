package rulebookrenewed.rules;

import com.fs.starfarer.api.campaign.econ.MarketAPI;

import rulebookrenewed.RuleSpec;
import rulebookrenewed.RuleState;

/**
 * Tariffs at markets that are not the player's are higher (hard) or lower (helpful) by a percent of their own value.
 *
 * Price Gouging's golden level (1.7.0, the author's alternative): tariffs are always the value (75%): a multiplier
 * from whatever the market's tariff is without this rule up to it. A market with no tariff at all stays at none.
 */
public final class MarketTariff extends MarketRule {

    @Override
    protected boolean playerMarkets() {
        return false;
    }

    @Override
    protected void modify(MarketAPI market, String id, float value, RuleSpec rule) {
        if (rule.hard && rule.isGolden(RuleState.level(rule))) {
            market.getTariff().unmodify(id);
            float now = market.getTariff().getModifiedValue();
            if (now > 0f) market.getTariff().modifyMult(id, value / 100f / now, rule.name);
            return;
        }
        float mult = RuleEffect.playerSign(rule) > 0 ? 1f - Math.min(value, 100f) / 100f : 1f + value / 100f;
        market.getTariff().modifyMult(id, mult, rule.name);
    }

    @Override
    protected void clear(MarketAPI market, String id) {
        market.getTariff().unmodify(id);
    }
}
