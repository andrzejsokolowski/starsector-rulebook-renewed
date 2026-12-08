package rulebookrenewed.ui;

import java.awt.Color;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.BaseCustomUIPanelPlugin;
import com.fs.starfarer.api.graphics.SpriteAPI;
import com.fs.starfarer.api.ui.ButtonAPI;
import com.fs.starfarer.api.ui.CustomPanelAPI;
import com.fs.starfarer.api.ui.PositionAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI.TooltipCreator;
import com.fs.starfarer.api.ui.TooltipMakerAPI.TooltipLocation;
import com.fs.starfarer.api.util.Misc;

/**
 * The cheat mode switch: a small square button with a key icon in the picker's top corner ("a small icon
 * somewhere in a corner that switches on cheat mode", author, 2026-12-06).
 */
final class CheatToggle extends BaseCustomUIPanelPlugin {

    static final float SIZE = 30f;

    interface Listener {
        void cheatToggled();
    }

    private final Listener listener;
    private final SpriteAPI sprite;
    private ButtonAPI button;
    private PositionAPI p;
    private boolean on;

    CheatToggle(Listener listener) {
        this.listener = listener;
        this.sprite = Global.getSettings().getSprite(rulebookrenewed.Ids.CHEAT_ICON);
    }

    void init(CustomPanelAPI panel) {
        TooltipMakerAPI element = panel.createUIElement(SIZE, SIZE, false);
        button = element.addAreaCheckbox("", "cheat_toggle", RulePickerPanel.GOLD, Misc.scaleColorOnly(RulePickerPanel.GOLD, 0.25f),
                Misc.getBrightPlayerColor(), SIZE, SIZE, 0f);
        element.addTooltipToPrevious(new TooltipCreator() {
            @Override
            public boolean isTooltipExpandable(Object tooltipParam) {
                return false;
            }

            @Override
            public float getTooltipWidth(Object tooltipParam) {
                return 320f;
            }

            @Override
            public void createTooltip(TooltipMakerAPI tooltip, boolean expanded, Object tooltipParam) {
                tooltip.addPara("Cheat mode", RulePickerPanel.GOLD, 0f);
                tooltip.addPara("Unlock or lock all rules and golden levels, allow more than two golden levels per category, "
                        + "and add or take away points in each category.",
                        Misc.getGrayColor(), 5f);
            }
        }, TooltipLocation.BELOW, false);
        panel.addUIElement(element);
    }

    void setOn(boolean on) {
        this.on = on;
        button.setChecked(on);
    }

    @Override
    public void positionChanged(PositionAPI position) {
        p = position;
    }

    @Override
    public void render(float alphaMult) {
        if (p == null) return;
        sprite.setColor(on ? RulePickerPanel.GOLD : new Color(150, 150, 150));
        sprite.setAlphaMult(alphaMult);
        sprite.setSize(SIZE - 8f, SIZE - 8f);
        // Centred on the checkbox itself, not the panel: the element puts the checkbox a few pixels to the
        // right of the panel's corner, which left the key off centre (author, 2026-12-07: "slightly to the left").
        PositionAPI box = button != null ? button.getPosition() : p;
        sprite.renderAtCenter(box.getCenterX(), box.getCenterY());
    }

    @Override
    public void buttonPressed(Object buttonId) {
        listener.cheatToggled();
    }
}
