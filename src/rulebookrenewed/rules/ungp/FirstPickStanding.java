package rulebookrenewed.rules.ungp;

import java.util.Map;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.FactionAPI;
import com.fs.starfarer.api.campaign.RepLevel;

import rulebookrenewed.RuleSpec;
import rulebookrenewed.rules.RuleEffect;

/**
 * Shared by Tachyon Labour and Full of Company: the first time the rule is switched on in a save, the
 * player's standing with some factions is set to a level. Nothing is taken back when it is switched off.
 * Golden level (1.5.0): the standing with goldenFactions() can never fall to Hostile; every refresh lifts
 * it back to Inhospitable. Fleets that a quest makes hostile on their own stay hostile.
 */
abstract class FirstPickStanding implements RuleEffect {

    protected abstract String[] factions();

    protected abstract RepLevel standing();

    /** The factions the golden level keeps from turning hostile. */
    protected String[] goldenFactions() {
        return factions();
    }

    @Override
    public void onSwitchedOn(RuleSpec rule, int level, float value) {
        Map<String, Object> data = Global.getSector().getPersistentData();
        String key = RuleEffect.modId(rule) + "_done";
        if (!data.containsKey(key)) {
            data.put(key, Boolean.TRUE);
            for (String faction : factions()) {
                if (Global.getSector().getFaction(faction) != null) {
                    Global.getSector().getPlayerFaction().setRelationship(faction, standing());
                }
            }
        }
        applyCampaign(rule, level, value);
    }

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        if (!rule.isGolden(level)) return;
        FactionAPI player = Global.getSector().getPlayerFaction();
        for (String id : goldenFactions()) {
            FactionAPI faction = Global.getSector().getFaction(id);
            if (faction != null && faction.isHostileTo(player)) {
                player.setRelationship(id, -RepLevel.INHOSPITABLE.getMax());
            }
        }
    }
}
