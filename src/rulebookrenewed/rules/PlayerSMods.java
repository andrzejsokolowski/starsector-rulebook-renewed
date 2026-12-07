package rulebookrenewed.rules;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.impl.campaign.ids.Stats;

import rulebookrenewed.RuleSpec;

/**
 * Ships in the player's fleet can take more (helpful) or fewer (hard) built-in hull mods.
 *
 * Clumsy Shipwrights' golden level (1.7.0, the author's alternative "will accrue D-mods at a significantly
 * increased rate"): level III, and skills no longer let a disabled ship avoid D-mods (DMOD_AVOID_PROB_MOD x0 on
 * every ship), and each recovery adds up to 3 more (SHIP_DMOD_REDUCTION -3 on the fleet, read by DModManager).
 */
public final class PlayerSMods extends MemberStatRule {

    private static final float EXTRA_DMODS = 3f;

    @Override
    protected void modify(MutableShipStatsAPI stats, String id, float value, float sign, String source) {
        stats.getDynamic().getMod(Stats.MAX_PERMANENT_HULLMODS_MOD).modifyFlat(id, sign * value, source);
    }

    @Override
    public void applyToMember(RuleSpec rule, FleetMemberAPI member, int level, float value) {
        super.applyToMember(rule, member, level, value);
        String id = RuleEffect.modId(rule);
        if (rule.hard && rule.isGolden(level)) {
            member.getStats().getDynamic().getMod(Stats.DMOD_AVOID_PROB_MOD).modifyMult(id, 0f, rule.name);
        } else {
            member.getStats().getDynamic().getMod(Stats.DMOD_AVOID_PROB_MOD).unmodify(id);
        }
    }

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        super.applyCampaign(rule, level, value);
        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        if (fleet == null) return;
        String id = RuleEffect.modId(rule);
        if (rule.hard && rule.isGolden(level)) fleet.getStats().getDynamic().getMod(Stats.SHIP_DMOD_REDUCTION).modifyFlat(id, -EXTRA_DMODS, rule.name);
        else fleet.getStats().getDynamic().getMod(Stats.SHIP_DMOD_REDUCTION).unmodify(id);
    }

    @Override
    public void unapplyCampaign(RuleSpec rule) {
        super.unapplyCampaign(rule);
        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        if (fleet != null) fleet.getStats().getDynamic().getMod(Stats.SHIP_DMOD_REDUCTION).unmodify(RuleEffect.modId(rule));
    }
}
