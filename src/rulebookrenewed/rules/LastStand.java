package rulebookrenewed.rules;

import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI;

import rulebookrenewed.RuleSpec;

/**
 * Helpful: while the ship the player flies is the last of the player's own ships on the field, its weapons
 * deal more damage. Allies and fighters do not count. One effect only since 1.2.0 (before: flux, peak
 * performance and hull repair). Adapted from The Unyielding in Unofficial Rule Book by DemonX3 (MIT
 * licence, see CREDITS.txt).
 */
public final class LastStand implements RuleEffect {

    private static final String STATUS_KEY = "rbr_last_stand";

    @Override
    public void advanceCombat(RuleSpec rule, CombatEngineAPI engine, float amount, int level, float value) {
        String id = RuleEffect.modId(rule);
        ShipAPI player = engine.getPlayerShip();
        int own = 0;
        for (ShipAPI ship : engine.getShips()) {
            if (ship.getOwner() != 0 || ship.isAlly() || ship.isFighter() || ship.isStationModule()
                    || ship.isShuttlePod() || !ship.isAlive() || ship.isHulk()) continue;
            own++;
            if (ship != player) clear(ship.getMutableStats(), id);
        }
        if (player == null) return;
        boolean alone = own == 1 && player.isAlive() && !player.isShuttlePod() && player.getOwner() == 0 && !player.isAlly();
        MutableShipStatsAPI stats = player.getMutableStats();
        if (!alone) {
            clear(stats, id);
            return;
        }
        stats.getBallisticWeaponDamageMult().modifyPercent(id, value);
        stats.getEnergyWeaponDamageMult().modifyPercent(id, value);
        stats.getMissileWeaponDamageMult().modifyPercent(id, value);
        engine.maintainStatusForPlayerShip(STATUS_KEY, "graphics/icons/hullsys/damper_field.png", rule.name,
                "Damage +" + (int) value + "%", false);
    }

    private static void clear(MutableShipStatsAPI stats, String id) {
        stats.getBallisticWeaponDamageMult().unmodify(id);
        stats.getEnergyWeaponDamageMult().unmodify(id);
        stats.getMissileWeaponDamageMult().unmodify(id);
    }
}
