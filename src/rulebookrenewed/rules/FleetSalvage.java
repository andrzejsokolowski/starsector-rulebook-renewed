package rulebookrenewed.rules;

import com.fs.starfarer.api.fleet.MutableFleetStatsAPI;
import com.fs.starfarer.api.impl.campaign.ids.Stats;

/**
 * Resources salvaged from derelicts, debris and battles are richer (helpful) or poorer (hard); rare items
 * are left alone (RareSalvage is the rule for those). The fleet stats the game reads for salvage
 * (SalvageEntity and FleetEncounterContext in the 0.98.5a API):
 * - getValueRecoveryStat turns the FLAT mods of SALVAGE_VALUE_MULT_FLEET_NOT_RARE into a percent of the
 *   resources recovered (0.2 = +20%), the way the vanilla Salvaging skill does; rare rolls never read it.
 * - FleetEncounterContext reads BATTLE_SALVAGE_MULT_FLEET as a multiplier on post-battle salvage, which
 *   has no separate rare rolls.
 * Before 1.1.0 this rule used the flat mods of SALVAGE_VALUE_MULT_FLEET_INCLUDES_RARE, which change rare
 * rolls as well.
 */
public final class FleetSalvage extends FleetStatRule {

    @Override
    protected void modify(MutableFleetStatsAPI stats, String id, float value, float sign, String source) {
        stats.getDynamic().getStat(Stats.SALVAGE_VALUE_MULT_FLEET_INCLUDES_RARE).unmodify(id); // pre-1.1.0 saves
        stats.getDynamic().getStat(Stats.SALVAGE_VALUE_MULT_FLEET_NOT_RARE).modifyFlat(id, sign * value / 100f, source);
        Scale.by(stats.getDynamic().getStat(Stats.BATTLE_SALVAGE_MULT_FLEET), id, value, sign, source);
    }

    @Override
    protected void clear(MutableFleetStatsAPI stats, String id) {
        stats.getDynamic().getStat(Stats.SALVAGE_VALUE_MULT_FLEET_INCLUDES_RARE).unmodify(id);
        stats.getDynamic().getStat(Stats.SALVAGE_VALUE_MULT_FLEET_NOT_RARE).unmodify(id);
        stats.getDynamic().getStat(Stats.BATTLE_SALVAGE_MULT_FLEET).unmodify(id);
    }
}
