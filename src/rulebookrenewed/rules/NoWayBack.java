package rulebookrenewed.rules;

/**
 * Hard: your rules can change only once a cycle; at the golden level never again (2.1.0). The rule has no campaign or
 * combat hook: the picker enforces it through rulebookrenewed.RuleLock.
 */
public final class NoWayBack implements RuleEffect {
}
