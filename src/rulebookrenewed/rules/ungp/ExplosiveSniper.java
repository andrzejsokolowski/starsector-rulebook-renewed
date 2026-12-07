package rulebookrenewed.rules.ungp;

import java.util.Collections;
import java.util.Iterator;
import java.util.Set;
import java.util.WeakHashMap;

import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.MissileAPI;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.WeaponAPI;

import rulebookrenewed.RuleSpec;
import rulebookrenewed.rules.CombatStatRule;
import rulebookrenewed.rules.Scale;

/**
 * Hard: missiles of enemy ships fly faster and turn better, both by the
 * rule's value (there the turning rose by less). Adapted from
 * Explosive Sniper in Unofficial New Game Plus by Originem.
 *
 * Golden level (1.7.0, the author's alternative "Doubled speed and doubled damage for torpedoes"): enemy missiles
 * twice as fast, and every enemy torpedo (a weapon whose role is Torpedo) deals double damage.
 */
public final class ExplosiveSniper extends CombatStatRule {

    private static final String KEY = "rbr_explosive_sniper";
    private static final String TORPEDO = "Torpedo";
    private static final float GOLDEN_TORPEDO_MULT = 2f;

    @Override
    protected boolean targetsEnemy() {
        return true;
    }

    @Override
    protected void modify(MutableShipStatsAPI stats, String id, float value, float sign) {
        Scale.by(stats.getMissileMaxSpeedBonus(), id, value, sign, null);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void advanceCombat(RuleSpec rule, CombatEngineAPI engine, float amount, int level, float value) {
        if (!rule.hard || !rule.isGolden(level)) return;
        Set<MissileAPI> seen = (Set<MissileAPI>) engine.getCustomData().get(KEY);
        if (seen == null) {
            seen = Collections.newSetFromMap(new WeakHashMap<>());
            engine.getCustomData().put(KEY, seen);
        }
        for (MissileAPI missile : engine.getMissiles()) {
            if (missile.getOwner() != 1 || !seen.add(missile)) continue;
            WeaponAPI weapon = missile.getWeapon();
            if (weapon == null || weapon.getSpec() == null || !TORPEDO.equals(weapon.getSpec().getPrimaryRoleStr())) continue;
            missile.setDamageAmount(missile.getDamageAmount() * GOLDEN_TORPEDO_MULT);
        }
        Iterator<MissileAPI> it = seen.iterator();
        while (it.hasNext()) {
            MissileAPI missile = it.next();
            if (missile.isExpired() || !engine.isEntityInPlay(missile)) it.remove();
        }
    }
}
