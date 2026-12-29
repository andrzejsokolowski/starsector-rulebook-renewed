package rulebookrenewed.rules;

import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;

/**
 * What a buff may ask the fleet member it is applied to (2.6.1).
 *
 * The game applies a ship's buffs to its fleet member, and again whenever it builds the ship itself: for the
 * tooltip of a ship and for deploying it in battle. That second time the "member" is a stand-in on which only
 * getStats() works; its hull, variant, captain and id are null (0.98.5a). The stats know the ship being built, so
 * its variant and its real fleet member come from there. A rule that gives up when the hull is null does nothing
 * in battle.
 */
public final class BuffTarget {

    private BuffTarget() {}

    /** The variant of the ship the buff is applied to, or null. */
    public static ShipVariantAPI variant(FleetMemberAPI member) {
        ShipVariantAPI variant = member.getVariant();
        return variant != null || member.getStats() == null ? variant : member.getStats().getVariant();
    }

    /** The hull size of the ship the buff is applied to; DEFAULT when there is no telling. */
    public static ShipAPI.HullSize hullSize(FleetMemberAPI member) {
        ShipVariantAPI variant = variant(member);
        return variant == null ? ShipAPI.HullSize.DEFAULT : variant.getHullSize();
    }

    /** The real fleet member behind a stand-in, or null; any other member is returned as it is. */
    public static FleetMemberAPI real(FleetMemberAPI member) {
        if (member.getVariant() != null || member.getStats() == null) return member;
        return member.getStats().getFleetMember();
    }
}
