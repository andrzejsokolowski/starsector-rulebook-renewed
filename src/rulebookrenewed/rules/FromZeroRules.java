package rulebookrenewed.rules;

import java.util.LinkedHashMap;
import java.util.Map;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;

import rulebookrenewed.RuleSpec;

/**
 * From Zero's rules on the Oddisz's Mods tab (2.6.0; the author's grades on the review page, 2026-12-26). Made like
 * LandlordRules: the pair says what a rule changes, and it writes numbers to sector memory that From Zero 1.10.0 reads
 * (fromzero.RuleHooks). The key names are the whole contract and never change, neither mod names the other's code.
 *
 * A rule and its mirror write the same keys. The rule that wrote them is kept beside them, so the mirror that is off
 * never clears what the one that is on has set.
 */
public final class FromZeroRules implements RuleEffect {

    private static final String PREFIX = "$fz_rb_";

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        MemoryAPI m = memory();
        if (m == null) return;
        Map<String, Float> out = new LinkedHashMap<>();
        write(out, rule, level, value);
        for (String key : keys(rule)) {
            if (out.containsKey(key)) m.set(PREFIX + key, out.get(key));
            else m.unset(PREFIX + key);
        }
        m.set(ownerKey(rule), rule.id);
    }

    @Override
    public void unapplyCampaign(RuleSpec rule) {
        MemoryAPI m = memory();
        if (m == null || !rule.id.equals(m.get(ownerKey(rule)))) return;
        for (String key : keys(rule)) m.unset(PREFIX + key);
        m.unset(ownerKey(rule));
    }

    private static MemoryAPI memory() {
        return Global.getSector() == null ? null : Global.getSector().getMemoryWithoutUpdate();
    }

    private static String ownerKey(RuleSpec rule) {
        return PREFIX + "owner_" + rule.pair;
    }

    /** The keys a pair writes, without the prefix. */
    private static String[] keys(RuleSpec rule) {
        switch (rule.pair) {
            case "fz_limit": return new String[] {"frames_add", "frames_cap", "frames_nolimit"};
            case "fz_cost": return new String[] {"cost_mult"};
            case "fz_time": return new String[] {"time_mult", "one_day"};
            case "fz_gift": return new String[] {"gift_tier"};
            case "fz_research": return new String[] {"research_mult"};
            case "fz_goods": return new String[] {"research_goods_mult"};
            case "fz_open": return new String[] {"open_tiers"};
            case "fz_cores": return new String[] {"lab_core_days", "lab_cores_last", "lab_no_cores"};
            case "fz_crew": return new String[] {"crew_mult"};
            case "fz_make": return new String[] {"make_mult"};
            case "fz_gather": return new String[] {"gather_mult"};
            case "fz_forge": return new String[] {"forge_mult"};
            case "fz_quality": return new String[] {"ship_dmods", "ship_hullmods"};
            case "fz_stability": return new String[] {"stability_add", "stability_max", "stability_min"};
            case "fz_captains": return new String[] {"captain_shift", "captain_worst", "captain_best"};
            case "fz_mutiny": return new String[] {"mutiny_at"};
            case "fz_leader": return new String[] {"upgrade_mult"};
            case "fz_cabin": return new String[] {"furniture_mult"};
            default: return new String[0];
        }
    }

    /** A percent push: with hardRaises the hard rule raises the number (costs), else it lowers it (yields). */
    private static float percent(RuleSpec rule, float value, boolean hardRaises) {
        float sign = rule.hard == hardRaises ? 1f : -1f;
        return Math.max(0f, 1f + sign * value / 100f);
    }

    private static void write(Map<String, Float> out, RuleSpec rule, int level, float value) {
        boolean golden = rule.isGolden(level);
        switch (rule.pair) {
            case "fz_limit":
                if (golden) out.put(rule.hard ? "frames_cap" : "frames_nolimit", rule.hard ? value : 1f);
                else out.put("frames_add", rule.hard ? -value : value);
                break;
            case "fz_cost":
                out.put("cost_mult", percent(rule, value, true));
                break;
            case "fz_time":
                if (golden && !rule.hard) out.put("one_day", 1f);
                else out.put("time_mult", percent(rule, value, true));
                break;
            case "fz_gift":
                out.put("gift_tier", value);
                break;
            case "fz_research":
                out.put("research_mult", percent(rule, value, false));
                break;
            case "fz_goods":
                out.put("research_goods_mult", percent(rule, value, true));
                break;
            case "fz_open":
                out.put("open_tiers", value);
                break;
            case "fz_cores":
                if (golden) out.put(rule.hard ? "lab_no_cores" : "lab_cores_last", 1f);
                else out.put("lab_core_days", value);
                break;
            case "fz_crew":
                out.put("crew_mult", percent(rule, value, true));
                break;
            case "fz_make":
                out.put("make_mult", percent(rule, value, false));
                break;
            case "fz_gather":
                out.put("gather_mult", percent(rule, value, false));
                break;
            case "fz_forge":
                // "50% longer" is a speed of 1 / 1.5; "50% faster" is 1.5.
                out.put("forge_mult", rule.hard ? 1f / (1f + value / 100f) : 1f + value / 100f);
                break;
            case "fz_quality":
                out.put(rule.hard ? "ship_dmods" : "ship_hullmods", value);
                break;
            case "fz_stability":
                if (golden) out.put(rule.hard ? "stability_max" : "stability_min", value);
                else out.put("stability_add", rule.hard ? -value : value);
                break;
            case "fz_captains":
                if (golden) out.put(rule.hard ? "captain_worst" : "captain_best", 1f);
                else out.put("captain_shift", rule.hard ? -value : value);
                break;
            case "fz_mutiny":
                out.put("mutiny_at", value);
                break;
            case "fz_leader":
                out.put("upgrade_mult", percent(rule, value, true));
                break;
            case "fz_cabin":
                out.put("furniture_mult", percent(rule, value, false));
                break;
            default:
                break;
        }
    }
}
