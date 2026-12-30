/*
 * The layout, tile grids, summary lists and Confirm/Cancel flow follow UNGP_RulePickPanelPlugin from
 * Unofficial New Game Plus by Originem (fork 2.3.2), used with permission; see CREDITS.txt.
 */
package rulebookrenewed.ui;

import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.BaseCustomUIPanelPlugin;
import com.fs.starfarer.api.campaign.CustomVisualDialogDelegate.DialogCallbacks;
import com.fs.starfarer.api.ui.Alignment;
import com.fs.starfarer.api.ui.ButtonAPI;
import com.fs.starfarer.api.ui.CustomPanelAPI;
import com.fs.starfarer.api.ui.CutStyle;
import com.fs.starfarer.api.ui.LabelAPI;
import com.fs.starfarer.api.ui.PositionAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.ui.UIComponentAPI;
import com.fs.starfarer.api.util.Misc;

import rulebookrenewed.Balance;
import rulebookrenewed.ChallengeSpec;
import rulebookrenewed.Challenges;
import rulebookrenewed.Presets;
import rulebookrenewed.RuleCatalog;
import rulebookrenewed.RuleLock;
import rulebookrenewed.RuleManager;
import rulebookrenewed.RuleSpec;
import rulebookrenewed.RuleState;
import rulebookrenewed.Unlocks;

/**
 * The rule picker. Left: the category tabs (Combat, Exploration, Economy, Colonies, Fleet, Misc), each a page
 * with a grid of positive rules over a grid of negative rules, or the challenge list. Right: the rule under
 * the mouse, the picked rules, challenges whose rules are met, the totals, and Confirm / Cancel.
 *
 * Every category keeps its own budget: its negative rules pay for its positive rules, and Confirm stays off
 * while any category costs more than it gives (as in Unofficial New Game Plus, per category since 1.1.0).
 * Cheat mode, the key icon in the top corner, unlocks every rule and adds or takes away points per category.
 *
 * Picks are made on a working copy and applied on Confirm, cheat mode with them. A left click picks a rule
 * and then raises its level (past the top it is dropped); a right click lowers it. Four preset slots, kept
 * across saves, save and load whole rule sets. A rule and its mirror are never on together: picking one
 * disables the other tile. Each category takes one positive and one negative golden rule.
 */
