package rulebookrenewed.rules.ungp;

import com.fs.starfarer.api.campaign.econ.Industry;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.campaign.econ.MutableCommodityQuantity;
import com.fs.starfarer.api.impl.campaign.econ.impl.BaseIndustry;
import com.fs.starfarer.api.impl.campaign.ids.Commodities;

import rulebookrenewed.RuleSpec;
import rulebookrenewed.RuleState;
import rulebookrenewed.rules.MarketRule;

/**
 * Hard mirror of GLaDOS (1.5.0): AI cores running the player's industries work less. Level I: an Alpha
 * Core adds no production (BaseIndustry gives it SUPPLY_BONUS, 1, on each commodity; this takes it back on
 * the same commodities). Level II: also no Alpha or Beta Core cuts upkeep (BaseIndustry multiplies upkeep
 * by UPKEEP_MULT under the id "ind_core"; this divides it back). Gamma Cores only cut demand, which stays.
 * Omega Cores are left alone.
 */
public final class IdleCores extends MarketRule {

    @Override
    protected boolean playerMarkets() {
        return true;
    }

    @Override
    protected void modify(MarketAPI market, String id, float value, RuleSpec rule) {
        boolean upkeep = RuleState.level(rule) >= 2;
        for (Industry industry : market.getIndustries()) {
            String core = industry.getAICoreId();
            boolean alpha = Commodities.ALPHA_CORE.equals(core);
            for (MutableCommodityQuantity supply : allLines(industry)) {
                if (alpha) supply.getQuantity().modifyFlat(id, -BaseIndustry.SUPPLY_BONUS, rule.name);
                else supply.getQuantity().unmodify(id);
            }
            boolean cut = alpha || Commodities.BETA_CORE.equals(core);
            if (upkeep && cut && BaseIndustry.UPKEEP_MULT > 0f) {
                industry.getUpkeep().modifyMult(id, 1f / BaseIndustry.UPKEEP_MULT, rule.name);
            } else {
                industry.getUpkeep().unmodify(id);
            }
        }
    }

    @Override
    protected void clear(MarketAPI market, String id) {
        for (Industry industry : market.getIndustries()) {
            for (MutableCommodityQuantity supply : allLines(industry)) supply.getQuantity().unmodify(id);
            industry.getUpkeep().unmodify(id);
        }
    }

    /** Every supply line, also those at 0: getAllSupply skips them, which would leave a -1 behind. */
    private static Iterable<MutableCommodityQuantity> allLines(Industry industry) {
        if (industry instanceof BaseIndustry) return ((BaseIndustry) industry).getSupply().values();
        return industry.getAllSupply();
    }
}
