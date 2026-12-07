package rulebookrenewed.rules;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.characters.MutableCharacterStatsAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;

import rulebookrenewed.RuleSpec;

/**
 * The player can command more (helpful) or fewer (hard) officers.
 *
 * Sigma Male's golden level (1.7.0, the rule was Short-Staffed): you cannot command any officers. Officers stay in
 * the fleet but are taken off their ships about once a second, so none fights; switching the rule off lets you
 * assign them again. AI cores in automated ships are not officers and stay.
 */
public final class PlayerOfficers extends CharacterStatRule {

    private float sinceCheck;

    @Override
    protected void modify(MutableCharacterStatsAPI stats, String id, float value, float sign, String source) {
        stats.getOfficerNumber().modifyFlat(id, sign * value, source);
    }

    @Override
    protected void clear(MutableCharacterStatsAPI stats, String id) {
        stats.getOfficerNumber().unmodify(id);
    }

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        super.applyCampaign(rule, level, value);
        if (rule.hard && rule.isGolden(level)) unassign();
    }

    @Override
    public void advanceCampaign(RuleSpec rule, float amount, int level, float value) {
        sinceCheck += amount;
        if (sinceCheck < 1f) return;
        sinceCheck = 0f;
        if (rule.hard && rule.isGolden(level)) unassign();
    }

    private static void unassign() {
        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        if (fleet == null) return;
        boolean changed = false;
        for (FleetMemberAPI member : fleet.getFleetData().getMembersListCopy()) {
            PersonAPI captain = member.getCaptain();
            if (captain == null || captain.isDefault() || captain.isPlayer() || captain.isAICore()) continue;
            member.setCaptain(null);
            changed = true;
        }
        if (changed) {
            fleet.getFleetData().setSyncNeeded();
            fleet.getFleetData().syncIfNeeded();
        }
    }
}
