package rulebookrenewed.rules.ungp;

import com.fs.starfarer.api.campaign.econ.MarketAPI;

import rulebookrenewed.RuleSpec;

/**
 * Hard: a colony of the player's with at least one hostile market within 15 light-years loses stability, the
 * same amount however many there are (1.2.0; before, every such market counted). Adapted from Spy in Unofficial New Game Plus by Originem.
 */
public final class Spy extends HostileNeighbours {

    @Override
    protected void modify(MarketAPI market, String id, float value, RuleSpec rule) {
        int hostile = hostileNearby(market);
        if (hostile <= 0) market.getStability().unmodify(id);
        else market.getStability().modifyFlat(id, -value, rule.name);
    }

    @Override
    protected void clear(MarketAPI market, String id) {
        market.getStability().unmodify(id);
    }
}
