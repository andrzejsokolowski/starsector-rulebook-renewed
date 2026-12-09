/*
 * Based on UNGP_RulePickItemPanelPlugin from Unofficial New Game Plus by Originem (fork 2.3.2), used
 * with permission; see CREDITS.txt. Changes for Rule Book - Renewed: rule levels with pips, locked and
 * conflicting tiles, no LazyLib, no golden-rule scan line.
 */
package rulebookrenewed.ui;

import java.awt.Color;

import org.lwjgl.opengl.GL11;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.BaseCustomUIPanelPlugin;
import com.fs.starfarer.api.graphics.SpriteAPI;
import com.fs.starfarer.api.ui.Alignment;
import com.fs.starfarer.api.ui.ButtonAPI;
import com.fs.starfarer.api.ui.CustomPanelAPI;
import com.fs.starfarer.api.ui.LabelAPI;
import com.fs.starfarer.api.ui.PositionAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;

import rulebookrenewed.RuleSpec;

/**
 * One rule tile: an area checkbox with the rule's name, icon, level pips and cost. Every tile looks the
 * same: the name in the default (small) font, wrapped at word breaks into a two-line area at the top, the
 * icon at a fixed size (64 px) under it, pips and cost at the bottom (author, 2026-12-06: one font on every tile,
 * bigger icons; before 1.1.0 long names took a larger font and pushed the icon smaller).
 */
public final class RuleTile extends BaseCustomUIPanelPlugin {

    public static final float WIDTH = 112f, HEIGHT = 140f;
    /** Half the 128 px icon image, so its scanlines stay sharp (1.3.0). */
    private static final float ICON = 64f, MIN_ICON = 48f;
    /** Space above the name. */
    private static final float NAME_TOP = 6f;
    /** Distance from the tile's bottom to the top of the level pips. */
    private static final float PIPS_TOP = 27f;

    public interface Listener {
        void tilePressed(RuleTile tile);
    }

    public final RuleSpec rule;
    private final Listener listener;
    private final SpriteAPI sprite;
    /** The gold copy, drawn at the golden level; null for a rule without one. */
    private final SpriteAPI goldenSprite;
    private PositionAPI p;
    private ButtonAPI button;
    private LabelAPI name, cost;
    private int level;
    /** Distance from the tile's top to the bottom of the name. */
    private float nameBottom;
    private boolean locked, goldenOpen;

    public RuleTile(RuleSpec rule, Listener listener) {
        this.rule = rule;
        this.listener = listener;
        this.sprite = Global.getSettings().getSprite(rule.icon);
        this.goldenSprite = rule.hasGolden() ? Global.getSettings().getSprite(rule.goldenIcon()) : null;
    }

    public static Color color(RuleSpec rule) {
        return rule.hard ? RulePickerPanel.NEGATIVE : RulePickerPanel.POSITIVE;
    }

    /** Gold at the golden level, else green or red by type. */
    public static Color color(RuleSpec rule, int level) {
        return rule.isGolden(level) ? RulePickerPanel.GOLD : color(rule);
    }

    public void init(CustomPanelAPI panel) {
        Color color = color(rule);
        TooltipMakerAPI element = panel.createUIElement(WIDTH, HEIGHT, false);
        button = element.addAreaCheckbox("", rule.id, color, Misc.scaleColorOnly(color, 0.2f),
                Misc.getBrightPlayerColor(), WIDTH, HEIGHT, 0f);
        button.getPosition().setXAlignOffset(-0.5f); // an area checkbox sits one pixel off
        button.setCustomData(rule);
        button.setButtonPressedSound(null);
        panel.addUIElement(element);

        // One font for every name: the default one. Its words always fit the width, so it wraps at word
        // breaks only. The icon sits below a two-line name area, or below the name if it takes three.
        TooltipMakerAPI nameElement = panel.createUIElement(WIDTH - 8f, HEIGHT, false);
        nameElement.setParaFontDefault();
        nameElement.addSpacer(NAME_TOP);
        name = nameElement.addPara(rule.name, color, 0f);
        name.setAlignment(Alignment.MID);
        panel.addUIElement(nameElement).inTL(4f, 0f);
        float lineHeight = name.computeTextHeight("Ag");
        // The golden level's own name (Heter Iska) may be longer than the rule's.
        String longest = rule.goldenName().length() > rule.name.length() ? rule.goldenName() : rule.name;
        int lines = Math.max(2, lines(name, longest, WIDTH - 8f));
        nameBottom = NAME_TOP + lines * lineHeight + 2f;

        TooltipMakerAPI costElement = panel.createUIElement(WIDTH, 22f, false);
        costElement.setParaOrbitronLarge();
        cost = costElement.addPara("", color, 0f);
        cost.setAlignment(Alignment.MID);
        panel.addUIElement(costElement).inBL(0f, 2f);
    }

