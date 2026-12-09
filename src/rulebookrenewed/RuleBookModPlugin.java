package rulebookrenewed;

import com.fs.starfarer.api.BaseModPlugin;
import com.fs.starfarer.api.Global;

/** Loads the rule list at startup and wires the Rule Book into every save. */
public final class RuleBookModPlugin extends BaseModPlugin {

    @Override
    public void onApplicationLoad() {
        AchievementsVersion.require();
        RuleCatalog.load();
        Challenges.load();
        loadIcon(Ids.BOOK_ICON);
        loadIcon(Ids.CHEAT_ICON);
        for (RuleSpec rule : RuleCatalog.all()) {
            loadIcon(rule.icon);
            if (rule.hasGolden()) loadIcon(rule.goldenIcon());
        }
    }

    private static void loadIcon(String path) {
        try {
            Global.getSettings().loadTexture(path);
        } catch (Exception ignored) {
            // A missing icon only shows as blank; the build checks every path.
        }
    }

    @Override
    public void onNewGameAfterTimePass() {
        RuleState.setPickerPending(true);
    }

    @Override
    public void onGameLoad(boolean newGame) {
        Challenges.dropOldState();
        RuleBookIntel.ensure();
        RuleBookAbility.give();
        Global.getSector().addTransientScript(new RuleBookScript());
        Global.getSector().addTransientListener(new RuleBattleListener());
        // Applies this save's rules and undoes the last save's (Ludd's Song changes a game-wide value).
        Unlocks.migrate();
        RuleManager.cleanRetired();
        RuleManager.reshapeLevels();
        RuleManager.refreshAll();
        achievementsrenewed.api.Achievements.check();
        Challenges.check();
    }
}
