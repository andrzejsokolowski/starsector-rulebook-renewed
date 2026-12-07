package rulebookrenewed.rules;

import java.awt.Color;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import org.lwjgl.opengl.GL11;
import org.lwjgl.util.vector.Vector2f;

import com.fs.starfarer.api.combat.BaseCombatLayeredRenderingPlugin;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.CombatEngineLayers;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ViewportAPI;

import rulebookrenewed.RuleSpec;

/**
 * Fluff: every ship destroyed in a campaign battle bursts into coloured sparks, more for bigger hulls.
 * No effect on the fight. Each wreck bursts once; the pieces it breaks into do not.
 *
 * Golden level (1.7.0, the author's alternative): fireworks three times bigger (sparks three times as large and as
 * far, twice as many) and a blinding white flash over the whole screen, stronger for bigger hulls. Drawn by this
 * rule, so it shows whatever the game's own explosion flash setting is.
 */
public final class Fireworks implements RuleEffect {

    private static final String KEY = "rbr_fireworks";
    private static final Random RANDOM = new Random();
    private static final float GOLDEN_SCALE = 3f;

    @Override
    @SuppressWarnings("unchecked")
    public void advanceCombat(RuleSpec rule, CombatEngineAPI engine, float amount, int level, float value) {
        Set<ShipAPI> done = (Set<ShipAPI>) engine.getCustomData().get(KEY);
        if (done == null) {
            done = new HashSet<>();
            engine.getCustomData().put(KEY, done);
            // Wrecks already on the field when the rule starts watching do not burst.
            for (ShipAPI ship : engine.getShips()) if (ship.isHulk()) done.add(ship);
            return;
        }
        boolean golden = rule.isGolden(level);
        for (ShipAPI ship : engine.getShips()) {
            if (!ship.isHulk() || ship.isFighter() || ship.isPiece() || !done.add(ship)) continue;
            burst(engine, ship, golden ? GOLDEN_SCALE : 1f);
            if (golden) engine.addLayeredRenderingPlugin(new Flash(flashStrength(ship)));
        }
    }

    private static void burst(CombatEngineAPI engine, ShipAPI ship, float scale) {
        int size = ship.getHullSize() == null ? 1 : Math.max(1, ship.getHullSize().ordinal() - 1);
        int sparks = (int) ((30 + 25 * size) * (scale > 1f ? 2f : 1f));
        float speed = (120f + 60f * size) * scale;
        Vector2f center = ship.getLocation();
        for (int i = 0; i < sparks; i++) {
            float angle = RANDOM.nextFloat() * (float) (Math.PI * 2.0);
            float v = speed * (0.4f + RANDOM.nextFloat() * 0.6f);
            Vector2f velocity = new Vector2f((float) Math.cos(angle) * v, (float) Math.sin(angle) * v);
            Color color = Color.getHSBColor(RANDOM.nextFloat(), 0.75f, 1f);
            engine.addHitParticle(new Vector2f(center), velocity, (8f + RANDOM.nextFloat() * 10f) * scale, 1f,
                    0.8f + RANDOM.nextFloat() * 1.2f, color);
        }
        if (scale > 1f) {
            engine.addSmoothParticle(new Vector2f(center), new Vector2f(), ship.getCollisionRadius() * 6f, 1f, 0.6f, Color.WHITE);
        }
    }

    private static float flashStrength(ShipAPI ship) {
        if (ship.getHullSize() == null) return 0.35f;
        switch (ship.getHullSize()) {
            case CAPITAL_SHIP: return 0.9f;
            case CRUISER: return 0.7f;
            case DESTROYER: return 0.5f;
            default: return 0.35f;
        }
    }

    /** A white quad over the whole view that fades out in SECONDS. */
    private static final class Flash extends BaseCombatLayeredRenderingPlugin {
        private static final float SECONDS = 0.6f;
        private final float strength;
        private float elapsed;

        Flash(float strength) {
            super(CombatEngineLayers.JUST_BELOW_WIDGETS);
            this.strength = strength;
        }

        @Override
        public void advance(float amount) {
            elapsed += amount;
        }

        @Override
        public boolean isExpired() {
            return elapsed >= SECONDS;
        }

        @Override
        public float getRenderRadius() {
            return 1000000f;
        }

        @Override
        public void render(CombatEngineLayers layer, ViewportAPI viewport) {
            float alpha = strength * (1f - elapsed / SECONDS) * viewport.getAlphaMult();
            if (alpha <= 0.01f) return;
            float x = viewport.getLLX(), y = viewport.getLLY();
            float w = viewport.getVisibleWidth(), h = viewport.getVisibleHeight();
            GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            GL11.glColor4f(1f, 1f, 1f, alpha);
            GL11.glBegin(GL11.GL_QUADS);
            GL11.glVertex2f(x, y);
            GL11.glVertex2f(x + w, y);
            GL11.glVertex2f(x + w, y + h);
            GL11.glVertex2f(x, y + h);
            GL11.glEnd();
            GL11.glPopAttrib();
        }
    }
}
