package rulebookrenewed.rules;

import java.util.HashSet;
import java.util.Set;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignClockAPI;
import com.fs.starfarer.api.campaign.econ.MarketAPI;

import rulebookrenewed.RuleSpec;

/**
 * A rule that changes markets: either the player's own colonies or every market that is not the player's.
 *
 * On load and when its level changes, every market is visited: the rule's group is changed, every other market
 * cleared. After that (2.3.1) the upkeep only changes the group and clears the markets that left it since the
 * last pass (a market that changed hands, or stopped being hostile), so it never walks the buildings of the
 * ~230 markets the rule does not touch. The player's colonies are kept up every few hours (new buildings, AI
 * cores); a rule on other markets once a day.
 */
public abstract class MarketRule implements RuleEffect {

    private static final float OTHER_MARKETS_UPKEEP_DAYS = 1f;

    /** Ids of the markets this rule changed on its last pass. One effect instance per rule. */
    private final Set<String> applied = new HashSet<>();
    private boolean passed;
    private long lastPass;

    /** True for the player's colonies, false for every other market. */
    protected abstract boolean playerMarkets();

    protected abstract void modify(MarketAPI market, String id, float value, RuleSpec rule);

    protected abstract void clear(MarketAPI market, String id);

    /** Whether the rule changes this market now. By default the player's colonies, or every other market. */
    protected boolean inGroup(MarketAPI market, RuleSpec rule) {
        return market.isPlayerOwned() == playerMarkets();
    }

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        String id = RuleEffect.modId(rule);
        applied.clear();
        for (MarketAPI market : Global.getSector().getEconomy().getMarketsCopy()) {
            if (inGroup(market, rule)) {
                modify(market, id, value, rule);
                applied.add(market.getId());
            } else {
                clear(market, id);
            }
        }
        markPass();
    }

    @Override
    public void upkeepCampaign(RuleSpec rule, int level, float value) {
        if (!passed) {
            applyCampaign(rule, level, value);
            return;
        }
        if (!playerMarkets() && Global.getSector().getClock().getElapsedDaysSince(lastPass) < OTHER_MARKETS_UPKEEP_DAYS) return;
        String id = RuleEffect.modId(rule);
        Set<String> before = new HashSet<>(applied);
        applied.clear();
        for (MarketAPI market : Global.getSector().getEconomy().getMarketsCopy()) {
            if (inGroup(market, rule)) {
                modify(market, id, value, rule);
                applied.add(market.getId());
            } else if (before.contains(market.getId())) {
                clear(market, id);
            }
        }
        markPass();
    }

    @Override
    public void unapplyCampaign(RuleSpec rule) {
        String id = RuleEffect.modId(rule);
        for (MarketAPI market : Global.getSector().getEconomy().getMarketsCopy()) clear(market, id);
        applied.clear();
        passed = false;
    }

    private void markPass() {
        CampaignClockAPI clock = Global.getSector().getClock();
        lastPass = clock.getTimestamp();
        passed = true;
    }
}