public final class RulePickerPanel extends BaseCustomUIPanelPlugin
        implements RuleTile.Listener, ChallengeRow.Listener, CheatToggle.Listener {

    public static final Color POSITIVE = new Color(60, 235, 140);
    public static final Color NEGATIVE = new Color(255, 80, 100);
    public static final Color GOLD = new Color(255, 200, 80);

    private static final String POSITIVE_ICON = "graphics/rulebook/icons/positive_icon.png";
    private static final String NEGATIVE_ICON = "graphics/rulebook/icons/negative_icon.png";
    private static final float HEADING_H = 25f, HIDDEN_X = -30000f, TAB_ROW_H = 34f, BUDGET_ROW_H = 30f;
    private static final int TAB_RULES = 0, TAB_CHALLENGES = 1;
    private static final int[] CHEAT_STEPS = {-5, -1, 1, 5};
    /** What level I costs or gives, the most first, then the next levels, then the name. */
    private static final java.util.Comparator<RuleSpec> BY_COST = java.util.Comparator
            .comparingInt((RuleSpec r) -> -Math.abs(r.points(1)))
            .thenComparingInt(r -> -Math.abs(r.points(Math.min(2, r.topLevel()))))
            .thenComparingInt(r -> -Math.abs(r.points(Math.min(3, r.topLevel()))))
            .thenComparingInt(r -> -Math.abs(r.points(r.topLevel())))
            .thenComparing(r -> r.name);

    /** Forwards button presses from a page to the picker. */
    private final class PagePlugin extends BaseCustomUIPanelPlugin {
        @Override
        public void buttonPressed(Object buttonId) {
            RulePickerPanel.this.buttonPressed(buttonId);
        }
    }

    /** A dark box behind the warning text. */
    private final class BoxPlugin extends BaseCustomUIPanelPlugin {
        private PositionAPI p;

        @Override
        public void positionChanged(PositionAPI position) {
            p = position;
        }

        @Override
        public void renderBelow(float alphaMult) {
            if (p == null) return;
            GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GLDraw.quad(p.getX(), p.getY(), p.getWidth(), p.getHeight(), new Color(8, 10, 14), alphaMult * 0.97f);
            GLDraw.frame(p.getX(), p.getY(), p.getWidth(), p.getHeight(), Misc.getNegativeHighlightColor(), 2f, alphaMult);
            GL11.glPopAttrib();
        }

        @Override
        public void buttonPressed(Object buttonId) {
            RulePickerPanel.this.buttonPressed(buttonId);
        }
    }

    private final Map<RuleSpec, Integer> working = new HashMap<>();
    private final Challenges.Levels levels = this::level;
    private final List<RuleTile> tiles = new ArrayList<>();
    private final List<ChallengeRow> rows = new ArrayList<>();
    private final Set<String> warned = new HashSet<>();
    private final float width, height;

    private CustomPanelAPI panel;
    private DialogCallbacks callbacks;
    private PositionAPI pos;
    /** One page per category, then the challenge page. */
    private final Map<String, CustomPanelAPI> rulePages = new LinkedHashMap<>();
    private CustomPanelAPI challengePage, goldenPage, rulesHead, challengesHead, cheatBar;
    private UIRect pageRect, headRect, cheatBarRect, positiveGrid, negativeGrid, challengeList, goldenList;
    private UIRect detailRect, positiveSummary, negativeSummary, challengeSummary, reasonRect, warningRect;
    private final Map<String, LabelAPI> positiveCounts = new HashMap<>(), negativeCounts = new HashMap<>();
    private final Map<String, ButtonAPI> categoryTabs = new HashMap<>();
    private LabelAPI pointsLabel, countLabel, careerLabel, challengesHeadLabel;
    private ButtonAPI confirmBtn, rulesTab, challengesTab, presetLoad, unlockAllBtn, goldenLimitBtn, goldenToggle;
    /** The Challenges tab shows the golden level list instead of the challenges. */
    private boolean showGolden;
    private final ButtonAPI[] presetButtons = new ButtonAPI[Presets.SLOTS];
    private CheatToggle cheatToggle;
    private int presetSlot;
    private ChallengeSpec tracked;
    private RuleSpec hovered;
    private int hoveredLevel = -1, tab = TAB_RULES;
    private String category = Balance.categories().get(0);
    private boolean wasRightDown, closed;

    // Cheat mode, as it will be saved on Confirm.
    private boolean cheatOn, cheatUnlockAll, cheatNoGoldenLimit;
    private final Map<String, Integer> cheatPoints = new HashMap<>();

    public RulePickerPanel() {
        width = Global.getSettings().getScreenWidth();
        height = Global.getSettings().getScreenHeight();
    }

    public float width() {
        return width;
    }

    public float height() {
        return height;
    }

    public void init(CustomPanelAPI panel, DialogCallbacks callbacks) {
        this.panel = panel;
        this.callbacks = callbacks;
        wasRightDown = Mouse.isCreated() && Mouse.isButtonDown(1);
        for (RuleSpec rule : RuleCatalog.all()) {
            int level = RuleState.level(rule);
            if (level > 0) working.put(rule, level);
        }
        cheatOn = RuleState.cheatMode();
        cheatUnlockAll = RuleState.cheatUnlockAllStored();
        cheatNoGoldenLimit = RuleState.cheatNoGoldenLimitStored();
        cheatPoints.putAll(RuleState.cheatPointsStored());
        createContent();
        panel.addComponent(panel.createCustomPanel(width, height, new BackgroundUI(0.8f)));
    }

    private int level(RuleSpec rule) {
        Integer level = working.get(rule);
        return level == null ? 0 : level;
    }

    /** Unlocked as the working cheat mode says: earned, or every rule while "Unlock all rules" is on. */
    private boolean unlocked(RuleSpec rule) {
        return Unlocks.isEarned(rule) || (cheatOn && cheatUnlockAll);
    }

    private boolean usable(RuleSpec rule) {
        return unlocked(rule) || level(rule) > 0;
    }

    /** Cheat points that count: none while cheat mode is off. */
    private Map<String, Integer> activeCheatPoints() {
        return cheatOn ? cheatPoints : null;
    }

    private int left(String cat) {
        return Balance.left(cat, levels, activeCheatPoints());
    }

    /** The other rules of this rule's category picked at their golden level. */
    private List<RuleSpec> goldenHolders(RuleSpec rule) {
        List<RuleSpec> out = new ArrayList<>();
        for (RuleSpec other : working.keySet()) if (RuleManager.takesGoldenSlot(rule, other, levels)) out.add(other);
        return out;
    }

    /** True when the category has no free golden slot left for this rule (never with "No golden limit"). */
    private boolean goldenFull(RuleSpec rule) {
        return !(cheatOn && cheatNoGoldenLimit) && goldenHolders(rule).size() >= RuleManager.GOLDEN_SLOTS;
    }

    /** Whether the golden level can be picked here: earned, opened by cheat mode, or already picked. */
    private boolean goldenOpen(RuleSpec rule) {
        if (!rule.hasGolden()) return false;
        return Unlocks.isGoldenEarned(rule) || (cheatOn && cheatUnlockAll) || level(rule) > rule.levels;
    }

    private int maxLevel(RuleSpec rule) {
        return goldenOpen(rule) ? rule.topLevel() : rule.levels;
    }

    /** A picked rule this one can never be on with (its mirror or a conflict), or null. */
    private RuleSpec blocker(RuleSpec rule) {
        for (RuleSpec other : working.keySet()) if (RuleManager.excludes(rule, other)) return other;
        return null;
    }

    // ---- building ----

    private void createContent() {
        Color border = Misc.getDarkPlayerColor();
        UIRect[] temp;
        UIRect all = new UIRect(0, 0, width, height).shrink(20f);
        temp = all.splitHorizontallyReverse(Math.min(512f, width * 0.36f));
        UIRect left = temp[0];
        UIRect right = temp[1];

        // Left: the category header, the pages; under them the tab buttons and, as in UNGP, the presets.
        temp = left.splitVertically(0.92f, 0.08f);
        UIRect upper = temp[0];
        UIRect tabRect = temp[1].shrink(5f);
        temp = upper.splitVertically(TAB_ROW_H + BUDGET_ROW_H + 6f);
        headRect = temp[0].shrink(0f, 0f, 5f, 5f);
        pageRect = temp[1];
        buildHeader();

        tabRect.addBoarder(panel, border, 2f);
        temp = tabRect.shrink(10f).splitHorizontally(1.2f, 1.2f, 0.4f, 1f, 1f, 1f, 1f, 1f, 1f);
        rulesTab = tabButton(panel, temp[0], "Rules", "tab_rules");
        challengesTab = tabButton(panel, temp[1], "Challenges", "tab_challenges");
        for (int i = 0; i < Presets.SLOTS; i++) {
            presetButtons[i] = tabButton(panel, temp[3 + i], "Preset " + (i + 1), "preset_" + i);
        }
        presetButtons[0].setChecked(true);
        presetLoad = plainButton(panel, temp[8], "Load", "preset_load");
        plainButton(panel, temp[7], "Save", "preset_save");
        presetLoad.setEnabled(Presets.exists(presetSlot));

        for (String cat : Balance.categories()) buildRulesPage(cat);
        buildChallengesPage();
        buildGoldenPage();
        buildChallengesHead();

        // Right: detail, picked rules and challenges, totals, confirm.
        temp = right.splitVertically(0.3f, 0.55f, 0.15f);
        UIRect detail = temp[0].shrink(10f);
        UIRect middle = temp[1];
        UIRect confirm = temp[2];

        detail.addBoarder(panel, border, 2f);
        detailRect = detail.shrink(10f);

        temp = middle.splitVerticallyReverse(100f);
        UIRect summary = temp[0].shrink(10f);
        UIRect totals = temp[1].shrink(0f, 0f, 10f, 10f);
        summary.addBoarder(panel, border, 2f);
        temp = summary.splitVertically(0.6f, 0.4f);
        UIRect picked = temp[0];
        UIRect challenges = temp[1];
        temp = picked.splitHorizontally(0.5f, 0.5f);
        positiveSummary = heading(temp[0], "Positive rules", POSITIVE, border).shrink(2f, 0f);
        negativeSummary = heading(temp[1], "Negative rules", NEGATIVE, border).shrink(2f, 0f);
        challengeSummary = heading(challenges, "Challenges", GOLD, border).shrink(2f, 0f);

        totals.addBoarder(panel, border, 2f);
        UIRect totalsContent = heading(totals, "Summary", Misc.getBasePlayerColor(), border).shrink(10f, 4f);
        TooltipMakerAPI totalsTip = totalsContent.beginTooltip(panel, false);
        totalsTip.setParaOrbitronLarge();
        pointsLabel = totalsTip.addPara("", Misc.getBasePlayerColor(), 3f);
        countLabel = totalsTip.addPara("", Misc.getBasePlayerColor(), 3f);
        totalsTip.setParaFontDefault();
        careerLabel = totalsTip.addPara("", Misc.getGrayColor(), 3f);
        totalsContent.addTooltip();

        temp = confirm.splitHorizontally(0.6f, 0.4f);
        UIRect reasons = temp[0].shrink(10f);
        UIRect buttons = temp[1].shrink(10f);
        reasons.addBoarder(panel, border, 2f);
        reasonRect = heading(reasons, "Problems", Misc.getBasePlayerColor(), border).shrink(10f, 4f);
        temp = buttons.splitVertically(0.5f, 0.5f);
        UIRect confirmRect = temp[0].shrink(0f, 5f);
        TooltipMakerAPI confirmTip = confirmRect.beginTooltip(panel, false);
        confirmTip.setButtonFontOrbitron20Bold();
        confirmBtn = confirmTip.addButton("Confirm", "confirm", confirmRect.getWidth(), confirmRect.getHeight(), 0f);
        confirmRect.addTooltip();
        UIRect cancelRect = temp[1].shrink(0f, 5f);
        TooltipMakerAPI cancelTip = cancelRect.beginTooltip(panel, false);
        cancelTip.setButtonFontOrbitron20Bold();
        ButtonAPI cancel = cancelTip.addButton("Cancel", "cancel", cancelRect.getWidth(), cancelRect.getHeight(), 0f);
        cancel.setShortcut(Keyboard.KEY_ESCAPE, true);
        cancelRect.addTooltip();

        float boxW = Math.min(520f, width - 80f);
        warningRect = new UIRect((width - boxW) / 2f, height / 2f - 70f, boxW, 140f);

        showTab(TAB_RULES);
        refresh();
    }

    /**
     * The row of category tabs with the cheat mode key at its right end, and under it the budget line of
     * the shown category with the cheat controls on its right while cheat mode is on.
     */
    private void buildHeader() {
        UIRect[] temp = headRect.splitVertically(TAB_ROW_H);
        UIRect tabRow = temp[0];
        UIRect budgetRow = temp[1].shrink(6f, 0f, 0f, 0f);

        temp = tabRow.splitHorizontallyReverse(CheatToggle.SIZE + 8f);
        UIRect tabsRect = temp[0];
        UIRect keyRect = temp[1];

        // The tabs and the budget line hide with the Challenges tab.
        rulesHead = panel.createCustomPanel(headRect.getWidth(), headRect.getHeight(), new PagePlugin());
        panel.addComponent(rulesHead).inTL(headRect.getX(), headRect.getY());
        List<String> tabs = Balance.categories();
        float[] weights = new float[tabs.size()];
        java.util.Arrays.fill(weights, 1f);
        UIRect localTabs = new UIRect(0f, 0f, tabsRect.getWidth(), tabsRect.getHeight());
        UIRect[] cells = localTabs.splitHorizontally(weights);
        for (int i = 0; i < cells.length; i++) {
            String cat = tabs.get(i);
            categoryTabs.put(cat, tabButton(rulesHead, cells[i], cat, "cat_" + cat));
        }
        // The points left are in the tabs and the Summary box; this row holds only the cheat controls.
        UIRect localBudget = new UIRect(0f, budgetRow.getY() - headRect.getY(), budgetRow.getWidth(), budgetRow.getHeight());
        temp = localBudget.splitHorizontally(0.3f, 0.7f);

        // Cheat controls: "Unlock all rules", "No golden limit" and -5 -1 +1 +5 points for the shown category.
        cheatBarRect = new UIRect(budgetRow.getX() + temp[1].getX(), budgetRow.getY(), temp[1].getWidth(), budgetRow.getHeight());
        cheatBar = panel.createCustomPanel(cheatBarRect.getWidth(), cheatBarRect.getHeight(), new PagePlugin());
        panel.addComponent(cheatBar).inTL(cheatBarRect.getX(), cheatBarRect.getY());
        UIRect[] cheatCells = new UIRect(0f, 0f, cheatBarRect.getWidth(), cheatBarRect.getHeight())
                .splitHorizontally(2.2f, 2.2f, 0.8f, 0.8f, 0.8f, 0.8f);
        UIRect unlockCell = cheatCells[0].shrink(3f, 0f);
        TooltipMakerAPI unlockTip = unlockCell.beginTooltip(cheatBar, false);
        unlockAllBtn = unlockTip.addAreaCheckbox("Unlock all rules", "cheat_unlock", GOLD, Misc.scaleColorOnly(GOLD, 0.25f),
                Misc.getBrightPlayerColor(), unlockCell.getWidth(), cheatBarRect.getHeight(), 0f);
        unlockAllBtn.setChecked(cheatUnlockAll);
        unlockCell.addTooltip();
        // Several golden levels in one category (author, 2026-12-07: "ignore 1 golden rule condition").
        UIRect goldenCell = cheatCells[1].shrink(3f, 0f);
        TooltipMakerAPI goldenTip = goldenCell.beginTooltip(cheatBar, false);
        goldenLimitBtn = goldenTip.addAreaCheckbox("No golden limit", "cheat_golden", GOLD, Misc.scaleColorOnly(GOLD, 0.25f),
                Misc.getBrightPlayerColor(), goldenCell.getWidth(), cheatBarRect.getHeight(), 0f);
        goldenLimitBtn.setChecked(cheatNoGoldenLimit);
        goldenCell.addTooltip();
        for (int i = 0; i < CHEAT_STEPS.length; i++) {
            int step = CHEAT_STEPS[i];
            UIRect cell = cheatCells[i + 2].shrink(3f, 0f);
            TooltipMakerAPI tip = cell.beginTooltip(cheatBar, false);
            tip.addButton((step > 0 ? "+" : "") + step, "cheat_points_" + step, GOLD, Misc.scaleColorOnly(GOLD, 0.25f),
                    Alignment.MID, CutStyle.ALL, cell.getWidth(), cheatBarRect.getHeight(), 0f);
            cell.addTooltip();
        }

        // The key sits in the corner and stays on every tab; added last so no other panel lies over it.
        cheatToggle = new CheatToggle(this);
        CustomPanelAPI key = panel.createCustomPanel(CheatToggle.SIZE, CheatToggle.SIZE, cheatToggle);
        cheatToggle.init(key);
        panel.addComponent(key).inTL(keyRect.getX() + 8f, keyRect.getY() + (TAB_ROW_H - CheatToggle.SIZE) / 2f);
        cheatToggle.setOn(cheatOn);
    }

    /**
     * The Challenges tab's header: how many challenges or golden levels are done, and the button that switches
     * between the two lists (RBR, 2026-12-13: "the challenge screen can just have a button to "show golden rules /
     * show challenges"").
     */
    private void buildChallengesHead() {
        challengesHead = panel.createCustomPanel(headRect.getWidth(), headRect.getHeight(), new PagePlugin());
        panel.addComponent(challengesHead).inTL(HIDDEN_X, headRect.getY());
        UIRect row = new UIRect(0f, 0f, headRect.getWidth() - CheatToggle.SIZE - 8f, TAB_ROW_H);
        UIRect[] temp = row.splitHorizontallyReverse(230f);
        UIRect labelRect = temp[0].shrink(6f, 0f);
        TooltipMakerAPI tip = labelRect.beginTooltip(challengesHead, false);
        tip.setParaOrbitronLarge();
        challengesHeadLabel = tip.addPara("", Misc.getBasePlayerColor(), 7f);
        tip.setParaFontDefault();
        labelRect.addTooltip();
        goldenToggle = plainButton(challengesHead, temp[1], "Show golden levels", "toggle_golden");
    }

    private void syncChallengesHead() {
        int done = 0, total = 0;
        if (showGolden) {
            for (String cat : Balance.categories()) {
                for (RuleSpec rule : goldenRules(cat)) {
                    total++;
                    if (Unlocks.isGoldenEarned(rule)) done++;
                }
            }
        } else {
            for (ChallengeSpec spec : Challenges.all()) {
                total++;
                if (Challenges.isComplete(spec)) done++;
            }
        }
        String count = done + " / " + total;
        challengesHeadLabel.setText((showGolden ? "Golden levels earned: " : "Challenges done: ") + count);
        challengesHeadLabel.setHighlight(count);
        challengesHeadLabel.setHighlightColor(GOLD);
        goldenToggle.setText(showGolden ? "Show challenges" : "Show golden levels");
    }

    private ButtonAPI tabButton(CustomPanelAPI root, UIRect rect, String text, String id) {
        rect = rect.shrink(4f, 0f);
        TooltipMakerAPI tip = rect.beginTooltip(root, false);
        ButtonAPI button = tip.addAreaCheckbox(text, id, Misc.getBasePlayerColor(), Misc.getDarkPlayerColor(),
                Misc.getBrightPlayerColor(), rect.getWidth(), rect.getHeight(), 0f);
        rect.addTooltip();
        return button;
    }

    private ButtonAPI plainButton(CustomPanelAPI root, UIRect rect, String text, String id) {
        rect = rect.shrink(4f, 0f);
        TooltipMakerAPI tip = rect.beginTooltip(root, false);
        ButtonAPI button = tip.addButton(text, id, rect.getWidth(), rect.getHeight(), 0f);
        rect.addTooltip();
        return button;
    }

    private void selectPreset(int slot) {
        presetSlot = slot;
        for (int i = 0; i < presetButtons.length; i++) presetButtons[i].setChecked(i == slot);
        presetLoad.setEnabled(Presets.exists(slot));
    }

    private void savePreset() {
        Map<String, Integer> out = new HashMap<>();
        for (Map.Entry<RuleSpec, Integer> e : working.entrySet()) out.put(e.getKey().id, e.getValue());
        Presets.save(presetSlot, out);
        presetLoad.setEnabled(Presets.exists(presetSlot));
    }

    /** Replaces the working rules with a preset; rules that are locked or no longer exist are left out. */
    private void loadPreset() {
        Map<String, Integer> preset = Presets.load(presetSlot);
        if (preset.isEmpty()) return;
        working.clear();
        for (RuleSpec rule : RuleCatalog.all()) {
            Integer level = preset.get(rule.id);
            if (level == null || level <= 0 || !unlocked(rule)) continue;
            if (blocker(rule) != null) continue;
            int capped = Math.min(level, maxLevel(rule));
            if (rule.isGolden(capped) && goldenFull(rule)) capped = rule.levels;
            working.put(rule, capped);
        }
        tracked = null;
        refresh();
    }

    /** Puts a section heading at the top of a box and returns the space under it. */
    private UIRect heading(UIRect box, String text, Color color, Color background) {
        UIRect[] temp = box.splitVertically(HEADING_H);
        TooltipMakerAPI tip = temp[0].beginTooltip(panel, false);
        temp[0].syncPositionSize(tip.addSectionHeading(text, color, background, Alignment.MID, 0f).getPosition());
        temp[0].addTooltip();
        return temp[1];
    }

    private CustomPanelAPI newPage() {
        CustomPanelAPI page = panel.createCustomPanel(pageRect.getWidth(), pageRect.getHeight(), new PagePlugin());
        panel.addComponent(page).inTL(pageRect.getX(), pageRect.getY());
        return page;
    }

    private void buildRulesPage(String cat) {
        CustomPanelAPI page = newPage();
        rulePages.put(cat, page);
        List<RuleSpec> positive = new ArrayList<>(), negative = new ArrayList<>();
        for (RuleSpec rule : RuleCatalog.all()) {
            if (rule.section.equals(cat)) (rule.hard ? negative : positive).add(rule);
        }
        // Sorted by what level I costs or gives, the most first (1.11.0, author, 2026-12-09: "they should be sorted by
        // level 1 rule cost, always"; 1.8.0 sorted by the top level, which 1.10.0's reshaped levels scrambled). Ties go
        // by the next levels, then the name.
        positive.sort(BY_COST);
        negative.sort(BY_COST);

        UIRect[] temp = new UIRect(0, 0, pageRect.getWidth(), pageRect.getHeight()).splitVertically(0.5f, 0.5f);
        UIRect pos = grid(page, temp[0].shrink(5f), cat, "Positive rules", POSITIVE_ICON, POSITIVE, "clear_positive", positive, true);
        UIRect neg = grid(page, temp[1].shrink(5f), cat, "Negative rules", NEGATIVE_ICON, NEGATIVE, "clear_negative", negative, false);
        // Every page has the same layout, so one pair of rects serves the mouse test on all of them.
        positiveGrid = pos;
        negativeGrid = neg;
    }

    /** One titled grid of rule tiles; returns the rect of its scrolling part, in page coordinates. */
    private UIRect grid(CustomPanelAPI page, UIRect rect, String cat, String title, String icon, Color color, String clearId,
                        List<RuleSpec> rules, boolean positive) {
        UIRect[] temp = rect.splitVertically(32f);
        UIRect titleRect = temp[0];
        UIRect content = temp[1];

        TooltipMakerAPI titleTip = titleRect.beginTooltip(page, false);
        TooltipMakerAPI image = titleTip.beginImageWithText(icon, 16f);
        image.setParaOrbitronLarge();
        image.addPara(title, color, 0f);
        titleTip.addImageWithText(0f);
        LabelAPI count = titleTip.createLabel("", Color.white);
        count.setAlignment(Alignment.RMID);
        titleTip.addCustomDoNotSetPosition((UIComponentAPI) count).getPosition()
                .setSize(titleRect.getWidth() - 110f, titleRect.getHeight()).inTL(0f, 0f);
        titleTip.addButton("Clear all", clearId, Misc.getBasePlayerColor(), Misc.getDarkPlayerColor(), Alignment.MID,
                CutStyle.BL_TR, 100f, titleRect.getHeight() * 0.8f, 0f).getPosition().inTL(titleRect.getWidth() - 100f, 0f);
        titleRect.addTooltip();
        (positive ? positiveCounts : negativeCounts).put(cat, count);

        float pad = 10f, rowPad = 12f;
        int perRow = Math.max(1, (int) ((content.getWidth() - 16f) / (RuleTile.WIDTH + pad)));
        TooltipMakerAPI tip = content.beginTooltip(page, true);
        for (int i = 0; i < rules.size(); i++) {
            RuleTile tile = new RuleTile(rules.get(i), this);
            CustomPanelAPI custom = Global.getSettings().createCustom(RuleTile.WIDTH, RuleTile.HEIGHT, tile);
            tile.init(custom);
            float x = (i % perRow) * (RuleTile.WIDTH + pad);
            tip.addCustomDoNotSetPosition(custom).getPosition().inTL(x, (i / perRow) * (RuleTile.HEIGHT + rowPad));
            tiles.add(tile);
        }
        float y = ((rules.size() + perRow - 1) / perRow) * (RuleTile.HEIGHT + rowPad);
        if (rules.isEmpty()) {
            tip.addPara("None in this category.", Misc.getGrayColor(), 6f);
            y = 0f;
        }
        // Tiles take no room in the tooltip, so one spacer gives the scroller its height.
        tip.addSpacer(y + 10f);
        content.addTooltip();
        return content;
    }

    private void buildChallengesPage() {
        CustomPanelAPI page = newPage();
        challengePage = page;
        challengeList = new UIRect(0, 0, pageRect.getWidth(), pageRect.getHeight()).shrink(5f);
        float rowWidth = challengeList.getWidth() - 16f;
        TooltipMakerAPI tip = challengeList.beginTooltip(page, true);
        tip.addPara("Switch a challenge's rules on at full level while you are level %s and keep them until you reach level %s.",
                4f, Misc.getTextColor(), Misc.getHighlightColor(),
                String.valueOf(Challenges.START_LEVEL), String.valueOf(Challenges.maxLevel()));
        tip.addSpacer(8f);
        for (ChallengeSpec spec : Challenges.all()) {
            ChallengeRow row = new ChallengeRow(spec, this);
            CustomPanelAPI custom = page.createCustomPanel(rowWidth, ChallengeRow.HEIGHT, row);
            row.init(custom, rowWidth);
            tip.addCustom(custom, 0f);
            rows.add(row);
        }
        challengeList.addTooltip();
    }

    private void buildGoldenPage() {
        goldenPage = newPage();
        goldenList = new UIRect(0, 0, pageRect.getWidth(), pageRect.getHeight()).shrink(5f);
    }

    /** The rules of a category that have a golden level, in the order of that category's grids. */
    private static List<RuleSpec> goldenRules(String cat) {
        List<RuleSpec> positive = new ArrayList<>(), negative = new ArrayList<>();
        for (RuleSpec rule : RuleCatalog.all()) {
            if (rule.hasGolden() && rule.section.equals(cat)) (rule.hard ? negative : positive).add(rule);
        }
        positive.sort(BY_COST);
        negative.sort(BY_COST);
        positive.addAll(negative);
        return positive;
    }

    /**
     * Every golden level with what opens it and whether it is earned, by category (RBR, 2026-12-13: "a place where
     * all the requirements are collected [...] Doubles as a 'at a glance' check-list"). The effect of a golden level
     * stays hidden until it is open, as in the detail box.
     */
    private void fillGolden() {
        goldenList.removeLatestSubPanel();
        CustomPanelAPI sub = goldenList.createSubPanel(goldenPage, null).getPanel();
        TooltipMakerAPI tip = sub.createUIElement(goldenList.getWidth(), goldenList.getHeight(), true);
        float pad = 0f;
        for (String cat : Balance.categories()) {
            List<RuleSpec> rules = goldenRules(cat);
            if (rules.isEmpty()) continue;
            int earned = 0;
            for (RuleSpec rule : rules) if (Unlocks.isGoldenEarned(rule)) earned++;
            tip.addSectionHeading(cat + ": " + earned + " / " + rules.size() + " earned", GOLD, Misc.getDarkPlayerColor(),
                    Alignment.MID, pad);
            pad = 14f;
            for (RuleSpec rule : rules) {
                int golden = rule.topLevel();
                boolean done = Unlocks.isGoldenEarned(rule), open = goldenOpen(rule);
                TooltipMakerAPI image = tip.beginImageWithText(open ? rule.goldenIcon() : rule.icon, 36f);
                String name = open ? rule.nameFor(golden) : rule.name;
                String status = done ? "Earned" : open ? "Open" : "Locked";
                int cost = -rule.points(golden);
                String points = (cost < 0 ? "costs " : "gives ") + Math.abs(cost);
                image.addPara("%s   %s   %s", 0f, new Color[]{
                        open ? GOLD : Misc.getTextColor(),
                        done ? POSITIVE : open ? GOLD : Misc.getGrayColor(),
                        cost < 0 ? Misc.getNegativeHighlightColor() : Misc.getPositiveHighlightColor()}, name, status, points);
                // A locked level keeps its effect secret: two lines, so the list stays short.
                if (open) image.addPara(rule.describe(golden), Misc.getTextColor(), 2f);
                String source = Unlocks.goldenSource(rule);
                if (source != null) image.addPara("Unlocked by: " + source, Misc.getGrayColor(), 2f);
                String ruleSource = unlockSource(rule);
                if (!usable(rule) && ruleSource != null) {
                    image.addPara("The rule is locked. Unlocked by: " + ruleSource, Misc.getNegativeHighlightColor(), 2f);
                }
                tip.addImageWithText(6f);
            }
        }
        if (pad == 0f) tip.addPara("No rule has a golden level.", Misc.getGrayColor(), 6f);
        sub.addUIElement(tip);
    }

    private static void place(CustomPanelAPI component, UIRect where, boolean shown) {
        component.getPosition().inTL(shown ? where.getX() : HIDDEN_X, where.getY());
    }

    private void showTab(int next) {
        tab = next;
        for (Map.Entry<String, CustomPanelAPI> e : rulePages.entrySet()) {
            place(e.getValue(), pageRect, tab == TAB_RULES && e.getKey().equals(category));
        }
        place(challengePage, pageRect, tab == TAB_CHALLENGES && !showGolden);
        place(goldenPage, pageRect, tab == TAB_CHALLENGES && showGolden);
        place(challengesHead, headRect, tab == TAB_CHALLENGES);
        if (tab == TAB_CHALLENGES && showGolden) fillGolden();
        syncChallengesHead();
        place(rulesHead, headRect, tab == TAB_RULES);
        place(cheatBar, cheatBarRect, tab == TAB_RULES && cheatOn);
        rulesTab.setChecked(tab == TAB_RULES);
        challengesTab.setChecked(tab == TAB_CHALLENGES);
        for (Map.Entry<String, ButtonAPI> e : categoryTabs.entrySet()) e.getValue().setChecked(e.getKey().equals(category));
        setHovered(null, -1);
    }

    private void showCategory(String cat) {
        category = cat;
        showTab(TAB_RULES);
        refresh();
    }

    // ---- state ----

    private void refresh() {
        keepPermanent();
        int total = 0;
        for (RuleTile tile : tiles) {
            RuleSpec rule = tile.rule;
            tile.sync(level(rule), !usable(rule), blocker(rule) != null, goldenOpen(rule));
        }
        for (ChallengeRow row : rows) {
            boolean unlocked = true;
            for (ChallengeSpec.Requirement r : row.spec.requirements) unlocked &= usable(r.rule);
            row.sync(levels, unlocked);
        }
        for (String cat : Balance.categories()) {
            int positive = 0, negative = 0;
            for (Map.Entry<RuleSpec, Integer> e : working.entrySet()) {
                if (!e.getKey().section.equals(cat)) continue;
                if (e.getKey().hard) negative++;
                else positive++;
            }
            total += positive + negative;
            setCount(positiveCounts.get(cat), positive);
            setCount(negativeCounts.get(cat), negative);
            categoryTabs.get(cat).setText(cat + ": " + left(cat));
        }

        int left = left(category);
        Integer bonus = cheatOn ? cheatPoints.get(category) : null;
        String bonusText = bonus == null || bonus == 0 ? "" : (bonus > 0 ? "+" : "") + bonus;
        Color leftColor = left < 0 ? Misc.getNegativeHighlightColor() : Misc.getPositiveHighlightColor();

        pointsLabel.setText(category + ": " + left + " left");
        pointsLabel.setHighlight(String.valueOf(left));
        pointsLabel.setHighlightColor(leftColor);
        String count = String.valueOf(total);
        countLabel.setText("Rules: " + count);
        countLabel.setHighlight(count);
        countLabel.setHighlightColor(Misc.getHighlightColor());
        int net = 0;
        for (Map.Entry<RuleSpec, Integer> e : working.entrySet()) net += e.getKey().points(e.getValue());
        String career = Balance.ngpInstalled() ? "Career points " + Balance.formatMultiplier(Balance.ngpMultiplier(net)) : "";
        String cheat = bonusText.isEmpty() ? "" : "Cheat points in " + category + ": " + bonusText;
        careerLabel.setText(career.isEmpty() ? cheat : cheat.isEmpty() ? career : career + "   " + cheat);

        fillSummary(positiveSummary, false);
        fillSummary(negativeSummary, true);
        fillChallengeSummary();
        // The golden list follows cheat mode and presets while it is shown; it is built again when it is opened.
        if (tab == TAB_CHALLENGES && showGolden) fillGolden();

        boolean ok = true;
        reasonRect.removeLatestSubPanel();
        CustomPanelAPI reasonPanel = reasonRect.createSubPanel(panel, null).getPanel();
        TooltipMakerAPI reasons = reasonPanel.createUIElement(reasonRect.getWidth(), reasonRect.getHeight(), true);
        for (String cat : Balance.categories()) {
            int over = -left(cat);
            if (over <= 0) continue;
            ok = false;
            reasons.addPara("%s: over budget by %s. Add negative " + cat + " rules or drop positive ones.", 3f,
                    Misc.getNegativeHighlightColor(), Misc.getHighlightColor(), cat, String.valueOf(over));
        }
        // No Way Back (2.1.0): while the rules are locked, Confirm cannot change any of them.
        String lock = RuleLock.reason(cheatOn);
        if (lock != null) {
            if (anyChange()) ok = false;
            reasons.addPara(lock, Misc.getNegativeHighlightColor(), 3f);
        } else if (ok) {
            reasons.addPara("None", Misc.getPositiveHighlightColor(), 3f);
        }
        reasonPanel.addUIElement(reasons);
        confirmBtn.setEnabled(ok);

        updateDetail();
    }

    private void setCount(LabelAPI label, int count) {
        if (label == null) return;
        label.setText(count + " picked");
        label.setHighlight(String.valueOf(count));
        label.setHighlightColor(Misc.getHighlightColor());
    }

    private void fillSummary(UIRect rect, boolean hard) {
        rect.removeLatestSubPanel();
        CustomPanelAPI sub = rect.createSubPanel(panel, null).getPanel();
        TooltipMakerAPI tip = sub.createUIElement(rect.getWidth(), rect.getHeight(), true);
        tip.addSpacer(5f);
        for (RuleSpec rule : RuleCatalog.all()) {
            int level = level(rule);
            if (level <= 0 || rule.hard != hard) continue;
            TooltipMakerAPI image = tip.beginImageWithText(rule.iconFor(level), 32f);
            image.addPara(rule.nameFor(level) + (rule.topLevel() > 1 ? " " + rule.levelName(level) : ""), RuleTile.color(rule, level), 0f);
            image.addPara(rule.describe(level), Misc.getGrayColor(), 0f);
            tip.addImageWithText(2f);
        }
        sub.addUIElement(tip);
    }

    private void fillChallengeSummary() {
        challengeSummary.removeLatestSubPanel();
        CustomPanelAPI sub = challengeSummary.createSubPanel(panel, null).getPanel();
        TooltipMakerAPI tip = sub.createUIElement(challengeSummary.getWidth(), challengeSummary.getHeight(), true);
        tip.addSpacer(5f);
        for (ChallengeSpec spec : Challenges.all()) {
            if (!Challenges.possible(spec) || !Challenges.conditionsMet(spec, levels)) continue;
            tip.addPara(spec.name + "   " + Challenges.statusText(spec), GOLD, 3f);
            tip.addPara(spec.goalText() + ".", Misc.getGrayColor(), 0f);
        }
        sub.addUIElement(tip);
    }

    // ---- the detail box ----

    private void setHovered(RuleSpec rule, int levelToShow) {
        if (rule == hovered && levelToShow == hoveredLevel) return;
        hovered = rule;
        hoveredLevel = levelToShow;
        updateDetail();
    }

    /** What opens a rule, for the detail box; null when it needs nothing. */
    private static String unlockSource(RuleSpec rule) {
        if (rule.unlock.startsWith("challenge:")) {
            String id = rule.unlock.substring(10);
            for (ChallengeSpec spec : Challenges.all()) if (spec.id.equals(id)) return "the challenge " + spec.name;
            return "a challenge";
        }
        if (rule.achievementId() != null) return Unlocks.label(rule.achievementId());
        if (!rule.requiredMod.isEmpty()) {
            for (String id : rule.requiredMod.split("[|]")) {
                if (Global.getSettings().getModManager().isModEnabled(id.trim())) {
                    return "\"" + Global.getSettings().getModManager().getModSpec(id.trim()).getName() + "\" mod compatibility";
                }
            }
        }
        return null;
    }

    private void updateDetail() {
        detailRect.removeLatestSubPanel();
        CustomPanelAPI sub = detailRect.createSubPanel(panel, null).getPanel();
        TooltipMakerAPI tip = sub.createUIElement(detailRect.getWidth(), detailRect.getHeight(), false);
        RuleSpec rule = hovered;
        if (rule == null) {
            tip.addPara("Left click - Increase rule intensity", Misc.getGrayColor(), 0f);
            tip.addPara("Right click - Diminish rule intensity", Misc.getGrayColor(), 3f);
            if (cheatOn) tip.addPara("Cheat mode is on.", GOLD, 10f);
            sub.addUIElement(tip);
            return;
        }
        String source = unlockSource(rule);
        if (!usable(rule)) {
            tip.setParaOrbitronLarge();
            tip.addPara("[ ? ]", Misc.getGrayColor(), 0f);
            tip.setParaFontDefault();
            if (source != null) tip.addPara("Unlocked by: " + source, Misc.getTextColor(), 10f);
            sub.addUIElement(tip);
            return;
        }

        int picked = level(rule);
        int shown = hoveredLevel > 0 ? hoveredLevel : Math.max(1, picked);
        boolean on = picked > 0 || hoveredLevel > 0;
        Color color = RuleTile.color(rule, shown);
        TooltipMakerAPI image = tip.beginImageWithText(rule.iconFor(shown), 64f);
        image.setParaOrbitronLarge();
        image.addPara(rule.nameFor(shown), color, 0f);
        image.setParaFontDefault();
        String state = picked <= 0 ? "Off" : rule.isGolden(picked) ? "Golden level"
                : rule.levels > 1 ? "Level " + RuleSpec.roman(picked) + " / " + RuleSpec.roman(rule.levels) : "On";
        if (hoveredLevel > 0) state = rule.levels > 1 ? "Needed: level " + RuleSpec.roman(hoveredLevel) : "Needed";
        image.addPara(state, Misc.getGrayColor(), 4f);
        int cost = -rule.points(shown);
        if (cost != 0) {
            image.addPara((cost < 0 ? "Costs %s" : "Gives %s") + (cost == 1 || cost == -1 ? " point" : " points")
                            + " in " + rule.section, 2f,
                    Misc.getGrayColor(), cost < 0 ? Misc.getNegativeHighlightColor() : Misc.getPositiveHighlightColor(),
                    String.valueOf(Math.abs(cost)));
        }
        tip.addImageWithText(0f);

        tip.setParaInsigniaLarge();
        tip.addPara(rule.describe(shown), on ? color : Misc.getGrayColor(), 12f);
        tip.setParaFontDefault();

        RuleSpec blocked = blocker(rule);
        if (blocked != null) tip.addPara("Conflict with " + blocked.name, Misc.getNegativeHighlightColor(), 10f);
        if (rule.isPermanent()) tip.addPara(RuleState.level(rule) > 0 ? "Kept for the whole game: it cannot be lowered or switched off."
                : "Once confirmed, it stays for the whole game.", Misc.getHighlightColor(), 10f);
        if (rule.hasGolden()) {
            // The golden level: shown once it is open, otherwise only what opens it.
            if (goldenOpen(rule) && !rule.isGolden(shown)) {
                int golden = rule.topLevel(), goldenCost = -rule.points(golden);
                tip.addPara("Golden level" + (rule.goldenName().isEmpty() ? "" : ", " + rule.goldenName()) + " (" + (goldenCost < 0 ? "costs " : "gives ")
                        + Math.abs(goldenCost) + "): " + rule.describe(golden), GOLD, 10f);
            } else if (!goldenOpen(rule)) {
                String goldenSource = Unlocks.goldenSource(rule);
                tip.addPara("Golden level: [ ? ]" + (goldenSource == null ? "" : "  Unlocked by: " + goldenSource), Misc.getGrayColor(), 10f);
            }
            if (goldenFull(rule) && goldenOpen(rule) && !rule.isGolden(level(rule))) {
                StringBuilder names = new StringBuilder();
                for (RuleSpec holder : goldenHolders(rule)) names.append(names.length() == 0 ? "" : ", ").append(holder.name);
                tip.addPara("Only " + RuleManager.GOLDEN_SLOTS + " golden levels in " + rule.section + ". Picked: " + names
                        + ". Picking this one drops the first.", Misc.getNegativeHighlightColor(), 4f);
            }
        }
        if (source != null) tip.addPara("Unlocked by: " + source, Misc.getGrayColor(), 10f);
        sub.addUIElement(tip);
    }

    // ---- input ----

    private void setLevel(RuleSpec rule, int next) {
        Set<ChallengeSpec> before = holding();
        if (next <= 0) working.remove(rule);
        else {
            if (rule.isGolden(next) && !(cheatOn && cheatNoGoldenLimit)) {
                // GOLDEN_SLOTS golden levels per category: past that, the first one drops to its top normal level.
                List<RuleSpec> holders = goldenHolders(rule);
                for (int i = 0; i <= holders.size() - RuleManager.GOLDEN_SLOTS; i++) working.put(holders.get(i), holders.get(i).levels);
            }
            working.put(rule, next);
            for (RuleSpec other : new ArrayList<>(working.keySet())) if (RuleManager.excludes(rule, other)) working.remove(other);
        }
        warnAboutLost(before, rule, next > 0);
    }

    /** Challenges the working rules now satisfy that the player has a stake in. */
    private Set<ChallengeSpec> holding() {
        Set<ChallengeSpec> out = new HashSet<>();
        for (ChallengeSpec spec : Challenges.all()) {
            if (!Challenges.possible(spec) || !Challenges.conditionsMet(spec, levels)) continue;
            if (spec == tracked || Challenges.isRunning(spec)) out.add(spec);
        }
        return out;
    }

    private void warnAboutLost(Set<ChallengeSpec> before, RuleSpec rule, boolean enabling) {
        for (ChallengeSpec spec : before) {
            if (Challenges.conditionsMet(spec, levels) || !warned.add(spec.id)) continue;
            showWarning(Challenges.isRunning(spec)
                            ? "Warning: confirming this fails the challenge for this campaign"
                            : "Warning: " + (enabling ? "Enabling" : "Lowering") + " this rule will not permit you to achieve this challenge",
                    spec.name + "  -  " + rule.name);
            return;
        }
    }

    private void showWarning(String text, String detail) {
        warningRect.removeLatestSubPanel();
        CustomPanelAPI box = warningRect.createSubPanel(panel, new BoxPlugin()).getPanel();
        TooltipMakerAPI tip = box.createUIElement(warningRect.getWidth() - 30f, warningRect.getHeight() - 20f, false);
        tip.addPara(text, Misc.getNegativeHighlightColor(), 0f);
        tip.addPara(detail, Misc.getTextColor(), 8f);
        tip.addButton("OK", "warning_ok", 100f, 26f, 14f);
        box.addUIElement(tip).inTL(15f, 12f);
    }

    @Override
    public void tilePressed(RuleTile tile) {
        RuleSpec rule = tile.rule;
        int level = level(rule);
        int next = level < maxLevel(rule) ? level + 1 : 0;
        setLevel(rule, next);
        sound(rule, next > 0);
        refresh();
    }

    private void lower(RuleTile tile) {
        int level = level(tile.rule);
        if (level <= 0 || !tile.isEnabled()) return;
        setLevel(tile.rule, level - 1);
        sound(tile.rule, false);
        refresh();
    }

    private static void sound(RuleSpec rule, boolean pickup) {
        Global.getSoundPlayer().playUISound((rule.hard ? "rbr_negative_" : "rbr_positive_") + (pickup ? "pickup" : "drop"), 1f, 1f);
    }

    @Override
    public void enableRequired(ChallengeSpec spec) {
        working.clear();
        for (ChallengeSpec.Requirement r : spec.requirements) working.put(r.rule, r.level);
        tracked = spec;
        warned.remove(spec.id);
        if (!spec.requirements.isEmpty() && rulePages.containsKey(spec.requirements.get(0).rule.section)) {
            category = spec.requirements.get(0).rule.section;
        }
        showTab(TAB_RULES);
        refresh();
    }

    @Override
    public void cheatToggled() {
        cheatOn = !cheatOn;
        cheatToggle.setOn(cheatOn);
        if (!cheatOn) {
            dropUnearned();
            keepGoldenLimit();
        }
        showTab(tab);
        refresh();
    }

    /** Takes out picks that only cheat mode allowed: locked rules that were not on before the picker opened. */
    private void dropUnearned() {
        for (RuleSpec rule : new ArrayList<>(working.keySet())) {
            if (!unlocked(rule) && RuleState.level(rule) == 0) working.remove(rule);
            // A golden level only cheat mode opened, picked in this visit, drops to the top normal level.
            else if (rule.isGolden(level(rule)) && !Unlocks.isGoldenEarned(rule) && !rule.isGolden(RuleState.level(rule))
                    && !(cheatOn && cheatUnlockAll)) working.put(rule, rule.levels);
        }
    }

    /**
     * Back to GOLDEN_SLOTS golden levels per category once "No golden limit" stops counting: the ones that were
     * golden before the picker opened stay first, then the first in the book; the others drop to their top level.
     */
    private void keepGoldenLimit() {
        Map<String, Set<RuleSpec>> kept = new HashMap<>();
        for (int pass = 0; pass < 2; pass++) {
            for (RuleSpec rule : RuleCatalog.all()) {
                if (!rule.isGolden(level(rule))) continue;
                boolean before = rule.isGolden(RuleState.level(rule));
                if (pass == 0 && !before) continue;
                Set<RuleSpec> holders = kept.computeIfAbsent(rule.section, k -> new HashSet<>());
                if (holders.contains(rule)) continue;
                if (holders.size() < RuleManager.GOLDEN_SLOTS) holders.add(rule);
                else working.put(rule, rule.levels);
            }
        }
    }

    @Override
    public void buttonPressed(Object buttonId) {
        if (closed) return;
        String id = String.valueOf(buttonId);
        if (id.startsWith("preset_") && id.length() == 8 && Character.isDigit(id.charAt(7))) {
            selectPreset(id.charAt(7) - '0');
            return;
        }
        if (id.startsWith("cat_")) {
            showCategory(id.substring(4));
            return;
        }
        if (id.startsWith("cheat_points_")) {
            int step = Integer.parseInt(id.substring(13));
            cheatPoints.merge(category, step, Integer::sum);
            refresh();
            return;
        }
        switch (id) {
            case "cheat_unlock":
                cheatUnlockAll = !cheatUnlockAll;
                unlockAllBtn.setChecked(cheatUnlockAll);
                if (!cheatUnlockAll) dropUnearned();
                refresh();
                break;
            case "cheat_golden":
                cheatNoGoldenLimit = !cheatNoGoldenLimit;
                goldenLimitBtn.setChecked(cheatNoGoldenLimit);
                if (!cheatNoGoldenLimit) keepGoldenLimit();
                refresh();
                break;
            case "preset_save":
                savePreset();
                break;
            case "preset_load":
                loadPreset();
                break;
            case "tab_rules":
                showTab(TAB_RULES);
                break;
            case "tab_challenges":
                showTab(TAB_CHALLENGES);
                break;
            case "toggle_golden":
                showGolden = !showGolden;
                showTab(TAB_CHALLENGES);
                break;
            case "clear_positive":
            case "clear_negative": {
                boolean hard = id.equals("clear_negative");
                Set<ChallengeSpec> before = holding();
                RuleSpec last = null;
                for (RuleSpec rule : new ArrayList<>(working.keySet())) {
                    if (rule.hard != hard || !rule.section.equals(category)) continue;
                    working.remove(rule);
                    last = rule;
                }
                if (last != null) warnAboutLost(before, last, false);
                refresh();
                break;
            }
            case "warning_ok":
                warningRect.removeLatestSubPanel();
                break;
            case "confirm":
                apply();
                exit();
                break;
            case "cancel":
                exit();
                break;
            default:
                break;
        }
    }

    /** True when the working levels differ from the save's. */
    private boolean anyChange() {
        for (RuleSpec rule : RuleCatalog.all()) {
            if (level(rule) != RuleState.level(rule)) return true;
        }
        return false;
    }

    private void apply() {
        boolean changed = anyChange();
        // Cheat mode first: RuleManager refuses to switch on a locked rule, and "Unlock all rules" opens them.
        RuleState.setCheatMode(cheatOn);
        RuleState.setCheatUnlockAll(cheatUnlockAll);
        RuleState.setCheatNoGoldenLimit(cheatNoGoldenLimit);
        RuleState.setCheatPoints(cheatPoints);
        // One challenge check for the final set, so an in-between state cannot fail a running challenge.
        RuleManager.beginBatch();
        try {
            for (RuleSpec rule : RuleCatalog.all()) {
                if (level(rule) == 0 && RuleState.level(rule) > 0) RuleManager.setLevel(rule, 0);
            }
            for (RuleSpec rule : RuleCatalog.all()) {
                int level = level(rule);
                if (level > 0 && RuleState.level(rule) != level) RuleManager.setLevel(rule, level);
            }
        } finally {
            RuleManager.endBatch();
        }
        if (changed) RuleLock.changed();
    }

    private void exit() {
        if (closed) return;
        closed = true;
        callbacks.dismissDialog();
    }

    private boolean inside(UIRect rect, float x, float y) {
        float left = pos.getX() + pageRect.getX() + rect.getX();
        float top = pos.getY() + pos.getHeight() - pageRect.getY() - rect.getY();
        return x >= left && x <= left + rect.getWidth() && y <= top && y >= top - rect.getHeight();
    }

    @Override
    public void advance(float amount) {
        if (closed || pos == null || !Mouse.isCreated()) return;
        float scale = Global.getSettings().getScreenScaleMult();
        if (scale <= 0f) return;
        float x = Mouse.getX() / scale, y = Mouse.getY() / scale;
        boolean rightDown = Mouse.isButtonDown(1);
        boolean rightClick = rightDown && !wasRightDown;
        wasRightDown = rightDown;

        if (tab == TAB_RULES) {
            RuleTile over = null;
            // Tiles scrolled out of one grid still sit, unseen, over the other: test only the grid the mouse is in.
            Boolean hard = inside(positiveGrid, x, y) ? Boolean.FALSE : inside(negativeGrid, x, y) ? Boolean.TRUE : null;
            if (hard != null) {
                for (RuleTile tile : tiles) {
                    if (tile.rule.hard == hard && tile.rule.section.equals(category) && tile.contains(x, y)) {
                        over = tile;
                        break;
                    }
                }
            }
            if (over != null && rightClick) lower(over);
            setHovered(over == null ? null : over.rule, -1);
        } else if (!showGolden) {
            ChallengeSpec.Requirement over = null;
            if (inside(challengeList, x, y)) {
                for (ChallengeRow row : rows) {
                    over = row.requirementAt(x, y);
                    if (over != null) break;
                }
            }
            if (over == null) setHovered(null, -1);
            else setHovered(over.rule, over.level);
        }
    }

    @Override
    public void positionChanged(PositionAPI position) {
        pos = position;
    }

    @Override
    public void renderBelow(float alphaMult) {
        if (pos == null) return;
        // The plain backdrop under UNGP's animated one: dark teal at the top, black at the bottom.
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glColor4f(0.02f, 0.09f, 0.1f, alphaMult);
        GL11.glVertex2f(pos.getX(), pos.getY() + pos.getHeight());
        GL11.glVertex2f(pos.getX() + pos.getWidth(), pos.getY() + pos.getHeight());
        GL11.glColor4f(0f, 0f, 0f, alphaMult);
        GL11.glVertex2f(pos.getX() + pos.getWidth(), pos.getY());
        GL11.glVertex2f(pos.getX(), pos.getY());
        GL11.glEnd();
        GL11.glPopAttrib();
    }

    /**
     * One-time rules (RuleSpec.isPermanent, 1.8.0): back up to their confirmed level after any change in the picker
     * (a click, a cleared grid, a preset, a challenge's "Enable required rules").
     */
    private void keepPermanent() {
        for (RuleSpec rule : RuleCatalog.all()) {
            int confirmed = RuleState.level(rule);
            if (!rule.isPermanent() || confirmed <= 0 || level(rule) >= confirmed) continue;
            working.put(rule, confirmed);
            for (RuleSpec other : new ArrayList<>(working.keySet())) if (RuleManager.excludes(rule, other)) working.remove(other);
        }
    }
}
