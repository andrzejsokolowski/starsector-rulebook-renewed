package rulebookrenewed.rules;

import com.fs.starfarer.api.combat.MutableShipStatsAPI;

/**
 * Ships in the player's fleet have more (helpful) or less (hard) armor, a percent of each ship's own armor.
 */
public final class PlayerArmor extends MemberStatRule {

    @Override
    protected void modify(MutableShipStatsAPI stats, String id, float value, float sign, String source) {
        // Thin Plating's golden level (100) takes all armor; normal levels stop at -95%.
        stats.getArmorBonus().modifyPercent(id, value >= 100f && sign < 0f ? -100f : Math.max(-95f, sign * value), source);
    }
}
