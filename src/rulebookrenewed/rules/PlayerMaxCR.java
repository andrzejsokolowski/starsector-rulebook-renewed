package rulebookrenewed.rules;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;

import rulebookrenewed.RuleCatalog;
import rulebookrenewed.RuleSpec;
import rulebookrenewed.RuleState;

/**
 * Ships in the player's fleet have more (helpful) or less (hard) maximum combat readiness.
 *
 * Veteran Crews' golden level (1.7.0): maximum combat readiness is always 100%, as Loyal Hands' golden level
 * gives with its wages. With both golden levels on, combat readiness never falls below 40% either, in the
 * campaign or in battle (the author's wish; not named in the rule text).
 */
public final class PlayerMaxCR extends MemberStatRule {

    private static final String LOYAL_HANDS = "rbr_loyal_hands";
    private static final float FLOOR = 0.4f;
    private float sinceCheck;

    @Override
    protected void modify(MutableShipStatsAPI stats, String id, float value, float sign, String source) {
        stats.getMaxCombatReadiness().modifyFlat(id, sign * value / 100f, source);
    }

    @Override
    public void applyToMember(RuleSpec rule, FleetMemberAPI member, int level, float value) {
        if (rule.hard || !rule.isGolden(level)) {
            super.applyToMember(rule, member, level, value);
            return;
        }
        member.getStats().getMaxCombatReadiness().modifyFlat(RuleEffect.modId(rule), LoyalHands.ALWAYS_FULL, rule.name);
    }

    @Override
    public void advanceCampaign(RuleSpec rule, float amount, int level, float value) {
        sinceCheck += amount;
        if (sinceCheck < 1f) return;
        sinceCheck = 0f;
        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        if (fleet == null || !bothGolden(rule, level)) return;
        for (FleetMemberAPI member : fleet.getFleetData().getMembersListCopy()) {
            if (member.isMothballed()) continue;
            if (member.getRepairTracker().getCR() < FLOOR) member.getRepairTracker().setCR(FLOOR);
        }
    }

    @Override
    public void advanceCombat(RuleSpec rule, CombatEngineAPI engine, float amount, int level, float value) {
        if (!bothGolden(rule, level)) return;
        for (ShipAPI ship : engine.getShips()) {
            if (ship.getOwner() != 0 || ship.isAlly() || ship.isFighter() || !ship.isAlive()) continue;
            if (ship.getCurrentCR() < FLOOR) ship.setCurrentCR(FLOOR);
        }
    }

    private static boolean bothGolden(RuleSpec rule, int level) {
        if (rule.hard || !rule.isGolden(level)) return false;
        RuleSpec loyal = RuleCatalog.get(LOYAL_HANDS);
        return loyal != null && loyal.isGolden(RuleState.level(loyal));
    }
}
