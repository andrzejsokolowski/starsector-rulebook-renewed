package rulebookrenewed.rules.ungp;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.characters.MutableCharacterStatsAPI;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.impl.campaign.skills.BaseSkillEffectDescription;

import rulebookrenewed.RuleSpec;
import rulebookrenewed.RuleState;
import rulebookrenewed.rules.BuffTarget;
import rulebookrenewed.rules.RuleEffect;

/**
 * Ships the player commands have more ordnance points. Above 240 deployment points of combat ships in
 * the fleet the bonus shrinks, down to half at 480 (the fleet total the game's own fleet-wide skills
 * count). Adapted from Technological Revolution in Unofficial New Game Plus by Originem.
 * Golden level (1.5.0): the bonus never shrinks, and every flux vent and flux capacitor works twice as
 * well (each vent +10 dissipation and each capacitor +200 capacity on top of the game's own, the same for
 * every hull size), through a fleet member buff.
 */
public final class TechRevolution extends ConditionalMemberRule {

    private static final float THRESHOLD = 240f;
    private static final float PER_VENT = 10f;
    private static final float PER_CAPACITOR = 200f;

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        super.applyCampaign(rule, level, value);
        MutableCharacterStatsAPI stats = Global.getSector().getPlayerStats();
        if (stats == null) return;
        float mult = 1f;
        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        if (fleet != null && !rule.isGolden(level)) {
            float total = BaseSkillEffectDescription.getTotalCombatOP(fleet.getFleetData(), stats);
            if (total > THRESHOLD) mult = Math.max(0.5f, 1f - 0.5f * (total - THRESHOLD) / THRESHOLD);
        }
        stats.getShipOrdnancePointBonus().modifyPercent(RuleEffect.modId(rule), value * mult, rule.name);
    }

    @Override
    public void unapplyCampaign(RuleSpec rule) {
        super.unapplyCampaign(rule);
        MutableCharacterStatsAPI stats = Global.getSector().getPlayerStats();
        if (stats != null) stats.getShipOrdnancePointBonus().unmodify(RuleEffect.modId(rule));
    }

    @Override
    protected float fleetFactor(RuleSpec rule, CampaignFleetAPI fleet, int level, float value) {
        return rule.isGolden(level) ? 1f : 0f;
    }

    @Override
    protected void modify(FleetMemberAPI member, String id, float strength, RuleSpec rule) {
        ShipVariantAPI variant = BuffTarget.variant(member);
        if (!rule.isGolden(RuleState.level(rule)) || variant == null) return;
        MutableShipStatsAPI stats = member.getStats();
        stats.getFluxDissipation().modifyFlat(id, variant.getNumFluxVents() * PER_VENT, rule.name);
        stats.getFluxCapacity().modifyFlat(id, variant.getNumFluxCapacitors() * PER_CAPACITOR, rule.name);
    }
}
