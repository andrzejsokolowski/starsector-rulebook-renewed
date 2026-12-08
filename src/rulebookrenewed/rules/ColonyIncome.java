package rulebookrenewed.rules;

import java.util.Map;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.campaign.econ.MonthlyReport;
import com.fs.starfarer.api.campaign.econ.MonthlyReport.FDNode;
import com.fs.starfarer.api.impl.campaign.shared.SharedData;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI.TooltipCreator;
import com.fs.starfarer.api.util.Misc;

import rulebookrenewed.RuleSpec;

/**
 * Booming Trade (helpful) and Skimming Clerks (hard): the month's colony income, as the month-end report
 * counts it, is raised or cut by the rule's percent. Since 1.8.0 (author, 2026-12-08: income x3 must work
 * with AoTD - Theory of Toolbox, "multiply the end-of-month earnings"). Before, the rule changed each
 * colony's income multiplier, which Theory of Toolbox's own income does not go through; those modifiers
 * are taken out of old saves once.
 *
 * The game pays the month in CoreScript.reportEconomyMonthEnd: it rolls the report over, stamps it with
 * the clock and adds its total to the player's credits. This rule sees the new stamp on its next refresh
 * (at most a quarter of a day later), takes the colonies' gross income from that report, pays or takes the
 * difference and adds it as a line under Colonies, so the income report shows it. A debt the month left is
 * paid off first; a cut the player cannot pay becomes debt, like the game's own expenses.
 */
public final class ColonyIncome implements RuleEffect {

    /** + rule id: the stamp of the last month-end report this rule handled. */
    private static final String SEEN_KEY = "rbr_incomeReport_";
    /** + rule id: set once 1.7.0's colony income modifiers are gone. */
    private static final String CLEANED_KEY = "rbr_incomeCleaned_";

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        cleanOldMarkets(rule);
        MonthlyReport report = SharedData.getData().getPreviousReport();
        if (report == null) return;
        long stamp = report.getTimestamp();
        Map<String, Object> data = Global.getSector().getPersistentData();
        Object last = data.get(SEEN_KEY + rule.id);
        data.put(SEEN_KEY + rule.id, stamp);
        // The first look only sets the mark: a rule switched on mid-month pays from the next report.
        if (!(last instanceof Long) || (Long) last == stamp || stamp == 0L) return;
        settle(rule, level, value, report);
    }

    @Override
    public void unapplyCampaign(RuleSpec rule) {
        cleanOldMarkets(rule);
        if (RuleEffect.isOff(rule)) Global.getSector().getPersistentData().remove(SEEN_KEY + rule.id);
    }

    private static void settle(RuleSpec rule, int level, float value, MonthlyReport report) {
        FDNode colonies = report.getRoot().getChildren().get(MonthlyReport.OUTPOSTS);
        if (colonies == null) return;
        report.computeTotals();
        String nodeId = RuleEffect.modId(rule);
        FDNode old = colonies.getChildren().get(nodeId);
        float income = colonies.totalIncome - (old == null ? 0f : old.totalIncome);
        if (income <= 0f) return;

        float sign = RuleEffect.playerSign(rule);
        float pct = sign < 0f ? Math.min(100f, value) : value;
        int amount = Math.round(income * pct / 100f);
        if (amount <= 0) return;

        FDNode node = report.getNode(colonies, nodeId);
        node.name = rule.name;
        node.icon = rule.iconFor(level);
        if (sign > 0f) node.income += amount;
        else node.upkeep += amount;
        final String tip = sign > 0f
                ? "Colony income increased by " + Misc.getRoundedValueMaxOneAfterDecimal(pct) + "% (" + rule.name + ")."
                : "Colony income decreased by " + Misc.getRoundedValueMaxOneAfterDecimal(pct) + "% (" + rule.name + ").";
        node.tooltipCreator = new Tip(tip);
        report.computeTotals();

        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        if (fleet == null) return;
        float credits = fleet.getCargo().getCredits().get();
        int debt = report.getDebt();
        if (sign > 0f) {
            int paidOff = Math.min(debt, amount);
            report.setDebt(debt - paidOff);
            fleet.getCargo().getCredits().set(credits + (amount - paidOff));
        } else {
            float left = credits - amount;
            if (left < 0f) report.setDebt(debt + Math.round(-left));
            fleet.getCargo().getCredits().set(Math.max(0f, left));
        }
        try {
            Global.getSector().getCampaignUI().addMessage(rule.name + ": " + (sign > 0f ? "+" : "-")
                    + Misc.getDGSCredits(amount) + " colony income this month.",
                    sign > 0f ? Misc.getPositiveHighlightColor() : Misc.getNegativeHighlightColor());
        } catch (Throwable ignored) {
            // No campaign UI yet.
        }
    }

    private static void cleanOldMarkets(RuleSpec rule) {
        Map<String, Object> data = Global.getSector().getPersistentData();
        if (Boolean.TRUE.equals(data.get(CLEANED_KEY + rule.id))) return;
        String id = RuleEffect.modId(rule);
        for (MarketAPI market : Global.getSector().getEconomy().getMarketsCopy()) market.getIncomeMult().unmodify(id);
        data.put(CLEANED_KEY + rule.id, Boolean.TRUE);
    }

    /** The income report line's tooltip. Kept in the save with the report for two months. */
    private static final class Tip implements TooltipCreator {
        private final String text;

        Tip(String text) {
            this.text = text;
        }

        @Override
        public boolean isTooltipExpandable(Object tooltipParam) {
            return false;
        }

        @Override
        public float getTooltipWidth(Object tooltipParam) {
            return 400f;
        }

        @Override
        public void createTooltip(TooltipMakerAPI tooltip, boolean expanded, Object tooltipParam) {
            tooltip.addPara(text, 0f);
        }
    }
}
