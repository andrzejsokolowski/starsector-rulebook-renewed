package rulebookrenewed.rules;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;

import rulebookrenewed.RuleSpec;

/**
 * Helpful challenge reward: ships in the player's fleet carry more cargo. Since 1.2.0; before, it cut
 * supply and fuel use, which Lean Logistics and Efficient Drives already do.
 * Golden level (1.5.0): the flagship also carries FLAT more. Stats are rebuilt from scratch on every
 * update, so a ship that stops being the flagship loses it at its next rebuild; applyCampaign forces one
 * when the flagship changed.
 */
public final class IronQuartermaster extends MemberStatRule {

    static final float FLAT = 10000f;

    @Override
    protected void modify(MutableShipStatsAPI stats, String id, float value, float sign, String source) {
        stats.getSuppliesPerMonth().unmodify(id);
        stats.getFuelUseMod().unmodify(id);
        Scale.by(stats.getCargoMod(), id, value, 1f, source);
    }

    @Override
    public void applyToMember(RuleSpec rule, FleetMemberAPI member, int level, float value) {
        super.applyToMember(rule, member, level, value);
        if (rule.isGolden(level) && member.isFlagship()) {
            member.getStats().getCargoMod().modifyFlat(flatId(rule), FLAT, rule.name);
        }
    }

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        super.applyCampaign(rule, level, value);
        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        if (fleet == null) return;
        boolean golden = rule.isGolden(level);
        boolean changed = false;
        for (FleetMemberAPI member : fleet.getFleetData().getMembersListCopy()) {
            boolean has = member.getStats().getCargoMod().getFlatBonus(flatId(rule)) != null;
            if (has != (golden && member.isFlagship())) {
                member.updateStats();
                changed = true;
            }
        }
        if (changed) {
            fleet.getFleetData().setSyncNeeded();
            fleet.getFleetData().syncIfNeeded();
        }
    }

    /** The fleet's cargo limit is the total of its ships' capacities, added up before buffs (2.4.2). */
    @Override
    public boolean changesFleetTotals() {
        return true;
    }

    private static String flatId(RuleSpec rule) {
        return RuleEffect.modId(rule) + "_flat";
    }
}
