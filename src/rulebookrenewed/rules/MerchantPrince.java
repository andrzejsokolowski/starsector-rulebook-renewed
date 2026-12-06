package rulebookrenewed.rules;

import java.util.Map;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignClockAPI;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.util.Misc;

import rulebookrenewed.RuleSpec;

/**
 * Helpful challenge reward, the mirror of Inflation: at the start of every month the player gains a percent
 * of their credits. Since 1.2.0; before, it lowered tariffs and raised colony income (both other rules'
 * jobs), and those market changes are taken out of old saves once.
 */
public final class MerchantPrince implements RuleEffect {

    private static final String MONTH_KEY = "rbr_merchantPrinceMonth";
    private static final String CLEANED_KEY = "rbr_merchantPrinceCleaned";

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        cleanOldMarkets(rule);
        if (!monthPassed()) return;
        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        if (fleet == null) return;
        long gained = (long) (fleet.getCargo().getCredits().get() * value / 100f);
        if (gained <= 0) return;
        fleet.getCargo().getCredits().add(gained);
        try {
            Global.getSector().getCampaignUI().addMessage(rule.name + ": " + Misc.getDGSCredits(gained) + " gained this month.",
                    Misc.getPositiveHighlightColor());
        } catch (Throwable ignored) {
            // No campaign UI yet.
        }
    }

    @Override
    public void unapplyCampaign(RuleSpec rule) {
        cleanOldMarkets(rule);
        if (RuleEffect.isOff(rule)) Global.getSector().getPersistentData().remove(MONTH_KEY);
    }

    /** True once each time the month changes while the rule is on; the first look only sets the mark. */
    private static boolean monthPassed() {
        CampaignClockAPI clock = Global.getSector().getClock();
        int month = clock.getCycle() * 12 + clock.getMonth();
        Map<String, Object> data = Global.getSector().getPersistentData();
        Object last = data.get(MONTH_KEY);
        data.put(MONTH_KEY, month);
        return last instanceof Integer && (Integer) last != month;
    }

    private static void cleanOldMarkets(RuleSpec rule) {
        Map<String, Object> data = Global.getSector().getPersistentData();
        if (Boolean.TRUE.equals(data.get(CLEANED_KEY))) return;
        String id = RuleEffect.modId(rule);
        for (MarketAPI market : Global.getSector().getEconomy().getMarketsCopy()) {
            market.getTariff().unmodify(id);
            market.getIncomeMult().unmodify(id);
        }
        data.put(CLEANED_KEY, Boolean.TRUE);
    }
}