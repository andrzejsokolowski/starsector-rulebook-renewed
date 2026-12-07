package rulebookrenewed.rules;

import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.util.Misc;

import rulebookrenewed.RuleSpec;
import rulebookrenewed.RuleState;

/**
 * Positive, only with Colonial Hypergrowth: the player's ascended colonies (past size 10, marked by that mod
 * with $aar_ascended) gain a share more income.
 * Golden level (1.5.0): the same income, and a colony of the player's that reaches size 10 becomes size 15 at once. The size
 * change is the one Colonial Hypergrowth's Ascension.setSize makes (vanilla calls only, so this class needs
 * none of that mod's classes); its population_11..15 conditions exist whenever the rule does, since the rule
 * requires that mod. Its own script then keeps the colony's stage, if an Omega core governs it.
 */
public final class AscendedStability extends MarketRule {

    private static final String ASCENDED = "$aar_ascended";
    private static final int FROM = 10, TO = 15;

    @Override
    protected boolean playerMarkets() {
        return true;
    }

    @Override
    protected void modify(MarketAPI market, String id, float value, RuleSpec rule) {
        if (rule.isGolden(RuleState.level(rule)) && market.getSize() == FROM) grow(market);
        if (market.getMemoryWithoutUpdate().contains(ASCENDED)) {
            market.getStability().unmodify(id); // the +3 stability of versions before 1.2.0
            market.getIncomeMult().modifyPercent(id, value, rule.name);
        } else {
            clear(market, id);
        }
    }

    private static void grow(MarketAPI market) {
        for (int i = 0; i <= TO; i++) market.removeCondition("population_" + i);
        market.addCondition("population_" + TO);
        market.setSize(TO);
        market.getPopulation().setWeight(Misc.getImmigrationPlugin(market).getWeightForMarketSize(TO));
        market.getPopulation().normalize();
        market.reapplyConditions();
        market.reapplyIndustries();
    }

    @Override
    protected void clear(MarketAPI market, String id) {
        market.getStability().unmodify(id);
        market.getIncomeMult().unmodify(id);
    }
}