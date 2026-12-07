package rulebookrenewed.rules;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.characters.AdminData;
import com.fs.starfarer.api.characters.MutableCharacterStatsAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.characters.SkillSpecAPI;
import com.fs.starfarer.api.campaign.econ.MarketAPI;

import rulebookrenewed.RuleSpec;

/**
 * Helpful, unlocked by growing a colony to size 6: the player can employ more administrators.
 *
 * Golden level (1.7.0, the author's alternative): any number of administrators (the value, 100), and every
 * administrator who is not an AI core has every administrator skill (skills marked as administrator skills,
 * not deprecated, not for AI cores or NPCs only: Industrial Planning in the base game). The skills given are
 * kept in the save ("person id|skill id") and taken back when the rule is below its golden level or off.
 */
public final class CharterOfGovernors extends CharacterStatRule {

    private static final String GIVEN_KEY = "rbr_charterSkills";

    @Override
    protected void modify(MutableCharacterStatsAPI stats, String id, float value, float sign, String source) {
        stats.getAdminNumber().modifyFlat(id, value, source);
    }

    @Override
    protected void clear(MutableCharacterStatsAPI stats, String id) {
        stats.getAdminNumber().unmodify(id);
    }

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        super.applyCampaign(rule, level, value);
        if (!rule.isGolden(level)) {
            takeBack();
            return;
        }
        List<String> given = given(true);
        List<String> skills = adminSkills();
        for (PersonAPI admin : admins().values()) {
            if (admin.isAICore()) continue;
            for (String skill : skills) {
                if (admin.getStats().getSkillLevel(skill) > 0f) continue;
                admin.getStats().setSkillLevel(skill, 1f);
                given.add(admin.getId() + "|" + skill);
            }
        }
    }

    @Override
    public void unapplyCampaign(RuleSpec rule) {
        super.unapplyCampaign(rule);
        takeBack();
    }

    private static void takeBack() {
        List<String> given = given(false);
        if (given == null) return;
        Map<String, PersonAPI> admins = admins();
        for (String entry : given) {
            int split = entry.indexOf('|');
            if (split <= 0) continue;
            PersonAPI admin = admins.get(entry.substring(0, split));
            if (admin != null) admin.getStats().setSkillLevel(entry.substring(split + 1), 0f);
        }
        Global.getSector().getPersistentData().remove(GIVEN_KEY);
    }

    @SuppressWarnings("unchecked")
    private static List<String> given(boolean create) {
        Map<String, Object> data = Global.getSector().getPersistentData();
        Object stored = data.get(GIVEN_KEY);
        if (stored instanceof List) return (List<String>) stored;
        if (!create) return null;
        List<String> list = new ArrayList<>();
        data.put(GIVEN_KEY, list);
        return list;
    }

    /** The player's administrators: those for hire in the list and those running colonies, by person id. */
    private static Map<String, PersonAPI> admins() {
        Map<String, PersonAPI> out = new HashMap<>();
        for (AdminData data : Global.getSector().getCharacterData().getAdmins()) {
            if (data != null && data.getPerson() != null) out.put(data.getPerson().getId(), data.getPerson());
        }
        for (MarketAPI market : Global.getSector().getEconomy().getMarketsCopy()) {
            if (!market.isPlayerOwned() || market.getAdmin() == null || market.getAdmin().isPlayer()) continue;
            out.put(market.getAdmin().getId(), market.getAdmin());
        }
        return out;
    }

    private static List<String> adminSkills() {
        List<String> out = new ArrayList<>();
        for (String id : Global.getSettings().getSkillIds()) {
            SkillSpecAPI spec = Global.getSettings().getSkillSpec(id);
            if (spec == null || !spec.isAdminSkill()) continue;
            if (spec.hasTag("deprecated") || spec.hasTag("ai_core_only") || spec.hasTag("npc_only")) continue;
            out.add(id);
        }
        return out;
    }
}
