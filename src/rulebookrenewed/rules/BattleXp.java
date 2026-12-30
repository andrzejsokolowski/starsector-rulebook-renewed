package rulebookrenewed.rules;

import java.lang.ref.WeakReference;
import java.util.Map;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.characters.MutableCharacterStatsAPI;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.ShipAPI;

import rulebookrenewed.RuleSpec;

/**
 * Battles give more (helpful) or less (hard) experience. FleetEncounterContext multiplies by xpGainMult.
 * Quick Learners' golden level (1.5.0): every level the player gains while it is on adds 1% to the time
 * flow of the Piloted Ship in battle, for good (the count stays in the save). Like the game's time-shift
 * ship systems, the battle's own clock is slowed by the same amount while the player pilots that ship.
 */
public final class BattleXp extends SettingRule {

    private static final String[] KEYS = {"xpGainMult"};
    private static final String GAINED_KEY = "rbr_quickLearnersLevels";
    private static final String SEEN_KEY = "rbr_quickLearnersSeen";

    /** Weak (2.6.2): the rule outlives the battle, and a held ship would keep the whole battle in memory. */
    private WeakReference<ShipAPI> last = new WeakReference<>(null);

    @Override
    protected String[] keys() {
        return KEYS;
    }

    @Override
    protected boolean higherHelps() {
        return true;
    }

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        super.applyCampaign(rule, level, value);
        Map<String, Object> data = Global.getSector().getPersistentData();
        MutableCharacterStatsAPI stats = Global.getSector().getPlayerStats();
        if (rule.hard || stats == null) return;
        if (!rule.isGolden(level)) {
            data.remove(SEEN_KEY);
            return;
        }
        int now = stats.getLevel();
        Object seen = data.get(SEEN_KEY);
        if (seen instanceof Integer && now > (Integer) seen) data.put(GAINED_KEY, gained() + now - (Integer) seen);
        data.put(SEEN_KEY, now);
    }

    @Override
    public void unapplyCampaign(RuleSpec rule) {
        super.unapplyCampaign(rule);
        if (RuleEffect.isOff(rule)) Global.getSector().getPersistentData().remove(SEEN_KEY);
    }

    private static int gained() {
        Object gained = Global.getSector().getPersistentData().get(GAINED_KEY);
        return gained instanceof Integer ? (Integer) gained : 0;
    }

    @Override
    public void advanceCombat(RuleSpec rule, CombatEngineAPI engine, float amount, int level, float value) {
        if (rule.hard || !rule.isGolden(level)) return;
        String id = RuleEffect.modId(rule);
        ShipAPI ship = engine.getPlayerShip();
        ShipAPI before = last.get();
        if (before != ship) {
            if (before != null) before.getMutableStats().getTimeMult().unmodify(id);
            last = new WeakReference<>(ship);
        }
        int bonus = gained();
        if (ship == null || !ship.isAlive() || bonus <= 0) {
            engine.getTimeMult().unmodify(id);
            return;
        }
        float mult = 1f + bonus / 100f;
        ship.getMutableStats().getTimeMult().modifyMult(id, mult);
        engine.getTimeMult().modifyMult(id, 1f / mult);
    }
}
