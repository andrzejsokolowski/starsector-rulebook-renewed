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
 * administrator who is not an AI core has every administrator skill of every installed mod (adminSkills). The skills given are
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

    /**
     * Every administrator skill the game knows, from every mod (1.8.0, author, 2026-12-08: "there are way more in the
     * modiverse and I want them all [...] I don't want repeats as well as AI-only skills like hypercognition"). Most
     * modded ones are marked npc_only, which only keeps them out of the player's own skill tree, so they count.
     * Left out: AI-core-only, deprecated and marker skills, and repeats: the same name, or another mod's copy of
     * Planetary Operations, Space Operations or Fleet Logistics (first in id order wins).
     */
    static List<String> adminSkills() {
        List<String> ids = new ArrayList<>(Global.getSettings().getSkillIds());
        java.util.Collections.sort(ids);
        java.util.Set<String> seen = new java.util.HashSet<>();
        List<String> out = new ArrayList<>();
        for (String id : ids) {
            SkillSpecAPI spec = Global.getSettings().getSkillSpec(id);
            if (spec == null || !spec.isAdminSkill()) continue;
            if (spec.hasTag("ai_core_only") || spec.hasTag("deprecated")) continue;
            boolean marker = false;
            for (String tag : spec.getTags()) if (tag != null && tag.contains("marker")) marker = true;
            if (marker) continue;
            if (!seen.add(repeatKey(id, spec.getName()))) continue;
            out.add(id);
        }
        return out;
    }

    private static final String[] SAME_SKILL = {"planetary_operations", "space_operations", "fleet_logistics"};

    private static String repeatKey(String id, String name) {
        String lower = id.toLowerCase();
        for (String same : SAME_SKILL) if (lower.endsWith(same)) return same;
        return name == null ? lower : name.trim().toLowerCase();
    }
}
