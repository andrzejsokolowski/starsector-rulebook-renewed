package rulebookrenewed.compat.aotd;

import java.util.HashMap;
import java.util.Map;

import com.fs.starfarer.api.Global;

import data.kaysaar.aotd.vok.scripts.research.AoTDFactionResearchManager;
import data.kaysaar.aotd.vok.scripts.research.AoTDMainResearchManager;
import data.kaysaar.aotd.vok.scripts.research.models.ResearchOption;
import data.kaysaar.aotd.vok.scripts.research.models.ResearchOptionSpec;

import rulebookrenewed.RuleSpec;
import rulebookrenewed.rules.RuleEffect;

/**
 * Research of AoTD - Vaults of Knowledge costs more (hard rule) or fewer (helpful rule) databanks and time.
 * Hard: level I doubles every research time, level II doubles the databanks too. Helpful: level I needs
 * one databank fewer, level II half (rounded up), level III none (time only).
 *
 * Only this package names Vaults of Knowledge (checkAotdIsolated); its rows need the mod (requiredMod
 * aotd_vok), so without it this class is never loaded. Vaults of Knowledge rebuilds its specs from its CSV
 * on every load (updateResearchOptionsFromSpec), so the costs are set again on every refresh from a copy
 * of the CSV values made once (getSpecsFromFiles reads the files). The spec is changed, not the option,
 * since the game's own code (and its scientists) copy the spec's databank map onto the option; then every
 * option of every faction is updated from its spec. Only the rule that changed the specs puts them back.
 */
public final class ResearchCost implements RuleEffect {

    static final String DATABANK = "research_databank";
    private static final float INSTANT = 0.01f;

    private static Map<String, Float> baseTime;
    private static Map<String, Map<String, Integer>> baseItems;
    private static String owner;
    /** Clock time the costs were last set (2.6.2). */
    private static long setAt;

    /**
     * 2.6.2: once a day, not every few hours: only a load rebuilds the specs (applyCampaign follows it), so this is for
     * technologies and factions added meanwhile.
     */
    @Override
    public void upkeepCampaign(RuleSpec rule, int level, float value) {
        if (rule.id.equals(owner) && Math.abs(Global.getSector().getClock().getElapsedDaysSince(setAt)) < 1f) return;
        applyCampaign(rule, level, value);
    }

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        AoTDMainResearchManager manager = AoTDMainResearchManager.getInstance();
        if (manager == null || !loadBase()) return;
        owner = rule.id;
        setAt = Global.getSector().getClock().getTimestamp();
        // Golden levels (1.7.0): Red Tape three times the time and databanks; Open Archives instant and free (a
        // hundredth of a day rather than none, so nothing divides by zero; no required items at all).
        boolean golden = rule.isGolden(level);
        float timeMult = rule.hard ? (golden ? 3f : 2f) : (golden ? INSTANT : 1f);
        for (Map.Entry<String, Float> entry : baseTime.entrySet()) {
            ResearchOptionSpec spec = manager.getSpecForSpecificResearch(entry.getKey());
            if (spec == null) continue;
            spec.setTimeToResearch(golden && !rule.hard ? Math.min(INSTANT, entry.getValue()) : entry.getValue() * timeMult);
            spec.setReqItemsToResearchFirst(golden && !rule.hard ? new HashMap<>() : items(baseItems.get(entry.getKey()), rule.hard, level, golden));
        }
        refreshOptions(manager);
    }

    @Override
    public void unapplyCampaign(RuleSpec rule) {
        if (!rule.id.equals(owner)) return;
        owner = null;
        AoTDMainResearchManager manager = AoTDMainResearchManager.getInstance();
        if (manager == null || baseTime == null) return;
        for (Map.Entry<String, Float> entry : baseTime.entrySet()) {
            ResearchOptionSpec spec = manager.getSpecForSpecificResearch(entry.getKey());
            if (spec == null) continue;
            spec.setTimeToResearch(entry.getValue());
            spec.setReqItemsToResearchFirst(new HashMap<>(baseItems.get(entry.getKey())));
        }
        refreshOptions(manager);
    }

    /** The CSV's databank map with this rule's change. A count of 0 is left out, not written as 0. */
    private static HashMap<String, Integer> items(Map<String, Integer> base, boolean hard, int level, boolean golden) {
        HashMap<String, Integer> result = new HashMap<>(base);
        Integer count = result.get(DATABANK);
        if (count == null || count <= 0) return result;
        int changed;
        if (hard) changed = golden ? count * 3 : level >= 2 ? count * 2 : count;
        else if (level >= 3) changed = 0;
        else if (level == 2) changed = (count + 1) / 2;
        else changed = count - 1;
        if (changed > 0) result.put(DATABANK, changed);
        else result.remove(DATABANK);
        return result;
    }

    private static void refreshOptions(AoTDMainResearchManager manager) {
        if (manager.getFactionResearchManagers() == null) return;
        for (AoTDFactionResearchManager faction : manager.getFactionResearchManagers()) {
            if (faction == null || faction.getResearchRepoOfFaction() == null) continue;
            for (ResearchOption option : faction.getResearchRepoOfFaction()) {
                if (option != null && option.getSpec() != null) option.updateFromSpec();
            }
        }
    }

    private static boolean loadBase() {
        if (baseTime != null) return true;
        Map<String, ResearchOptionSpec> specs = AoTDMainResearchManager.getSpecsFromFiles();
        if (specs == null || specs.isEmpty()) return false;
        Map<String, Float> time = new HashMap<>();
        Map<String, Map<String, Integer>> items = new HashMap<>();
        for (ResearchOptionSpec spec : specs.values()) {
            if (spec == null || spec.getId() == null) continue;
            time.put(spec.getId(), spec.getTimeToResearch());
            HashMap<String, Integer> req = spec.getReqItemsToResearchFirst();
            items.put(spec.getId(), req == null ? new HashMap<>() : new HashMap<>(req));
        }
        baseTime = time;
        baseItems = items;
        return true;
    }
}
