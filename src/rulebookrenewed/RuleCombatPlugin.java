package rulebookrenewed;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.apache.log4j.Logger;

import com.fs.starfarer.api.GameState;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.BaseEveryFrameCombatPlugin;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.CombatFleetManagerAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.mission.FleetSide;
import com.fs.starfarer.api.input.InputEventAPI;

/**
 * Applies the combat side of active rules to every ship in a campaign battle, on the first frame the
 * ship is on the field (reinforcements included). Registered in data/config/settings.json, so it is
 * also created for the title screen's background battle, missions and the simulator: it stands down
 * there, since rules belong to one campaign.
 */
public final class RuleCombatPlugin extends BaseEveryFrameCombatPlugin {

    private static final Logger LOG = Global.getLogger(RuleCombatPlugin.class);

    private static final class Active {
        final RuleSpec rule;
        final int level;
        final float value;

        Active(RuleSpec rule, int level) {
            this.rule = rule;
            this.level = level;
            this.value = rule.value(level);
        }
    }

    private final List<Active> active = new ArrayList<>();
    private final Set<ShipAPI> seen = new HashSet<>();
    private final Set<FleetMemberAPI> preparedMembers = new HashSet<>();
    private final Set<FleetMemberAPI> preparedPlayer = new HashSet<>();
    private boolean prepareReserves;
    private boolean battleList;
    private CombatEngineAPI engine;
    private boolean started;

    @Override
    public void init(CombatEngineAPI engine) {
        this.engine = engine;
        active.clear();
        seen.clear();
        preparedMembers.clear();
        preparedPlayer.clear();
        prepareReserves = false;
        battleList = false;
        started = false;
        start();
    }

    /**
     * Reads the active rules. Tried in init and again on the first frames: whether the game state already
     * reads COMBAT while a campaign battle's plugins are created is not certain, and a miss there would
     * silently switch off every combat rule for the battle.
     */
    private void start() {
        if (started || engine == null) return;
        if (Global.getCurrentState() != GameState.COMBAT) return; // title screen battle, or not yet
        started = true;
        if (engine == null || !engine.isInCampaign() || engine.isInCampaignSim() || Global.getSector() == null) return;
        battleList = BattleRules.active();
        for (RuleSpec rule : RuleCatalog.all()) {
            int level = BattleRules.level(rule);
            if (level <= 0) continue;
            active.add(new Active(rule, level));
            if (rule.effect.usesEnemyMemberBuff()) prepareReserves = true;
        }
        // Every enemy fleet of the battle gets its rules again (2.2.0): ships that join later from outside the
        // reserve (arena waves) were never prepared when the encounter opened, and a battle-only list changes
        // the levels. Ships already prepared are left as they are.
        try {
            BattlePrep.prepareBattle(Global.getSector().getPlayerFleet().getBattle());
        } catch (Throwable t) {
            LOG.error("Rule Book: could not prepare the enemy fleets at the start of a battle", t);
        }
        preparePlayerReserves();
        prepareEnemyReserves();
    }

    /** Player ships not yet on the field get the battle's levels of the player-ship rules (battle-only list). */
    private void preparePlayerReserves() {
        if (!battleList || engine == null) return;
        try {
            CombatFleetManagerAPI player = engine.getFleetManager(FleetSide.PLAYER);
            if (player == null) return;
            List<FleetMemberAPI> fresh = new ArrayList<>();
            for (FleetMemberAPI member : player.getReservesCopy()) {
                if (preparedPlayer.add(member)) fresh.add(member);
            }
            if (!fresh.isEmpty()) BattleRules.preparePlayer(fresh);
        } catch (Throwable t) {
            battleList = false;
            LOG.error("Rule Book: could not prepare the player's ships for a battle rule list", t);
        }
    }

    /**
     * Ships still in the enemy reserve are not built yet, so a buff on them lands in the armor grid when
     * they deploy. Ships already on the field are left alone: rebuilding their stats mid-battle would undo
     * everything else applied to them.
     */
    private void prepareEnemyReserves() {
        if (!prepareReserves || engine == null) return;
        try {
            CombatFleetManagerAPI enemy = engine.getFleetManager(FleetSide.ENEMY);
            if (enemy == null) return;
            List<FleetMemberAPI> fresh = new ArrayList<>();
            for (FleetMemberAPI member : enemy.getReservesCopy()) {
                if (preparedMembers.add(member)) fresh.add(member);
            }
            if (!fresh.isEmpty()) BattlePrep.prepareMembers(fresh);
        } catch (Throwable t) {
            prepareReserves = false;
            LOG.error("Rule Book: could not prepare the enemy reserve, enemy armor rules are off for this battle", t);
        }
    }

    @Override
    public void advance(float amount, List<InputEventAPI> events) {
        if (!started) start();
        preparePlayerReserves();
        if (active.isEmpty() || engine == null) return;
        prepareEnemyReserves();
        if (!engine.isPaused()) {
            for (Active a : active) {
                try {
                    a.rule.effect.advanceCombat(a.rule, engine, amount, a.level, a.value);
                    a.rule.effect.processCombatInput(a.rule, engine, events, a.level, a.value);
                } catch (Throwable t) {
                    LOG.error("Rule Book: rule " + a.rule.id + " failed in combat", t);
                }
            }
        }
        for (ShipAPI ship : engine.getShips()) {
            if (!seen.add(ship)) continue;
            int owner = ship.getOwner();
            if (owner != 0 && owner != 1) continue; // hulks and neutrals
            boolean enemy = owner == 1;
            for (Active a : active) {
                try {
                    a.rule.effect.applyToShip(a.rule, ship, enemy, a.level, a.value);
                } catch (Throwable t) {
                    LOG.error("Rule Book: rule " + a.rule.id + " failed on a ship in combat", t);
                }
            }
        }
    }
}
