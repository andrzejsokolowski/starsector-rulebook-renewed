package rulebookrenewed.rules;

import rulebookrenewed.RuleSpec;

/**
 * The player's marines cost less (helpful, Volunteer Corps; at the golden level nothing) or more (hard, Hazard Pay) a
 * month: marineSalary in settings.json, which CoreScript reads each month for the marines in cargo. SettingScale
 * multiplies it with Greedy Crews / Loyal Hands, which change it too. 1.8.0, author, 2026-12-08: "marine pay".
 */
public final class MarinePay implements RuleEffect {

    private static final String[] KEYS = {"marineSalary"};

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        SettingScale.apply(KEYS, Scale.mult(value, -RuleEffect.playerSign(rule)), rule.id);
    }

    @Override
    public void unapplyCampaign(RuleSpec rule) {
        SettingScale.restore(KEYS, rule.id);
    }
}
