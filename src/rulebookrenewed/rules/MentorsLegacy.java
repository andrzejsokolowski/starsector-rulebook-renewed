package rulebookrenewed.rules;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.characters.MutableCharacterStatsAPI;
import com.fs.starfarer.api.characters.OfficerDataAPI;
import com.fs.starfarer.api.impl.campaign.ids.MemFlags;
import com.fs.starfarer.api.impl.campaign.ids.Stats;

import rulebookrenewed.RuleSpec;

/**
 * Helpful: the player's officers can reach more levels.
 *
 * Golden level (since 1.8.0, author, 2026-12-08: "they get +2 elite skills limit added on top"): your officers may
 * have 2 more elite skills (OFFICER_MAX_ELITE_SKILLS_MOD, the stat Cybernetic Augmentation raises; the game's own
 * officer level-up screen reads it, so no new screen is needed). 1.5.0 to 1.7.0 instead let officers pick any
 * combat skill through $officerSkillPicksPerLevel; officers marked with MARK get that flag taken back.
 */
public final class MentorsLegacy extends CharacterStatRule {

    private static final float GOLDEN_ELITE_SKILLS = 2f;
    /** Left on officers by 1.5.0 to 1.7.0. */
    private static final String MARK = "$rbr_mentorsLegacyPicks";

    @Override
    protected void modify(MutableCharacterStatsAPI stats, String id, float value, float sign, String source) {
        stats.getDynamic().getMod(Stats.OFFICER_MAX_LEVEL_MOD).modifyFlat(id, value, source);
    }

    @Override
    protected void clear(MutableCharacterStatsAPI stats, String id) {
        stats.getDynamic().getMod(Stats.OFFICER_MAX_LEVEL_MOD).unmodify(id);
        stats.getDynamic().getMod(Stats.OFFICER_MAX_ELITE_SKILLS_MOD).unmodify(id);
    }

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        super.applyCampaign(rule, level, value);
        unmarkOfficers();
        MutableCharacterStatsAPI stats = Global.getSector().getPlayerStats();
        if (stats == null) return;
        String id = RuleEffect.modId(rule);
        if (rule.isGolden(level)) stats.getDynamic().getMod(Stats.OFFICER_MAX_ELITE_SKILLS_MOD).modifyFlat(id, GOLDEN_ELITE_SKILLS, rule.name);
        else stats.getDynamic().getMod(Stats.OFFICER_MAX_ELITE_SKILLS_MOD).unmodify(id);
    }

    @Override
    public void unapplyCampaign(RuleSpec rule) {
        super.unapplyCampaign(rule);
        unmarkOfficers();
    }

    /** Takes back the skill picks flag that 1.5.0 to 1.7.0 gave. */
    private static void unmarkOfficers() {
        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        if (fleet == null) return;
        for (OfficerDataAPI officer : fleet.getFleetData().getOfficersCopy()) {
            if (officer.getPerson() == null) continue;
            MemoryAPI memory = officer.getPerson().getMemoryWithoutUpdate();
            if (!memory.contains(MARK)) continue;
            memory.unset(MemFlags.OFFICER_SKILL_PICKS_PER_LEVEL);
            memory.unset(MARK);
        }
    }
}
