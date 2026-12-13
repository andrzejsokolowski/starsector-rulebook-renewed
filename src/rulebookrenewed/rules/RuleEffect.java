package rulebookrenewed.rules;

import java.util.List;

import com.fs.starfarer.api.campaign.BattleAPI;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.input.InputEventAPI;

import rulebookrenewed.RuleSpec;

/**
 * What a rule does. One instance per rule row, made from the class named in rules.csv. Every hook has
 * an empty default, so an effect fills in only the parts of the game it touches.
 *
 * Level counts from 1; value is the rule's number for that level from the values column, always
 * positive. Mirrored rules (a hard rule and its helpful twin) share one effect class: the rule's type
 * decides which way the number pushes, see {@link #enemySign} and {@link #playerSign}.
 */
public interface RuleEffect {

    /** Campaign side. Called on load and whenever the rule's level changes (picker, challenges, gifts). */
    default void applyCampaign(RuleSpec rule, int level, float value) {}

    /**
     * Called on load while the rule is off, when it is switched off, and when its level changes. Never on a
     * timer (2.3.1). Must be safe to call when nothing was applied.
     */
    default void unapplyCampaign(RuleSpec rule) {}

    /**
     * Campaign side, while the rule is on: every few hours of game time (RuleBookScript), so the rule reaches
     * new ships, colonies, admins and fleets, keeps its ship buffs alive and pays its monthly money. By default
     * the same as applyCampaign. Rules that are off are never called here (2.3.1, author, 2026-12-12: "only
     * apply rules when they change").
     */
    default void upkeepCampaign(RuleSpec rule, int level, float value) {
        applyCampaign(rule, level, value);
    }

    /** Called once when the player switches the rule on from off. */
    default void onSwitchedOn(RuleSpec rule, int level, float value) {}

    /** Combat side. Called once for every ship and fighter in a campaign battle, on the first frame it is on the field. */
    default void applyToShip(RuleSpec rule, ShipAPI ship, boolean enemy, int level, float value) {}

    /** Combat side, every frame of a campaign battle while the game is not paused. For auras and conditions. */
    default void advanceCombat(RuleSpec rule, CombatEngineAPI engine, float amount, int level, float value) {}

    /** Combat side, right after advanceCombat, with the frame's input events. For rules that react to a key. */
    default void processCombatInput(RuleSpec rule, CombatEngineAPI engine, List<InputEventAPI> events, int level, float value) {}

    /** Campaign side, every frame on the campaign map while the game is not paused (RuleBookScript). For timers and states that must follow the fleet closely. */
    default void advanceCampaign(RuleSpec rule, float amount, int level, float value) {}

    /** Called once after every battle the player's fleet took part in, won or lost (RuleBattleListener). */
    default void onPlayerBattleFinished(RuleSpec rule, BattleAPI battle, int level, float value) {}

    /** True for a rule no challenge can run with (Delayed Potential: its free levels would shorten one). */
    default boolean blocksChallenges() {
        return false;
    }

    /** Called by the fleet buff that MemberStatRule keeps on every ship in the player's fleet. */
    default void applyToMember(RuleSpec rule, FleetMemberAPI member, int level, float value) {}

    /** True when the rule changes enemy ships before they are built for a battle (see BattlePrep). */
    default boolean usesEnemyMemberBuff() {
        return false;
    }

    /** Called once for every fleet on the enemy side when an encounter with the player opens (BattlePrep). */
    default void prepareEnemyFleet(RuleSpec rule, CampaignFleetAPI fleet, int level, float value) {}

    /** Called by the buff BattlePrep puts on every enemy ship before a battle. */
    default void applyToEnemyMember(RuleSpec rule, FleetMemberAPI member, int level, float value) {}

    /** True when the rule changes the player's ships through a buff on their fleet members (2.2.0, BattleRules). */
    default boolean changesPlayerMembers() {
        return false;
    }

    /**
     * True when the rule's member buff changes a ship stat the fleet adds up into its totals: cargo, fuel or crew
     * capacity, or fuel use. The game adds those up before it applies buffs (FleetData.syncIfNeeded), so
     * FleetTotals applies these buffs once more just before the sum (2.4.2).
     */
    default boolean changesFleetTotals() {
        return false;
    }

    /**
     * Puts this rule at {@code level} (0 = off) on the given player ships for one battle: the player's fleet, or
     * ships made for the battle only (2.2.0, BattleRules). The campaign's own levels come back afterwards
     * through applyCampaign / unapplyCampaign.
     */
    default void applyToMembersForBattle(RuleSpec rule, List<FleetMemberAPI> members, int level, float value) {}

    static String modId(RuleSpec rule) {
        return "rbr_" + rule.id;
    }

    /** For rules about the enemy: +1 when the rule makes enemies stronger (a hard rule), -1 otherwise. */
    static float enemySign(RuleSpec rule) {
        return rule.hard ? 1f : -1f;
    }

    /** For rules about the player: +1 when the rule helps the player (a helpful rule), -1 otherwise. */
    /**
     * True when the rule is really off. RuleManager.setLevel also unapplies a rule when only its level
     * changes, so a rule that keeps a timer or a "seen" list forgets it only when this is true; otherwise
     * moving between levels would reset the timer.
     */
    static boolean isOff(RuleSpec rule) {
        return rulebookrenewed.RuleState.level(rule) <= 0;
    }

    static float playerSign(RuleSpec rule) {
        return rule.hard ? -1f : 1f;
    }
}
