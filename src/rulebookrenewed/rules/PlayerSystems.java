package rulebookrenewed.rules;

import java.util.IdentityHashMap;
import java.util.Map;

import com.fs.starfarer.api.combat.BattleObjectiveAPI;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ShipSystemAPI;

import rulebookrenewed.RuleSpec;

/**
 * Ship systems in the player's fleet cool down and recharge faster (helpful) or slower (hard).
 *
 * Golden levels (1.7.0): Primed Systems has no cooldown and regains charges instantly (value 100); Sticky
 * Systems (value 0, no stat change) lets your ship systems recharge only while your side holds at least two
 * battle objectives: otherwise every frame puts back the cooldown, charges and reload progress they had.
 */
public final class PlayerSystems extends MemberStatRule {

    private static final String KEY = "rbr_sticky_systems";
    private static final int OBJECTIVES = 2;

    @Override
    protected void modify(MutableShipStatsAPI stats, String id, float value, float sign, String source) {
        if (sign > 0f && value >= 100f) {
            stats.getSystemCooldownBonus().unmodify(id);
            stats.getSystemRegenBonus().unmodify(id);
            stats.getSystemCooldownBonus().modifyMult(id, 0.01f, source);
            stats.getSystemRegenBonus().modifyPercent(id, 100000f, source);
            return;
        }
        Scale.by(stats.getSystemCooldownBonus(), id, value, -sign, source);
        Scale.by(stats.getSystemRegenBonus(), id, value, sign, source);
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
