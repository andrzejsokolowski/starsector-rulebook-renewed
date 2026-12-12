package rulebookrenewed.rules;

import java.util.IdentityHashMap;
import java.util.Map;

import com.fs.starfarer.api.combat.BattleObjectiveAPI;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ShipSystemAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;

import rulebookrenewed.RuleSpec;

/**
 * Ship systems in the player's fleet cool down and recharge faster (helpful) or slower (hard).
 *
 * Primed Systems (2.4.0, author, 2026-12-12: "change the 'cooldown reduction' to 'Charge rate' [...]
 * Standardization"): one number, the charge rate. A charge rate of +X% makes the cooldown 1 / (1 + X%) as long
 * and charge regeneration X% faster, the same speed-up for both kinds of system, the way the game's Systems
 * Expertise pairs -33% cooldown with +50% regeneration. +400% is an 80% shorter cooldown.
 * Its golden level adds: no flux to activate (the game's system flux cost stat, which scales the activation
 * cost only, not flux per second while on) and +2 charges (the game's system uses stat; like Systems
 * Expertise's +1 it changes nothing for a system without charges).
 *
 * Sticky Systems (2.4.1, author, 2026-12-12: "Yes, standardize it"): the same single number the other way. A
 * charge rate of -X% makes charge regeneration X% slower and the cooldown 1 / (1 - X%) as long (-50% = twice as
 * long). Its golden level (1.7.0, value 0, no stat change) lets your ship systems recharge only while your side
 * holds at least two battle objectives: otherwise every frame puts back the cooldown, charges and reload
 * progress they had.
 */
public final class PlayerSystems extends MemberStatRule {

    private static final String KEY = "rbr_sticky_systems";
    private static final int OBJECTIVES = 2;
    private static final float GOLDEN_CHARGES = 2f;
    /** Slowest charge rate a hard rule can leave (a 95% cut), so the cooldown never becomes endless. */
    private static final float MIN_RATE = 0.05f;

    @Override
    public void applyToMember(RuleSpec rule, FleetMemberAPI member, int level, float value) {
        MutableShipStatsAPI stats = member.getStats();
        String id = RuleEffect.modId(rule);
        modify(stats, id, value, RuleEffect.playerSign(rule), rule.name);
        stats.getSystemFluxCostBonus().unmodify(id);
        stats.getSystemUsesBonus().unmodify(id);
        if (!rule.hard && rule.isGolden(level)) {
            stats.getSystemFluxCostBonus().modifyMult(id, 0f, rule.name);
            stats.getSystemUsesBonus().modifyFlat(id, GOLDEN_CHARGES, rule.name);
        }
    }

    /**
     * Charge rate up (sign +1) or down (sign -1) by value percent: the cooldown is divided by the rate and charge
     * regeneration multiplied by it, so both kinds of system speed up or slow down alike.
     */
    @Override
    protected void modify(MutableShipStatsAPI stats, String id, float value, float sign, String source) {
        stats.getSystemCooldownBonus().unmodify(id);
        stats.getSystemRegenBonus().unmodify(id);
        if (value <= 0f) return;
        if (sign > 0f) {
            stats.getSystemCooldownBonus().modifyMult(id, 1f / (1f + value / 100f), source);
            stats.getSystemRegenBonus().modifyPercent(id, value, source);
        } else {
            float rate = Math.max(MIN_RATE, 1f - value / 100f);
            stats.getSystemCooldownBonus().modifyMult(id, 1f / rate, source);
            stats.getSystemRegenBonus().modifyMult(id, rate, source);
        }
    }

    private static final class Held {
        float cooldown;
        int ammo;
        float reload;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void advanceCombat(RuleSpec rule, CombatEngineAPI engine, float amount, int level, float value) {
        if (!rule.hard || !rule.isGolden(level)) return;
        Map<ShipAPI, Held> held = (Map<ShipAPI, Held>) engine.getCustomData().get(KEY);
        if (held == null) {
            held = new IdentityHashMap<>();
            engine.getCustomData().put(KEY, held);
        }
        int owned = 0;
        for (BattleObjectiveAPI objective : engine.getObjectives()) if (objective.getOwner() == 0) owned++;
        boolean recharging = owned >= OBJECTIVES;
        for (ShipAPI ship : engine.getShips()) {
            if (ship.getOwner() != 0 || ship.isAlly() || ship.isFighter() || !ship.isAlive()) continue;
            ShipSystemAPI system = ship.getSystem();
            if (system == null) continue;
            Held last = held.get(ship);
            if (last == null) {
                last = new Held();
                held.put(ship, last);
            } else if (!recharging) {
                if (!system.isActive() && system.getCooldownRemaining() < last.cooldown) system.setCooldownRemaining(last.cooldown);
                if (system.getAmmo() > last.ammo) system.setAmmo(last.ammo);
                if (system.getAmmoReloadProgress() > last.reload) system.setAmmoReloadProgress(last.reload);
            }
            last.cooldown = system.getCooldownRemaining();
            last.ammo = system.getAmmo();
            last.reload = system.getAmmoReloadProgress();
        }
        if (!recharging && engine.getPlayerShip() != null && engine.getPlayerShip().getSystem() != null) {
            engine.maintainStatusForPlayerShip(KEY, rule.icon, rule.name,
                    "Systems recharge with " + OBJECTIVES + " objectives held (" + owned + ")", true);
        }
    }
}
