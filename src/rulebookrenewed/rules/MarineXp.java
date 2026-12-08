package rulebookrenewed.rules;

import com.fs.starfarer.api.impl.PlayerFleetPersonnelTracker;

import rulebookrenewed.RuleSpec;

/**
 * The player's marines gain more (helpful, Drill Sergeant) or less (hard, Rookie Marines) experience from raids.
 * PlayerFleetPersonnelTracker multiplies the experience of every raid by its public static XP_PER_RAID_MULT, kept for
 * the whole game session, so the original is put back when the rule goes off, and only by the rule that changed it
 * (the off mirror is unapplied on every refresh). 1.8.0, author, 2026-12-08: "XP gain rates".
 */
public final class MarineXp implements RuleEffect {

    private static String owner;
    private static float original;

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        if (owner == null) {
            original = PlayerFleetPersonnelTracker.XP_PER_RAID_MULT;
            owner = rule.id;
        }
        PlayerFleetPersonnelTracker.XP_PER_RAID_MULT = original * Scale.mult(value, RuleEffect.playerSign(rule));
    }

    @Override
    public void unapplyCampaign(RuleSpec rule) {
        if (!rule.id.equals(owner)) return;
        PlayerFleetPersonnelTracker.XP_PER_RAID_MULT = original;
        owner = null;
    }
}
