package rulebookrenewed.rules.ungp;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.characters.AbilityPlugin;
import com.fs.starfarer.api.impl.campaign.abilities.EmergencyBurnAbility;
import com.fs.starfarer.api.impl.campaign.ids.Abilities;

import rulebookrenewed.RuleSpec;
import rulebookrenewed.rules.RuleEffect;

/**
 * Helpful: while Emergency Burn is on, the player's fleet moves at the highest burn level. Adapted from
 * Thermodynamics in Unofficial New Game Plus by Originem.
 * Golden level (1.5.0): the fleet also always has Emergency Burn's acceleration (EmergencyBurnAbility
 * multiplies fleet acceleration by ACCELERATION_MULT, 4, at full strength), whatever burn it uses.
 */
public final class Thermodynamics implements RuleEffect {

    private static final float BONUS = 100f;

    @Override
    public void advanceCampaign(RuleSpec rule, float amount, int level, float value) {
        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        if (fleet == null) return;
        String id = RuleEffect.modId(rule);
        AbilityPlugin burn = fleet.getAbility(Abilities.EMERGENCY_BURN);
        if (burn != null && burn.isActiveOrInProgress()) {
            fleet.getStats().getFleetwideMaxBurnMod().modifyFlat(id, BONUS, rule.name);
        } else {
            fleet.getStats().getFleetwideMaxBurnMod().unmodifyFlat(id);
        }
        if (rule.isGolden(level)) fleet.getStats().getAccelerationMult().modifyMult(id, EmergencyBurnAbility.ACCELERATION_MULT, rule.name);
        else fleet.getStats().getAccelerationMult().unmodify(id);
    }

    @Override
    public void unapplyCampaign(RuleSpec rule) {
        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        if (fleet == null) return;
        fleet.getStats().getFleetwideMaxBurnMod().unmodifyFlat(RuleEffect.modId(rule));
        fleet.getStats().getAccelerationMult().unmodify(RuleEffect.modId(rule));
    }
}