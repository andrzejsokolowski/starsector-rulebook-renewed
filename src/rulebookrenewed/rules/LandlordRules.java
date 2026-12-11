package rulebookrenewed.rules;

import java.util.LinkedHashMap;
import java.util.Map;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;

import rulebookrenewed.RuleSpec;

/**
 * The Landlordsector tab (1.9.0, RBR-37; author, 2026-12-08: "put it into a separate category that exists only if
 * the mod is installed alongside rulebook renewed"; his grades on the review page, 2026-12-09). Every rule of the
 * tab uses this class; its pair says what it changes. It writes sector memory keys that Landlordsector 1.17.0 reads
 * (landlordsector.RuleHooks): the keys are the whole contract, neither mod names the other's code.
 *
 * 2.3.0 adds the construction pairs (lls_build_*), read by Landlordsector 2.0.0; RuleCatalog hides them with an
 * older Landlordsector.
 *
 * A hard rule and its mirror write the same keys. The rule that wrote them is kept beside them, so the mirror that
 * is off never clears what the one that is on has set (refresh unapplies off rules in catalog order).
 */
public final class LandlordRules implements RuleEffect {

    private static final String PREFIX = "$lls_rb_";

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        MemoryAPI m = memory();
        if (m == null) return;
        Map<String, Object> out = new LinkedHashMap<>();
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
            case "lls_rent": return new String[] {"rentMult"};
            case "lls_wear": return new String[] {"wearMult"};
            case "lls_repair": return new String[] {"repairMult"};
            case "lls_renovation": return new String[] {"renovationMult"};
            case "lls_events": return new String[] {"badEventMult"};
            case "lls_traits": return new String[] {"badTraitMult", "onlyBadTraits"};
            case "lls_applicants": return new String[] {"applicantMult", "applicantEveryDay"};
            case "lls_happiness": return new String[] {"happinessAdd", "happinessMin", "happinessMax", "happinessLabel"};
            case "lls_value": return new String[] {"valueDrift", "valueMin", "valueMax"};
            case "lls_interest": return new String[] {"interestMult"};
            case "lls_homes": return new String[] {"homesAdd", "homesCap", "noHomeLimit"};
            case "lls_build_cost": return new String[] {"buildCostMult"};
            case "lls_build_time": return new String[] {"buildTimeMult"};
            case "lls_build_flaws": return new String[] {"buildFlawMult"};
            default: return new String[0];
        }
    }

    /** A percent push: the hard rule raises the number (Shoddy Builds: wear +20%), the helpful one lowers it. */
    private static float percent(RuleSpec rule, float value, boolean hardRaises) {
        float sign = rule.hard == hardRaises ? 1f : -1f;
        return Math.max(0f, 1f + sign * value / 100f);
    }

    private static void write(Map<String, Object> out, RuleSpec rule, int level, float value) {
        boolean golden = rule.isGolden(level);
        switch (rule.pair) {
            case "lls_rent":
                // Rent Control lowers rent (golden: 90% less), Hot Market raises it (golden: doubled).
                out.put("rentMult", percent(rule, value, false));
                break;
            case "lls_wear":
                out.put("wearMult", percent(rule, value, true));
                break;
            case "lls_repair":
                out.put("repairMult", percent(rule, value, true));
                break;
            case "lls_renovation":
                out.put("renovationMult", percent(rule, value, true));
                break;
            case "lls_events":
                out.put("badEventMult", percent(rule, value, true));
                break;
            case "lls_traits":
                if (rule.hard && golden) out.put("onlyBadTraits", Boolean.TRUE);
                else out.put("badTraitMult", percent(rule, value, true));
                break;
            case "lls_applicants":
                if (!rule.hard && golden) out.put("applicantEveryDay", Boolean.TRUE);
                else out.put("applicantMult", percent(rule, value, false));
                break;
            case "lls_happiness":
                out.put("happinessLabel", rule.nameFor(level));
                if (golden) out.put(rule.hard ? "happinessMax" : "happinessMin", value);
                else out.put("happinessAdd", rule.hard ? -value : value);
                break;
            case "lls_value":
                // Golden: 10% a month, and the value may go past the usual 70% to 140% (half / twice the base).
                out.put("valueDrift", (rule.hard ? -value : value) / 100f);
                if (golden) out.put(rule.hard ? "valueMin" : "valueMax", rule.hard ? 0.5f : 2f);
                break;
            case "lls_interest":
                out.put("interestMult", percent(rule, value, true));
                break;
            case "lls_homes":
                if (golden && rule.hard) out.put("homesCap", 1f);
                else if (golden) out.put("noHomeLimit", Boolean.TRUE);
                else out.put("homesAdd", rule.hard ? -value : value);
                break;
            // 2.3.0, construction (Landlordsector 2.0.0; author: rules to "improve or detriment built housing time,
            // cost, trait rolls"). The golden levels are the same push: x3 for the hard rules, 90% less for Bulk
            // Materials and Prefab Kits, 0 for Building Codes (homes you build never get a bad house trait).
            case "lls_build_cost":
                out.put("buildCostMult", percent(rule, value, true));
                break;
            case "lls_build_time":
                out.put("buildTimeMult", percent(rule, value, true));
                break;
            case "lls_build_flaws":
                out.put("buildFlawMult", percent(rule, value, true));
                break;
            default:
                break;
        }
    }
}
