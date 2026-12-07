package rulebookrenewed.rules;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.LocationAPI;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.impl.campaign.GateEntityPlugin;
import com.fs.starfarer.api.impl.campaign.ids.Tags;
import com.fs.starfarer.api.impl.campaign.rulecmd.missions.GateCMD;
import com.fs.starfarer.api.util.Misc;

import rulebookrenewed.RuleSpec;

/**
 * Helpful: gate travel costs no fuel (Misc.GATE_FUEL_COST_MULT, read live by GateCMD.computeFuelCost).
 * Golden level (1.5.0): also every gate is active from the start: the global flags the Janus Device sets,
 * and every gate marked scanned and added to the gate list (GateCMD.notifyScanned), once per save.
 */
public final class LuddsSong implements RuleEffect {

    private static final String DONE_KEY = "rbr_luddsSongGatesDone";
    private static boolean changedByUs;

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        if (Misc.GATE_FUEL_COST_MULT != 0f) {
            Misc.GATE_FUEL_COST_MULT = 0f;
            changedByUs = true;
        }
        if (rule.isGolden(level)) openAllGates();
    }

    private static void openAllGates() {
        if (Global.getSector().getPersistentData().containsKey(DONE_KEY)) return;
        MemoryAPI global = Global.getSector().getMemoryWithoutUpdate();
        global.set(GateEntityPlugin.GATES_ACTIVE, true);
        global.set(GateEntityPlugin.PLAYER_CAN_USE_GATES, true);
        global.set(GateEntityPlugin.CAN_SCAN_GATES, true);
        int scanned = 0;
        for (LocationAPI location : Global.getSector().getAllLocations()) {
            for (SectorEntityToken gate : location.getEntitiesWithTag(Tags.GATE)) {
                if (!gate.getMemoryWithoutUpdate().getBoolean(GateEntityPlugin.GATE_SCANNED)) {
                    gate.getMemoryWithoutUpdate().set(GateEntityPlugin.GATE_SCANNED, true);
                    GateCMD.notifyScanned(gate);
                }
                scanned++;
            }
        }
        global.set(GateEntityPlugin.NUM_GATES_SCANNED, scanned);
        Global.getSector().getPersistentData().put(DONE_KEY, Boolean.TRUE);
    }

    @Override
    public void unapplyCampaign(RuleSpec rule) {
        if (!changedByUs) return;
        Misc.GATE_FUEL_COST_MULT = Global.getSettings().getFloat("gateTransitFuelCostMult");
        changedByUs = false;
    }
}