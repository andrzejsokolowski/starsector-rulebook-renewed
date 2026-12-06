package rulebookrenewed.rules;

import com.fs.starfarer.api.campaign.econ.MarketAPI;

import rulebookrenewed.RuleSpec;

/**
 * Positive, only with Colonial Hypergrowth: the player's ascended colonies (past size 10, marked by
 * that mod with $aar_ascended) gain a share more income (one effect since 1.2.0;
 * the stability is cleared from old saves).
 */
public final class AscendedStability extends MarketRule {

    private static final String ASCENDED = "$aar_ascended";

    @Override
    protected boolean playerMarkets() {
        return true;
    }

    @Override
    protected void modify(MarketAPI market, String id, float value, RuleSpec rule) {
        if (market.getMemoryWithoutUpdate().contains(ASCENDED)) {
            market.getStability().unmodify(id); // the +3 stability of versions before 1.2.0
            market.getIncomeMult().modifyPercent(id, value, rule.name);
        } else {
            clear(market, id);
        }
    }

    @Override
    protected void clear(MarketAPI market, String id) {
        market.getStability().unmodify(id);
        market.getIncomeMult().unmodify(id);
    }
}
