package rulebookrenewed;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONObject;

import com.fs.starfarer.api.Global;

import rulebookrenewed.rules.RuleEffect;

/**
 * Every rule the game can offer, read once at startup from data/config/rulebook/rules.csv (merged over
 * all mods, so another mod can add rows). Rules whose required mod is missing are left out entirely,
 * and their effect class is never loaded.
 */
public final class RuleCatalog {

    private static final Logger LOG = Global.getLogger(RuleCatalog.class);
    private static final Map<String, RuleSpec> RULES = new LinkedHashMap<>();
    /**
     * Rows marked retired: rules taken out of the book whose changes stay in a save (market, fleet or
     * character modifiers). Never offered or applied; RuleManager.cleanRetired takes their changes out.
     */
    private static final List<RuleSpec> RETIRED = new ArrayList<>();

    private RuleCatalog() {}

    public static void load() {
        RULES.clear();
        RETIRED.clear();
        List<RuleSpec> loaded = new ArrayList<>();
        try {
            JSONArray rows = Global.getSettings().getMergedSpreadsheetDataForMod("id", Ids.RULES_CSV, Ids.MOD_ID);
            for (int i = 0; i < rows.length(); i++) {
                JSONObject row = rows.getJSONObject(i);
                String id = str(row, "id");
                if (id.isEmpty() || id.startsWith("#")) continue;
                try {
                    RuleSpec spec = parse(row, id);
                    if (spec != null) (str(row, "retired").equalsIgnoreCase("true") ? RETIRED : loaded).add(spec);
                } catch (Throwable t) {
                    LOG.error("Rule Book: rule " + id + " could not be read and is left out", t);
                }
            }
        } catch (Throwable t) {
            LOG.error("Rule Book: could not read " + Ids.RULES_CSV, t);
        }
        // Sections in the order of their first rule; inside one, mirrored rules sit together: pairs in the
        // order of their first rule, hard before helpful.
        Map<String, Float> sectionOrder = new LinkedHashMap<>();
        Map<String, Float> pairOrder = new LinkedHashMap<>();
        for (RuleSpec r : loaded) {
            sectionOrder.merge(r.section, r.order, Math::min);
            pairOrder.merge(r.pair, r.order, Math::min);
        }
        loaded.sort(Comparator.comparingDouble((RuleSpec r) -> sectionOrder.get(r.section))
                .thenComparing(r -> r.section)
                .thenComparingDouble(r -> pairOrder.get(r.pair))
                .thenComparing(r -> r.pair)
                .thenComparing(r -> !r.hard)
                .thenComparingDouble(r -> r.order)
                .thenComparing(r -> r.name));
        for (RuleSpec spec : loaded) RULES.put(spec.id, spec);
        // Conflicts work both ways, and only between rules that are in the book.
        for (RuleSpec spec : loaded) {
            spec.conflicts.removeIf(other -> !RULES.containsKey(other));
            for (String other : spec.conflicts) RULES.get(other).conflicts.add(spec.id);
        }
        LOG.info("Rule Book: " + RULES.size() + " rules loaded");
    }

