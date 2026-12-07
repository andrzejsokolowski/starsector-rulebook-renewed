package rulebookrenewed.rules;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.characters.AbilityPlugin;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.impl.campaign.ids.Abilities;

import rulebookrenewed.RuleSpec;

/**
 * Burn level of the player's ships up (Hyperspace Drifter) or down (Heavy Drives).
 * Golden levels (1.5.0): Hyperspace Drifter doubles the burn level; Heavy Drives also keeps Sustained Burn
 * from being used (switched off and greyed out every frame).
 */
public final class PlayerBurn extends MemberStatRule {

    @Override
    protected void modify(MutableShipStatsAPI stats, String id, float value, float sign, String source) {
        stats.getMaxBurnLevel().unmodifyMult(id);
        stats.getMaxBurnLevel().modifyFlat(id, sign * value, source);
    }

    @Override
    public void applyToMember(RuleSpec rule, FleetMemberAPI member, int level, float value) {
        String id = RuleEffect.modId(rule);
        MutableShipStatsAPI stats = member.getStats();
        if (rule.isGolden(level) && !rule.hard) {
            stats.getMaxBurnLevel().unmodifyFlat(id);
            stats.getMaxBurnLevel().modifyMult(id, 2f, rule.name);
            return;
        }
        modify(stats, id, value, RuleEffect.playerSign(rule), rule.name);
    }

    @Override
    public void advanceCampaign(RuleSpec rule, float amount, int level, float value) {
        if (!rule.hard || !rule.isGolden(level)) return;
        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        AbilityPlugin burn = fleet == null ? null : fleet.getAbility(Abilities.SUSTAINED_BURN);
        if (burn == null) return;
        burn.forceDisable();
        if (burn.isActive()) burn.deactivate();
    }
}
