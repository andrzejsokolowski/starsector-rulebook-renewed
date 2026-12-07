package rulebookrenewed.rules.ungp;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.econ.Industry;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.campaign.econ.MutableCommodityQuantity;
import com.fs.starfarer.api.impl.campaign.ids.Commodities;

import rulebookrenewed.RuleSpec;
import rulebookrenewed.RuleState;
import rulebookrenewed.rules.MarketRule;

/**
 * Helpful: at the player's colonies, every industry and structure run by an Alpha Core produces more
 * of each commodity it supplies. Adapted from GLaDos in Unofficial New Game Plus by Originem.
 * Since 1.5.0 an Omega Core counts too when Omega Core Everywhere (which lets one run a building) is on.
 * Golden level (1.6.0): such an industry produces twice as much of each commodity instead (a multiplier
 * on the whole supply line, so other bonuses are doubled too).
 */
public final class Glados extends MarketRule {

    static final String OMEGA_MOD = "omega_core_everywhere";

    /** True for an Alpha Core, or an Omega Core while Omega Core Everywhere is on. */
    static boolean counts(Industry industry) {
        String core = industry.getAICoreId();
        if (Commodities.ALPHA_CORE.equals(core)) return true;
        return Commodities.OMEGA_CORE.equals(core) && Global.getSettings().getModManager().isModEnabled(OMEGA_MOD);
    }

    @Override
    protected boolean playerMarkets() {
        return true;
    }

    @Override
    protected void modify(MarketAPI market, String id, float value, RuleSpec rule) {
        boolean golden = rule.isGolden(RuleState.level(rule));
        for (Industry industry : market.getIndustries()) {
            boolean alpha = counts(industry);
            for (MutableCommodityQuantity supply : industry.getAllSupply()) {
                supply.getQuantity().unmodify(id);
                if (alpha && golden) supply.getQuantity().modifyMult(id, 2f, rule.name);
                else if (alpha) supply.getQuantity().modifyFlat(id, value, rule.name);
            }
        }
    }

    @Override
    protected void clear(MarketAPI market, String id) {
        for (Industry industry : market.getIndustries()) {
            for (MutableCommodityQuantity supply : industry.getAllSupply()) supply.getQuantity().unmodify(id);
        }
    }
}
