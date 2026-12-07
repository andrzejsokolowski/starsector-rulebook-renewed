package rulebookrenewed.rules;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.FleetDataAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.characters.MutableCharacterStatsAPI;
import com.fs.starfarer.api.characters.OfficerDataAPI;
import com.fs.starfarer.api.impl.campaign.ids.MemFlags;
import com.fs.starfarer.api.impl.campaign.ids.Stats;

import rulebookrenewed.RuleSpec;

/**
 * Helpful: the player's officers can reach more levels.
 * Golden level (1.5.0): every officer of the player's may also pick any combat skill when leveling up.
 * OfficerLevelupPluginImpl offers as many skills as the officer's memory flag
 * $officerSkillPicksPerLevel says (the game sets 10 for one special officer); PICKS covers every skill.
 * Officers that got the flag from this rule are marked, so the flag is taken back only from them.
 */
public final class MentorsLegacy extends CharacterStatRule {

    private static final int PICKS = 100;
    private static final String MARK = "$rbr_mentorsLegacyPicks";

    @Override
    protected void modify(MutableCharacterStatsAPI stats, String id, float value, float sign, String source) {
        stats.getDynamic().getMod(Stats.OFFICER_MAX_LEVEL_MOD).modifyFlat(id, value, source);
    }

    @Override
    protected void clear(MutableCharacterStatsAPI stats, String id) {
        stats.getDynamic().getMod(Stats.OFFICER_MAX_LEVEL_MOD).unmodify(id);
    }

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        super.applyCampaign(rule, level, value);
        markOfficers(rule.isGolden(level));
    }

    @Override
    public void unapplyCampaign(RuleSpec rule) {
        super.unapplyCampaign(rule);
        markOfficers(false);
    }

    private static void markOfficers(boolean on) {
        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        if (fleet == null) return;
        FleetDataAPI data = fleet.getFleetData();
        for (OfficerDataAPI officer : data.getOfficersCopy()) {
            if (officer.getPerson() == null || officer.getPerson().isAICore()) continue;
            MemoryAPI memory = officer.getPerson().getMemoryWithoutUpdate();
            if (on && !memory.contains(MemFlags.OFFICER_SKILL_PICKS_PER_LEVEL)) {
                memory.set(MemFlags.OFFICER_SKILL_PICKS_PER_LEVEL, PICKS);
                memory.set(MARK, true);
            } else if (!on && memory.contains(MARK)) {
                memory.unset(MemFlags.OFFICER_SKILL_PICKS_PER_LEVEL);
                memory.unset(MARK);
            }
        }
    }
}
