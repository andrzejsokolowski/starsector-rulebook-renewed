package rulebookrenewed.rules;

import java.util.ArrayList;

import com.fs.starfarer.api.campaign.BuffManagerAPI;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.combat.BaseHullMod;
import com.fs.starfarer.api.combat.HullModFleetEffect;
import com.fs.starfarer.api.fleet.FleetMemberAPI;

/**
 * The hidden hull mod rbr_fleet_totals (data/hullmods/hull_mods.csv); no ship ever has it installed. The game calls
 * onFleetSync of every hull mod's fleet effect for every fleet that syncs.
 *
 * Why (2.4.2): FleetData.syncIfNeeded rebuilds each ship's stats without buffs, calls onFleetSync, adds up the
 * fleet's cargo, fuel and crew capacity and fuel per light-year, and only then applies buffs. Rule Book's ship
 * rules are buffs, so Iron Quartermaster's cargo never reached the fleet's cargo limit and the fuel rules missed
 * the cargo screen's fuel per light-year and range (the fuel burned reads each ship live and was right). Here the
 * player's rule buffs that change those totals are applied once more, before the sum. The game applies them again
 * after it, with the same modifier ids, so nothing counts twice.
 */
public final class FleetTotals extends BaseHullMod implements HullModFleetEffect {

    @Override
    public boolean withOnFleetSync() {
        return true;
    }

    @Override
    public void onFleetSync(CampaignFleetAPI fleet) {
        if (fleet == null || !fleet.isPlayerFleet() || fleet.getFleetData() == null) return;
        for (FleetMemberAPI member : fleet.getFleetData().getMembersListCopy()) {
            if (member.getStats() == null || member.getBuffManager() == null) continue;
            for (BuffManagerAPI.Buff buff : new ArrayList<>(member.getBuffManager().getBuffs())) {
                if (buff instanceof RuleMemberBuff && !buff.isExpired()
                        && ((RuleMemberBuff) buff).changesFleetTotals()) {
                    buff.apply(member);
                }
            }
        }
    }

    @Override
    public boolean withAdvanceInCampaign() {
        return false;
    }

    @Override
    public void advanceInCampaign(CampaignFleetAPI fleet) {}
}
