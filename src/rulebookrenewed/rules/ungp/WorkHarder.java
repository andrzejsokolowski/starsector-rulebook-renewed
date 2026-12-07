package rulebookrenewed.rules.ungp;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.MutableStat;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.impl.campaign.ids.Stats;
import com.fs.starfarer.api.util.Misc;
import com.fs.starfarer.api.util.WeightedRandomPicker;

import rulebookrenewed.RuleSpec;
import rulebookrenewed.rules.MemberStatRule;
import rulebookrenewed.rules.RuleEffect;
import rulebookrenewed.rules.SettingScale;

/**
 * Hard: while the player's marines number less than a share of the crew, each day has an 8% chance of
 * a riot: one ship (more likely one in good readiness) loses 75% combat readiness and half of its crew
 * dies. A warning names the missing marines at most every 3 days. Adapted from Work Harder! in
 * Unofficial New Game Plus by Originem.
 *
 * Golden level (1.7.0, the author's alternative): level III plus "Your crew are paid the price of marines, too":
 * crew wages are multiplied by marineSalary / crewSalary from settings.json (5 and 20 in the base game), on
 * the ships (SHIP_CREW_SALARY_MULT through the member buff of MemberStatRule) and for spare crew
 * (crewSalary, through SettingScale, so Greedy Crews still adds on top).
 */
public final class WorkHarder extends MemberStatRule {

    private static final String DAY_KEY = "rbr_workHarderDay";
    private static final String WARNED_KEY = "$rbr_workHarderWarned";
    private static final float RIOT_CHANCE = 0.08f;
    private static final float CR_LOSS = 0.75f;
    private static final float CREW_LOSS = 0.5f;
    private static final String[] CREW_KEYS = {"crewSalary"};
    private static final String WAGE_OWNER = "rbr_work_hard_wages";

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        super.applyCampaign(rule, level, value);
        if (rule.isGolden(level)) SettingScale.apply(CREW_KEYS, marineRatio(), WAGE_OWNER);
        else SettingScale.restore(CREW_KEYS, WAGE_OWNER);
        if (Tools.daysSince(DAY_KEY) < 1f) return;
        Tools.restart(DAY_KEY);
        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        if (fleet == null) return;
        int crew = Math.max(1, fleet.getCargo().getCrew());
        int missing = (int) Math.ceil(crew * value / 100f - fleet.getCargo().getMarines());
        if (missing <= 0) return;
        if (!fleet.getMemoryWithoutUpdate().contains(WARNED_KEY)) {
            fleet.getMemoryWithoutUpdate().set(WARNED_KEY, true, 3f);
            Tools.note(rule.name + ": " + missing + " more marines needed to keep order.", Misc.getNegativeHighlightColor());
        }
        if (!Tools.roll(RIOT_CHANCE)) return;

        WeightedRandomPicker<FleetMemberAPI> picker = new WeightedRandomPicker<>(Tools.RANDOM);
        for (FleetMemberAPI member : fleet.getFleetData().getMembersListCopy()) {
            if (member.isMothballed() || member.getCrewComposition() == null) continue;
            if (member.getCrewComposition().getCrewInt() < 1) continue;
            picker.add(member, Math.max(0.01f, member.getRepairTracker().getCR()));
        }
        FleetMemberAPI ship = picker.pick();
        if (ship == null) return;
        int dead = Math.max(1, (int) (ship.getCrewComposition().getCrewInt() * CREW_LOSS));
        if (crew - dead <= 0) return;
        ship.getRepairTracker().applyCREvent(-CR_LOSS, rule.name);
        fleet.getCargo().removeCrew(dead);
        Tools.note(rule.name + ": riot on " + ship.getShipName() + ", " + dead + " crew lost.", Misc.getNegativeHighlightColor());
    }

    @Override
    public void unapplyCampaign(RuleSpec rule) {
        super.unapplyCampaign(rule);
        SettingScale.restore(CREW_KEYS, WAGE_OWNER);
        Tools.forget(DAY_KEY);
    }

    @Override
    protected void modify(MutableShipStatsAPI stats, String id, float value, float sign, String source) {}

    @Override
    public void applyToMember(RuleSpec rule, FleetMemberAPI member, int level, float value) {
        MutableStat wages = member.getStats().getDynamic().getStat(Stats.SHIP_CREW_SALARY_MULT);
        String id = RuleEffect.modId(rule);
        if (rule.isGolden(level)) wages.modifyMult(id, marineRatio(), rule.name);
        else wages.unmodify(id);
    }

    /** Marine wages over crew wages in settings.json, as the game shipped them. */
    private static float marineRatio() {
        float crew = SettingScale.original("crewSalary");
        return crew <= 0f ? 1f : SettingScale.original("marineSalary") / crew;
    }
}
