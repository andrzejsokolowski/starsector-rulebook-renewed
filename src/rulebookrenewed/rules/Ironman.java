package rulebookrenewed.rules;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.BattleAPI;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.characters.OfficerDataAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.impl.campaign.ids.MemFlags;
import com.fs.starfarer.api.util.Misc;

import rulebookrenewed.RuleSpec;

/**
 * Hard: ships the player loses can never be recovered. FleetEncounterContext skips recovery of every ship
 * whose source fleet has MemFlags.MEMORY_KEY_NO_SHIP_RECOVERY, and the player's own ships come from the
 * player fleet, so the flag on the player fleet blocks only the player's own losses. Enemy ships can
 * still be recovered.
 *
 * Golden level (1.7.0): their officers die with them. The rule keeps which ship each officer sits in (checked once
 * a second on the campaign map, kept in the save). After a battle, on the first campaign frame (when the lost ships
 * are gone from the fleet), every officer whose ship is no longer in the fleet is removed. Only after a battle, so
 * selling or storing a ship never costs its officer.
 */
public final class Ironman implements RuleEffect {

    private static final String SOURCE_KEY = "$rbr_ironman";
    private static final String SEATS_KEY = "rbr_ironmanSeats";
    private static final String PENDING_KEY = "rbr_ironmanPending";
    private float sinceCheck;

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        if (fleet == null) return;
        fleet.getMemoryWithoutUpdate().set(MemFlags.MEMORY_KEY_NO_SHIP_RECOVERY, true);
        fleet.getMemoryWithoutUpdate().set(SOURCE_KEY, true);
        if (!rule.isGolden(level)) forgetSeats();
    }

    @Override
    public void unapplyCampaign(RuleSpec rule) {
        if (RuleEffect.isOff(rule)) forgetSeats();
        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        // Only clear the flag when this rule set it, so another mod's flag is left alone.
        if (fleet == null || !fleet.getMemoryWithoutUpdate().contains(SOURCE_KEY)) return;
        fleet.getMemoryWithoutUpdate().unset(MemFlags.MEMORY_KEY_NO_SHIP_RECOVERY);
        fleet.getMemoryWithoutUpdate().unset(SOURCE_KEY);
    }

    @Override
    public void onPlayerBattleFinished(RuleSpec rule, BattleAPI battle, int level, float value) {
        if (rule.isGolden(level)) Global.getSector().getPersistentData().put(PENDING_KEY, Boolean.TRUE);
    }

    @Override
    public void advanceCampaign(RuleSpec rule, float amount, int level, float value) {
        if (!rule.isGolden(level)) return;
        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        if (fleet == null) return;
        if (Boolean.TRUE.equals(Global.getSector().getPersistentData().remove(PENDING_KEY))) {
            buryLost(rule, fleet);
            recordSeats(fleet);
            return;
        }
        sinceCheck += amount;
        if (sinceCheck < 1f) return;
        sinceCheck = 0f;
        recordSeats(fleet);
    }

    private static void recordSeats(CampaignFleetAPI fleet) {
        Map<String, String> seats = new HashMap<>();
        for (FleetMemberAPI member : fleet.getFleetData().getMembersListCopy()) {
            PersonAPI captain = member.getCaptain();
            if (captain == null || captain.isDefault() || captain.isPlayer() || captain.isAICore()) continue;
            seats.put(captain.getId(), member.getId());
        }
        Global.getSector().getPersistentData().put(SEATS_KEY, seats);
    }

    @SuppressWarnings("unchecked")
    private static void buryLost(RuleSpec rule, CampaignFleetAPI fleet) {
        Object stored = Global.getSector().getPersistentData().get(SEATS_KEY);
        if (!(stored instanceof Map)) return;
        Map<String, String> seats = (Map<String, String>) stored;
        Set<String> ships = new HashSet<>();
        for (FleetMemberAPI member : fleet.getFleetData().getMembersListCopy()) ships.add(member.getId());
        List<String> dead = new ArrayList<>();
        for (OfficerDataAPI officer : fleet.getFleetData().getOfficersCopy()) {
            PersonAPI person = officer.getPerson();
            if (person == null || person.isPlayer()) continue;
            String ship = seats.get(person.getId());
            if (ship == null || ships.contains(ship)) continue;
            fleet.getFleetData().removeOfficer(person);
            dead.add(person.getNameString());
        }
        if (dead.isEmpty()) return;
        try {
            Global.getSector().getCampaignUI().addMessage(rule.name + ": " + String.join(", ", dead)
                    + (dead.size() == 1 ? " died with their ship." : " died with their ships."), Misc.getNegativeHighlightColor());
        } catch (Throwable ignored) {
            // No campaign UI.
        }
    }

    private static void forgetSeats() {
        Global.getSector().getPersistentData().remove(SEATS_KEY);
        Global.getSector().getPersistentData().remove(PENDING_KEY);
    }
}
