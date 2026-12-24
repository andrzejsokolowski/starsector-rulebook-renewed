package rulebookrenewed.rules.ungp;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.CampaignTerrainAPI;
import com.fs.starfarer.api.fleet.MutableFleetStatsAPI;
import com.fs.starfarer.api.impl.campaign.ids.Stats;
import com.fs.starfarer.api.impl.campaign.terrain.HyperspaceTerrainPlugin;
import com.fs.starfarer.api.util.Misc;

import rulebookrenewed.RuleSpec;
import rulebookrenewed.rules.FleetStatRule;
import rulebookrenewed.rules.RuleEffect;

/**
 * Helpful: the player's fleet has a higher burn level while moving slowly, which is also the speed of
 * Go Dark. Adapted from Sneaker in Unofficial New Game Plus by Originem.
 *
 * The same stat is the limit under which a fleet counts as moving slowly (Misc.isSlowMoving), and hyperspace
 * storms skip such a fleet: no speed push, no strike. At the golden level that was nearly every speed, so
 * since 2.5.1 storms ignore this rule's bonus: while only the bonus makes the fleet slow, the storm's own
 * effect (HyperspaceTerrainPlugin.applyEffect) runs once a frame with the bonus lifted for that call.
 */
public final class Sneaker extends FleetStatRule {

    @Override
    protected void modify(MutableFleetStatsAPI stats, String id, float value, float sign, String source) {
        stats.getDynamic().getMod(Stats.MOVE_SLOW_SPEED_BONUS_MOD).modifyFlat(id, sign * value, source);
    }

    @Override
    protected void clear(MutableFleetStatsAPI stats, String id) {
        stats.getDynamic().getMod(Stats.MOVE_SLOW_SPEED_BONUS_MOD).unmodify(id);
    }

    @Override
    public void advanceCampaign(RuleSpec rule, float amount, int level, float value) {
        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        // A fleet that is not slow even with the bonus already gets the storm from the game itself.
        if (amount <= 0f || fleet == null || !fleet.isInHyperspace() || !Misc.isSlowMoving(fleet)) return;
        CampaignTerrainAPI terrain = Misc.getHyperspaceTerrain();
        if (terrain == null || !(terrain.getPlugin() instanceof HyperspaceTerrainPlugin)) return;
        HyperspaceTerrainPlugin hyper = (HyperspaceTerrainPlugin) terrain.getPlugin();
        HyperspaceTerrainPlugin.CellStateTracker cell = hyper.getCellAt(fleet, 0f);
        if (cell == null || !cell.isStorming() || !hyper.containsEntity(fleet)) return;

        clear(fleet.getStats(), RuleEffect.modId(rule));
        try {
            if (!Misc.isSlowMoving(fleet)) hyper.applyEffect(fleet, Global.getSector().getClock().convertToDays(amount));
        } finally {
            applyCampaign(rule, level, value);
        }
    }
}