    private static RuleSpec parse(JSONObject row, String id) {
        String requiredMod = str(row, "requiredMod");
        if (!anyModEnabled(requiredMod)) return null;
        // 2.3.0: the construction rules need Landlordsector 2.0.0, the first one that builds homes and reads their keys.
        if (str(row, "pair").startsWith("lls_build_") && !modAtLeast("landlordsector", 2, 0)) return null;
        // 2.6.3: how strong captains' effects are is read by From Zero 1.15.0; before 1.14.0 captains had grades instead.
        if (str(row, "pair").equals("fz_captains") && !modAtLeast("from_zero", 1, 15)) return null;

        String type = str(row, "type").toLowerCase();
        boolean hard;
        if (type.equals("negative") || type.equals("hard")) hard = true;
        else if (type.equals("positive") || type.equals("helpful")) hard = false;
        else throw new IllegalArgumentException("type must be positive or negative");
        String[] pointTexts = str(row, "points").split("[|]");
        String[] valueTexts = str(row, "values").split("[|]");
        int levels = Integer.parseInt(str(row, "levels"));
        if (levels < 1 || levels > RuleSpec.MAX_LEVELS) throw new IllegalArgumentException("levels must be 1 to " + RuleSpec.MAX_LEVELS);
        // A golden level is one more entry after the normal levels.
        String goldenUnlock = str(row, "goldenUnlock");
        int top = goldenUnlock.isEmpty() ? levels : levels + 1;
        if (pointTexts.length != top || valueTexts.length != top)
            throw new IllegalArgumentException("points and values need one entry per level, golden level included");
        int[] points = new int[top];
        for (int i = 0; i < top; i++) {
            valueTexts[i] = valueTexts[i].trim();
            points[i] = Integer.parseInt(pointTexts[i].trim());
        }

        String effectClass = str(row, "effect");
        Object effect = Global.getSettings().getInstanceOfScript(effectClass);
        if (!(effect instanceof RuleEffect)) throw new IllegalArgumentException(effectClass + " is not a rule effect");

        String icon = str(row, "icon");
        if (icon.isEmpty()) icon = Ids.BOOK_ICON;
        String orderText = str(row, "order");
        float order = orderText.isEmpty() ? 1000f : Float.parseFloat(orderText);

        String pair = str(row, "pair");
        String section = Balance.renamed(str(row, "section"));
        RuleSpec spec = new RuleSpec(id, str(row, "name"), hard, levels, points, valueTexts, requiredMod, str(row, "unlock"), icon,
                str(row, "description"), goldenUnlock, str(row, "goldenText"), order, pair.isEmpty() ? id : pair,
                // A rule from another mod with a category the picker has no tab for goes to Exploration.
                Balance.ALL_CATEGORIES.contains(section) ? section : Balance.legacyCategory(section), (RuleEffect) effect);
        for (String other : str(row, "conflicts").split("[|]")) if (!other.trim().isEmpty()) spec.conflicts.add(other.trim());
        spec.permanent = str(row, "permanent").equalsIgnoreCase("true");
        spec.goldenName = str(row, "goldenName");
        spec.reshape = str(row, "reshape");
        return spec;
    }


    /** True when the column is empty or names (with | between them) at least one enabled mod. */
    public static boolean anyModEnabled(String mods) {
        if (mods == null || mods.trim().isEmpty()) return true;
        for (String mod : mods.split("[|]")) {
            if (!mod.trim().isEmpty() && Global.getSettings().getModManager().isModEnabled(mod.trim()) && recentEnough(mod.trim())) return true;
        }
        return false;
    }

    /**
     * Mods whose rules need a version that reads them (1.9.0): Landlordsector 1.17.0 is the first that reads the
     * rules about homes, and From Zero 1.10.0 (2.6.0) the first that reads its own, so with an older one those rules
     * stay hidden instead of doing nothing.
     */
    private static boolean recentEnough(String mod) {
        if ("landlordsector".equals(mod)) return modAtLeast(mod, 1, 17);
        if ("from_zero".equals(mod)) return modAtLeast(mod, 1, 10);
        return true;
    }

    /** True when the installed mod is at least this version, or when its version cannot be read. */
    private static boolean modAtLeast(String mod, int major, int minor) {
        try {
            com.fs.starfarer.api.ModSpecAPI spec = Global.getSettings().getModManager().getModSpec(mod);
            return spec == null || AchievementsVersion.atLeast(spec.getVersion(), major, minor);
        } catch (Throwable t) {
            return true;
        }
    }

    /** The bundled org.json returns the string "null" for a JSON null, so check isNull first. */
    private static String str(JSONObject row, String key) {
        if (!row.has(key) || row.isNull(key)) return "";
        String value = row.optString(key, "").trim();
        return value.equals("null") ? "" : value;
    }

    public static RuleSpec get(String id) {
        return RULES.get(id);
    }

    public static List<RuleSpec> all() {
        return Collections.unmodifiableList(new ArrayList<>(RULES.values()));
    }

    /** Rules taken out of the book, kept only to undo their changes in old saves. */
    public static List<RuleSpec> retired() {
        return Collections.unmodifiableList(new ArrayList<>(RETIRED));
    }

    public static List<RuleSpec> ofType(boolean hard) {
        List<RuleSpec> out = new ArrayList<>();
        for (RuleSpec r : RULES.values()) if (r.hard == hard) out.add(r);
        return out;
    }
}
