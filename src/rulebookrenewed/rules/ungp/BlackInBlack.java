package rulebookrenewed.rules.ungp;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.PlayerMarketTransaction;
import com.fs.starfarer.api.campaign.SubmarketPlugin;
import com.fs.starfarer.api.campaign.listeners.ColonyInteractionListener;
import com.fs.starfarer.api.campaign.listeners.ListenerManagerAPI;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.campaign.econ.SubmarketAPI;
import com.fs.starfarer.api.impl.campaign.ids.MemFlags;
import com.fs.starfarer.api.impl.campaign.shared.SharedData;
import com.fs.starfarer.api.util.Misc;

import rulebookrenewed.RuleCatalog;
import rulebookrenewed.RuleSpec;
import rulebookrenewed.RuleState;
import rulebookrenewed.rules.RuleEffect;

/**
 * Helpful: black market trade leaves no suspicion. For every market in the star system the player's
 * fleet is in, the record of what the player traded on its black market (and on submarkets of a faction
 * hostile to the market's owner) is set back to zero, and so is the market's extra suspicion. Done once
 * a second and on every rule refresh. Adapted from Black in Black in Unofficial New Game Plus by
 * Originem (which did this for every market in the Sector on each economy step).
 *
 * Since 1.7.0 the rule is called Crime Lord. Its golden level (the author's alternative: "And buying things
 * from black markets is 50% cheaper") pays back the value's share of what each black market purchase cost,
 * right after it (the game has no black market price to change: its tariff there is 0).
 */
public final class BlackInBlack implements RuleEffect {

    private float sinceCheck;

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        clearSuspicion();
        ListenerManagerAPI listeners = Global.getSector().getListenerManager();
        boolean has = listeners.hasListenerOfClass(Refund.class);
        if (rule.isGolden(level) && !has) listeners.addListener(new Refund(rule.id), true);
        else if (!rule.isGolden(level) && has) listeners.removeListenerOfClass(Refund.class);
    }

    @Override
    public void unapplyCampaign(RuleSpec rule) {
        Global.getSector().getListenerManager().removeListenerOfClass(Refund.class);
    }

    @Override
    public void advanceCampaign(RuleSpec rule, float amount, int level, float value) {
        sinceCheck += amount;
        if (sinceCheck < 1f) return;
        sinceCheck = 0f;
        clearSuspicion();
    }

    private static void clearSuspicion() {
        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        if (fleet == null || fleet.getContainingLocation() == null) return;
        for (MarketAPI market : Misc.getMarketsInLocation(fleet.getContainingLocation())) {
            for (SubmarketAPI submarket : market.getSubmarketsCopy()) {
                SubmarketPlugin plugin = submarket.getPlugin();
                if (plugin == null || !plugin.isParticipatesInEconomy()) continue;
                boolean shady = plugin.isBlackMarket()
                        || (submarket.getFaction() != null && submarket.getFaction().isHostileTo(market.getFaction()));
                if (shady) SharedData.getData().getPlayerActivityTracker().getPlayerTradeData(submarket).setTotalPlayerTradeValue(0f);
            }
            market.getMemoryWithoutUpdate().set(MemFlags.MARKET_EXTRA_SUSPICION, 0f);
        }
    }

    /** Pays back part of every black market purchase while the rule is at its golden level. */
    private static final class Refund implements ColonyInteractionListener {
        private final String ruleId;

        Refund(String ruleId) {
            this.ruleId = ruleId;
        }

        @Override
        public void reportPlayerMarketTransaction(PlayerMarketTransaction transaction) {
            RuleSpec rule = RuleCatalog.get(ruleId);
            int level = rule == null ? 0 : RuleState.level(rule);
            if (level <= 0 || !rule.isGolden(level) || transaction == null) return;
            SubmarketAPI submarket = transaction.getSubmarket();
            if (submarket == null || submarket.getPlugin() == null || !submarket.getPlugin().isBlackMarket()) return;
            float spent = -transaction.getCreditValue();
            if (spent <= 0f) return;
            int back = (int) (spent * rule.value(level) / 100f);
            if (back <= 0) return;
            Global.getSector().getPlayerFleet().getCargo().getCredits().add(back);
            Tools.note(rule.name + ": " + Misc.getDGSCredits(back) + " paid back.", Misc.getPositiveHighlightColor());
        }

        @Override
        public void reportPlayerOpenedMarket(MarketAPI market) {}

        @Override
        public void reportPlayerClosedMarket(MarketAPI market) {}

        @Override
        public void reportPlayerOpenedMarketAndCargoUpdated(MarketAPI market) {}
    }
}
