package rulebookrenewed.rules;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CargoAPI;
import com.fs.starfarer.api.campaign.CargoStackAPI;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.econ.Industry;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.campaign.listeners.ColonyPlayerHostileActListener;
import com.fs.starfarer.api.campaign.listeners.ListenerManagerAPI;
import com.fs.starfarer.api.impl.campaign.rulecmd.AddRemoveCommodity;
import com.fs.starfarer.api.impl.campaign.rulecmd.salvage.MarketCMD.TempData;

import rulebookrenewed.RuleCatalog;
import rulebookrenewed.RuleSpec;
import rulebookrenewed.RuleState;

/**
 * The player's raids bring back more (helpful, Plunderers) or less (hard, Slim Pickings) commodities and credits.
 * 1.8.0, author, 2026-12-08: "increased gains from raids".
 *
 * MarketCMD hands the loot to ColonyPlayerHostileActListener.reportRaidForValuablesFinishedBeforeCargoShown before it
 * shows the loot screen, so the commodity stacks are scaled there and the player still takes them in the loot screen.
 * The raid's credits were paid into the fleet just before that call; the difference is paid or taken here, with the
 * game's own credit line in the dialog. Blueprints, weapons, AI cores and other items are left alone.
 */
public final class RaidLoot implements RuleEffect {

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        ListenerManagerAPI listeners = Global.getSector().getListenerManager();
        if (!listeners.hasListenerOfClass(Spoils.class)) listeners.addListener(new Spoils(rule.id), true);
    }

    @Override
    public void unapplyCampaign(RuleSpec rule) {
        // Both rules share the listener; it reads which one is on when a raid ends, so it goes only when neither is.
        for (RuleSpec other : RuleCatalog.all()) {
            if (other.effect instanceof RaidLoot && RuleState.level(other) > 0) return;
        }
        Global.getSector().getListenerManager().removeListenerOfClass(Spoils.class);
    }

    private static final class Spoils implements ColonyPlayerHostileActListener {
        private final String ruleId;

        Spoils(String ruleId) {
            this.ruleId = ruleId;
        }

        @Override
        public void reportRaidForValuablesFinishedBeforeCargoShown(InteractionDialogAPI dialog, MarketAPI market, TempData actionData, CargoAPI cargo) {
            RuleSpec rule = active();
            if (rule == null || cargo == null) return;
            float mult = Scale.mult(rule.value(RuleState.level(rule)), RuleEffect.playerSign(rule));
            for (CargoStackAPI stack : cargo.getStacksCopy()) {
                if (!stack.isCommodityStack() || stack.getCommodityId() == null) continue;
                float now = stack.getSize();
                float want = (float) Math.floor(now * mult);
                if (want > now) cargo.addCommodity(stack.getCommodityId(), want - now);
                else if (want < now) cargo.removeCommodity(stack.getCommodityId(), now - want);
            }
            cargo.removeEmptyStacks();
            int credits = (int) cargo.getCredits().get();
            int change = (int) (credits * mult) - credits;
            if (change == 0 || Global.getSector().getPlayerFleet() == null) return;
            CargoAPI fleetCargo = Global.getSector().getPlayerFleet().getCargo();
            if (change > 0) {
                fleetCargo.getCredits().add(change);
                if (dialog != null) AddRemoveCommodity.addCreditsGainText(change, dialog.getTextPanel());
            } else {
                int taken = (int) Math.min(-change, fleetCargo.getCredits().get());
                fleetCargo.getCredits().subtract(taken);
                if (dialog != null && taken > 0) AddRemoveCommodity.addCreditsLossText(taken, dialog.getTextPanel());
            }
        }

        private RuleSpec active() {
            for (RuleSpec rule : RuleCatalog.all()) {
                if (rule.effect instanceof RaidLoot && RuleState.level(rule) > 0) return rule;
            }
            return null;
        }

        @Override
        public void reportRaidToDisruptFinished(InteractionDialogAPI dialog, MarketAPI market, TempData actionData, Industry industry) {}

        @Override
        public void reportTacticalBombardmentFinished(InteractionDialogAPI dialog, MarketAPI market, TempData actionData) {}

        @Override
        public void reportSaturationBombardmentFinished(InteractionDialogAPI dialog, MarketAPI market, TempData actionData) {}
    }
}