    /** How many lines the text takes when wrapped at word breaks to the width. */
    private static int lines(LabelAPI label, String text, float width) {
        int lines = 1;
        String line = "";
        for (String word : text.split(" ")) {
            String next = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && label.computeTextWidth(next) > width) {
                lines++;
                next = word;
            }
            line = next;
        }
        return lines;
    }

    /** The cost of a level the way the picker shows it: positive rules cost points, negative rules give them. */
    public static String costText(RuleSpec rule, int level) {
        int points = -rule.points(Math.max(1, level));
        return points > 0 ? "+" + points : String.valueOf(points);
    }

    /**
     * Shows the tile's state. locked: the rule is hidden; blocked: its mirror or a conflicting rule is picked;
     * goldenOpen: its golden level can be picked, so it gets a gold pip.
     */
    public void sync(int level, boolean locked, boolean blocked, boolean goldenOpen) {
        this.level = level;
        this.locked = locked;
        this.goldenOpen = goldenOpen;
        button.setChecked(level > 0);
        button.setEnabled(!locked && !blocked);
        Color color = locked || blocked ? Misc.getGrayColor() : color(rule, level);
        name.setText(locked ? "[ ? ]" : rule.nameFor(level));
        name.setColor(color);
        cost.setText(locked ? "" : costText(rule, level));
        cost.setColor(locked || blocked ? Misc.getGrayColor()
                : rule.points(1) == 0 ? Misc.getTextColor()
                : rule.hard ? Misc.getPositiveHighlightColor() : Misc.getNegativeHighlightColor());
    }

    public boolean isLocked() {
        return locked;
    }

    public boolean isEnabled() {
        return button.isEnabled();
    }

    /** True when the point (screen coordinates, y up) is on the tile. */
    public boolean contains(float x, float y) {
        return p != null && x >= p.getX() && x <= p.getX() + p.getWidth() && y >= p.getY() && y <= p.getY() + p.getHeight();
    }

    @Override
    public void positionChanged(PositionAPI position) {
        p = position;
    }

    @Override
    public void render(float alphaMult) {
        if (p == null) return;
        float cx = p.getX() + p.getWidth() * 0.5f;
        if (!locked) {
            // The icon is centred between the name area and the pips: ICON square on every tile, smaller
            // only when a name needs three lines.
            float top = p.getY() + p.getHeight() - nameBottom;
            float bottom = p.getY() + PIPS_TOP + 2f;
            float size = Math.max(MIN_ICON, Math.min(ICON, top - bottom));
            SpriteAPI icon = goldenSprite != null && rule.isGolden(level) ? goldenSprite : sprite;
            icon.setColor(button.isEnabled() ? Color.white : Color.gray);
            icon.setAlphaMult(alphaMult * (level > 0 || !button.isEnabled() ? 1f : 0.75f));
            icon.setSize(size, size);
            icon.renderAtCenter(cx, (top + bottom) * 0.5f);
        }
        int pips = rule.levels + (goldenOpen ? 1 : 0);
        if (locked || pips <= 1) return;

        // Level pips between the icon and the cost; a golden level is one more pip, gold.
        float w = 12f, h = 4f, gap = 3f;
        float total = pips * w + (pips - 1) * gap;
        float x = cx - total / 2f, y = p.getY() + PIPS_TOP - h;
        Color on = button.isEnabled() ? color(rule) : Color.gray;
        Color off = new Color(60, 66, 76);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        Color gold = button.isEnabled() ? RulePickerPanel.GOLD : Color.gray;
        for (int l = 1; l <= pips; l++) {
            boolean goldenPip = l > rule.levels;
            GLDraw.quad(x, y, w, h, l <= level ? (goldenPip ? gold : on) : (goldenPip ? Misc.scaleColorOnly(RulePickerPanel.GOLD, 0.35f) : off), alphaMult);
            x += w + gap;
        }
        GL11.glPopAttrib();
    }

    @Override
    public void buttonPressed(Object buttonId) {
        listener.tilePressed(this);
    }
}
