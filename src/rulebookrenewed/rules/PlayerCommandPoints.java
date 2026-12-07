package rulebookrenewed.rules;

import com.fs.starfarer.api.characters.MutableCharacterStatsAPI;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.CombatFleetManagerAPI;
import com.fs.starfarer.api.combat.CombatTaskManagerAPI;

import rulebookrenewed.RuleSpec;

/**
 * The player starts battles with more (helpful) or fewer (hard) command points.
 *
 * Garbled Orders' golden level (1.7.0, the author's alternative "... and they don't regen"): no command points,
 * and the player side's command point recovery is multiplied by 0 every frame of the battle.
 */
public final class PlayerCommandPoints extends CharacterStatRule {

    @Override
    protected void modify(MutableCharacterStatsAPI stats, String id, float value, float sign, String source) {
        stats.getCommandPoints().modifyFlat(id, sign * value, source);
    }

    @Override
    protected void clear(MutableCharacterStatsAPI stats, String id) {
        stats.getCommandPoints().unmodify(id);
    }

    @Override
    public void advanceCombat(RuleSpec rule, CombatEngineAPI engine, float amount, int level, float value) {
        if (!rule.hard || !rule.isGolden(level)) return;
        CombatFleetManagerAPI manager = engine.getFleetManager(0);
        CombatTaskManagerAPI tasks = manager == null ? null : manager.getTaskManager(false);
        if (tasks != null) tasks.getCPRateModifier().modifyMult(RuleEffect.modId(rule), 0f);
    }
}
