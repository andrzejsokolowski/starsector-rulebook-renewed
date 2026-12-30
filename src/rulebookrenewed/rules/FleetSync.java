package rulebookrenewed.rules;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;

/**
 * Has the game work out the player's fleet again after a rule changed the buffs on its ships (2.6.2). That rebuilds
 * the stats of every ship, so while many rules change at once (the picker's Confirm, Entropius Mind, a load) it is
 * done once, at the end.
 */
public final class FleetSync {

    private static int batch;
    private static boolean waiting;

    private FleetSync() {}

    /** Until the matching {@link #end()}, changes wait. */
    public static void begin() {
        batch++;
    }

    public static void end() {
        batch = Math.max(0, batch - 1);
        if (batch > 0 || !waiting) return;
        waiting = false;
        CampaignFleetAPI fleet = Global.getSector() == null ? null : Global.getSector().getPlayerFleet();
        if (fleet != null) now(fleet);
    }

    /** The buffs on this fleet's ships changed. */
    public static void changed(CampaignFleetAPI fleet) {
        if (batch > 0 && fleet == Global.getSector().getPlayerFleet()) {
            // Whoever asks the fleet for its totals before the end still gets the right ones.
            fleet.getFleetData().setSyncNeeded();
            waiting = true;
        } else {
            now(fleet);
        }
    }

    private static void now(CampaignFleetAPI fleet) {
        fleet.getFleetData().setSyncNeeded();
        fleet.getFleetData().syncIfNeeded();
    }
}
