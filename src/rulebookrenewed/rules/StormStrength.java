package rulebookrenewed.rules;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.lwjgl.util.vector.Vector2f;

import com.fs.starfarer.api.EveryFrameScript;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.impl.campaign.terrain.HyperStormBoost;
import com.fs.starfarer.api.impl.campaign.terrain.HyperspaceTerrainPlugin;
import com.fs.starfarer.api.util.Misc;

import rulebookrenewed.RuleSpec;

/**
 * Raging Storms (hard): hyperspace storm strikes do more damage. HyperspaceTerrainPlugin keeps the strike
 * strength in public static fields for the whole game session, so the originals are put back whenever
 * the rule is off. Only the rule that changed them may put them back: Calm Currents shares this class and
 * is unapplied on every refresh while Raging Storms is on.
 *
 * Calm Currents (helpful): the player's fleet takes no storm damage. The storm only strikes a fleet that
 * has no strike timeout in its memory (HyperspaceTerrainPlugin.applyStormStrikes), so the rule keeps that
 * timeout set on the player's fleet. The statics are left alone: STORM_MAX_STRIKE_DAMAGE also caps
 * campaign explosions and pre-damaged fleets, and the statics would change NPC fleets as well.
 * Level II (1.5.0): the speed push of a storm strike is stronger. A strike adds a HyperStormBoost script to
 * the fleet before the timeout is checked, so the push comes even while the damage is blocked. Its own
 * direction is protected, so the extra push follows the fleet's heading, with the script's curve
 * (HyperStormBoost.advance: up for 0.25 s, then down to 0 at DURATION_SECONDS), times value - 1.
 * Golden level (1.7.0, the author's alternative): the game's push script is taken off the fleet as soon as it
 * appears and this rule pushes instead, with the same curve times the value (4), always along the fleet's
 * heading.
 */
public final class StormStrength implements RuleEffect {

    /** Longer than the refresh interval, so the timeout never runs out while the rule is on. */
    private static final float TIMEOUT_DAYS = 0.6f;

    private static String owner;
    /** Seconds each storm push on the player's fleet has run, for level II. */
    private final Map<EveryFrameScript, Float> pushes = new IdentityHashMap<>();
    /** Seconds each storm push this rule took over has run, for the golden level. */
    private final List<float[]> ownPushes = new ArrayList<>();
    private static float damageFraction, minStrike, maxStrike;

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        if (!rule.hard) {
            CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
            if (fleet != null) {
                fleet.getMemoryWithoutUpdate().set(HyperspaceTerrainPlugin.STORM_STRIKE_TIMEOUT_KEY, true, TIMEOUT_DAYS);
            }
            return;
        }
        if (owner == null) {
            damageFraction = HyperspaceTerrainPlugin.STORM_DAMAGE_FRACTION;
            minStrike = HyperspaceTerrainPlugin.STORM_MIN_STRIKE_DAMAGE;
            maxStrike = HyperspaceTerrainPlugin.STORM_MAX_STRIKE_DAMAGE;
            owner = rule.id;
        }
        float mult = Scale.mult(value, RuleEffect.enemySign(rule));
        HyperspaceTerrainPlugin.STORM_DAMAGE_FRACTION = damageFraction * mult;
        HyperspaceTerrainPlugin.STORM_MIN_STRIKE_DAMAGE = Math.min(1f, minStrike * mult);
        HyperspaceTerrainPlugin.STORM_MAX_STRIKE_DAMAGE = Math.min(1f, maxStrike * mult);
    }

    @Override
    public void advanceCampaign(RuleSpec rule, float amount, int level, float value) {
        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        if (rule.hard || value <= 1f || fleet == null || !fleet.isInHyperspace()) {
            pushes.clear();
            ownPushes.clear();
            return;
        }
        if (rule.isGolden(level)) {
            pushAlongHeading(fleet, amount, value);
            return;
        }
        Map<EveryFrameScript, Float> seen = new IdentityHashMap<>();
        for (EveryFrameScript script : fleet.getScripts()) {
            if (!(script instanceof HyperStormBoost) || script.isDone()) continue;
            Float before = pushes.get(script);
            float elapsed = (before == null ? 0f : before) + amount;
            seen.put(script, elapsed);
            float mult = Math.max(0f, 1f - elapsed / HyperStormBoost.DURATION_SECONDS);
            mult *= (float) Math.pow(Math.min(1f, elapsed / 0.25f), 2f);
            if (mult <= 0f || fleet.getCurrBurnLevel() >= HyperStormBoost.MAX_BURN) continue;
            Vector2f v = fleet.getVelocity();
            float heading = v.length() < 10f ? fleet.getFacing() : Misc.getAngleInDegrees(v);
            Vector2f push = Misc.getUnitVectorAtDegreeAngle(heading);
            push.scale(HyperStormBoost.STORM_SPEED_BURST * amount * mult * (value - 1f));
            fleet.setVelocity(v.x + push.x, v.y + push.y);
        }
        pushes.clear();
        pushes.putAll(seen);
    }

    @Override
    public void unapplyCampaign(RuleSpec rule) {
        // Calm Currents' timeout runs out by itself; clearing it would also clear the game's own timeout.
        if (!rule.id.equals(owner)) return;
        HyperspaceTerrainPlugin.STORM_DAMAGE_FRACTION = damageFraction;
        HyperspaceTerrainPlugin.STORM_MIN_STRIKE_DAMAGE = minStrike;
        HyperspaceTerrainPlugin.STORM_MAX_STRIKE_DAMAGE = maxStrike;
        owner = null;
    }

    private void pushAlongHeading(CampaignFleetAPI fleet, float amount, float value) {
        for (EveryFrameScript script : new ArrayList<>(fleet.getScripts())) {
            if (!(script instanceof HyperStormBoost) || script.isDone()) continue;
            fleet.removeScript(script);
            ownPushes.add(new float[] {0f});
        }
        Iterator<float[]> it = ownPushes.iterator();
        while (it.hasNext()) {
            float[] elapsed = it.next();
            elapsed[0] += amount;
            float mult = Math.max(0f, 1f - elapsed[0] / HyperStormBoost.DURATION_SECONDS);
            mult *= (float) Math.pow(Math.min(1f, elapsed[0] / 0.25f), 2f);
            if (elapsed[0] >= HyperStormBoost.DURATION_SECONDS) {
                it.remove();
                continue;
            }
            if (mult <= 0f || fleet.getCurrBurnLevel() >= HyperStormBoost.MAX_BURN) continue;
            Vector2f v = fleet.getVelocity();
            float heading = v.length() < 10f ? fleet.getFacing() : Misc.getAngleInDegrees(v);
            Vector2f push = Misc.getUnitVectorAtDegreeAngle(heading);
            push.scale(HyperStormBoost.STORM_SPEED_BURST * amount * mult * value);
            fleet.setVelocity(v.x + push.x, v.y + push.y);
        }
    }
}
