# Rule Book - Renewed

These instructions apply to this repository, including when it is opened without the parent mod workspace.
The workspace `AGENTS.md` one folder up still governs releases, packaging, Git identity and communication.

## Venolio

Tasks, history and test lists: the **Rule Book - Renewed board** in the author's Venolio app (space Local files,
page Starsector mods), database `d51a5fd3-d214-47fa-8d64-f8342f5c6f86`. Ticket ids start with RBR. Notion is no
longer used (since 2026-12-08); the workspace `AGENTS.md` one folder up says how to use the Venolio tools.
Design decisions: the record "Rule Book - Renewed: design" in Claude Information. Update the board during the
work, not only at release time.

## Other mods' work

- Unofficial New Game Plus (Originem; the installed copy is the 0.98 fork 2.3.2). Its licence: "Code are free
  to use and distribute, but it's better to notice me. DO NOT copy entirely. All rights reserved." On
  2026-11-10 Andrzej also got a yes from the fork's author to continue its work and told this project to use
  its code and art. Taken so far: the picker's layout and flow, `ui/UIRect`, `ui/UIPanelManager`,
  `ui/BackgroundUI`, the tile and background art under `graphics/rulebook` and the four tile sounds (the rule
  icons were too until 0.10.0; since 1.3.0 65 rule icons come from its `ungp_rules` icons again, in `art/ungp`). Every copied or adapted file says so in its header and
  `CREDITS.txt` lists it. Never copy the mod wholesale; its music was not taken. In 0.9.0 its golden rules and
  the rules with a mechanic of their own were adapted as effect classes in `rules/ungp` (our hooks, not its
  framework); `Tools` there replaces LazyLib. Its plain stat rules were not, since ours cover them.
- Unofficial Rule Book (DemonX3) is MIT. Its rule effects may be adapted; keep its notice in `CREDITS.txt` and
  name the source rule there and in the effect class comment.

## Text

Player-facing text is short and plain, worded like the game: "Enemy armor increased by {value}%." No flavour
lines, no explaining paragraphs (author, 2026-11-10). The ship the player flies is "Piloted Ship", never "the
ship you fly"; the player's own ships are "your ships" ("your ships and your allies' ships" when allies count
too), never "your side" (author, 2026-12-06). Numbers that depend on hull size are written
"60/50/30/20 (frigate/destroyer/cruiser/capital)". "Unlocked by" shows only the first sentence of the
achievement's how-to, the condition, never the walkthrough after it (Unlocks.label).

## Balance rules (Andrzej, 2026-11-10)

- At most three levels. Since 1.1.0 values go 0.2, 0.5 and 1.0 of the top value (10/25/50, 5/12.5/25):
  counted from the vanilla baseline 0, each step is at least as big as the one before. 10/15/25 is
  +10 +5 +10 and is wrong; "+5/+7.5/+12.5% instead so it goes 1-2-3, scaling harder with levels" (author,
  2026-12-06). Interval rules (seconds, days: smaller is stronger) do the same on the rate (Danger Zone
  60/24/12 s). Count rules (burn level, officers, stability) go 1/2/3. The build checks the steps of both values and
  points.
- Points (1.4.0, balance scan): every rule's TOP level is rated T on one scale: 1 barely felt, 3 noticeable,
  5 clearly matters, 7 strong, 10 changes how you play, golden rules up to 12. A level costs T x f^1.5, f its
  share of the top effect (0.2 / 0.5 / 1, counts 1/3 / 2/3 / 1, two levels 0.5 / 1, intervals by rate), rounded
  half up, at least 1, steps never shrink: a weak level I is 1 point (author, 2026-12-06: "deadly foes 1
  only gives +5% damage to enemies worth 2 points?") and a single strong rule is priced by what it does to a
  game ("the golden phase ghosts rule give 3 points" was wrong; it is 7). T = 10: 1/4/10, 7: 1/2/7, 5: 1/2/5.
- Points of one level go from 1 to 10: "10 per level is super strong, 1 is super weak" (Andrzej,
  2026-11-12, "Slightly closer to UNGP scale, but not fully"). Before 0.13.0 they were three times larger.
  One exception: Technological Revolution costs 4/8/12 ("4 per level instead of 2", author, 2026-12-06).
- Every category has its own budget (1.1.0): its negative rules pay for its positive rules, so negative
  Economy rules cannot buy positive Combat rules (author, 2026-12-06). Mirrors always share a category.
- Numbers are measured against Unofficial New Game Plus (Andrzej finds it well balanced): about 2.5 of our
  level III points per UNGP cost point, its Gamma/Beta/Omega values as our levels I/II/III.
- A minor effect is not worth three small levels: make it one strong single-level rule (Greedy Crews:
  wages doubled), or two levels where the top one has a price or a clear extra (Loyal Hands, Calm Currents).
- A rule locked behind another mod (its challenge or achievement) must be about that mod: Super Sol for Sol
  Renewed, Lucky Streak for Gambling Den. Never lock a general rule behind an unrelated mod.
- Golden levels (1.5.0, like UNGP's mastery): no rule is golden; a rule may have one secret level past its
  normal ones (`goldenUnlock`, `goldenText`, one more entry in `values` and `points`), opened by a challenge
  or an achievement of Achievements - Renewed, or by cheat mode's "Unlock all rules". Each category takes ONE
  golden level, positive or negative ("1 per category and not 1 per positive or negative", author,
  2026-12-07; `RuleManager.takesGoldenSlot`). A positive golden level costs what the top level costs (the build
  checks it); a negative one gives much more, as the incentive (Thin Plating: no armor, 20). The golden level
  is outside the step checks. A challenge's required rules are always at their normal top level.
  Since 1.8.0 each category takes TWO golden levels ("make it possible to have 2 golden rules on per category
  by default", author, 2026-12-08): `RuleManager.GOLDEN_SLOTS`; picking a third lowers another golden level of
  that category to its top normal level.
- Golden levels for almost every rule (1.7.0, RBR-32): 181 of 188 rules, from the author's review page (one
  choice per rule: accept, alternative text, none; Blight, Bustling Fungus, Idle Cores, Phase Ghosts, Short Fuses,
  Slow Hangars and Make an Exception have none). A golden level of a percent stat rule is about twice its top
  value (the author's own numbers in the review). Sanity (author, 2026-12-07: "see how one is strictly superior?
  ... increase/decrease values wherever it makes sense"): a golden level with a condition or a narrower target
  has a bigger number than an unconditional one of the same kind, whatever their costs. Damage dealt: Sharp
  Gunnery +50% (all weapons) < Guide to Dogfighting +60% (up to 750 range) < Lone Legend +75% (flagship) <
  Critical Hit 40% x3 (Piloted Ship, random) < Last Stand x2 (last ship). Damage taken by enemies: Brittle Foes
  +50% < Giant Killer / Ordo Breaker x2 < Station Breaker x3. Range: Long Reach +50% < I Have the High Ground! x2.
  Damage taken by your ships: Dull Blades -40% < Iron Hulls -45% (armor and hull) < Hardened Emitters -50%
  (shields), and Iron Hulls stays under Sturdy Frames (hull x2) and Reinforced Plating (armor x2).
- A rule about another mod opens its golden level with an achievement about that mod in Achievements - Renewed
  (1.2.0 added AoTD research, Peerless points and a Gambling Den win for this; author, 2026-12-07: "Just hook up
  into that mod"). When the installed Achievements - Renewed lacks the achievement, the golden level opens with
  the rule's own unlock (`Unlocks.goldenFallsBack`, "If it's not available, unlock by default, or leave the
  default unlock criteria").
- Golden unlocks (1.8.0): `goldenUnlock` may list options, `achievement:a|achievement:b`; the first one the
  installed Achievements - Renewed has counts (`Unlocks.goldenUnlockInUse`), so a golden level opens with an
  achievement of another installed mod and falls back to a base game one. No two rules share their first option,
  and none uses a rule's own unlock ("I really don't want repeat unlocks", author, 2026-12-08; the fallbacks may
  repeat). Pick thematic ones: beating an Omega fleet opens Gravity Disruptor (temporal shell), Nexerelin's
  Remnant storyline opens Tachyon Labour. The build checks every option.
- Golden texts say exactly what the author asked, never a narrower version (author, 2026-12-08: "dont twist the
  meanings"): Busy Lanes golden is +100% accessibility AND never below 100%, not only the floor; Harsh Worlds
  the same way. Loyal Hands and Veteran Crews golden add +500% maximum combat readiness so no penalty can pull it
  under the game's 100% cap ("Add 500% instead. The game caps at a 100 anyway").
- `permanent` = true marks a one-time rule (it gives something once: Peerless, Omega Shard, Super Sol, Tachyon
  Labour, Full of Company, Delayed Potential, Birthday Present). After Confirm it can never be lowered or switched
  off (`RulePickerPanel.keepPermanent`, author, 2026-12-08); random rule effects never pick one.
- Order: every grid of the picker is sorted by what LEVEL I costs or gives, the most first, then the next levels,
  then the name (1.11.0, author, 2026-12-09: "they should be sorted by level 1 rule cost, always"; 1.8.0 sorted by
  the top level and 1.10.0's new levels scrambled that). The picker sorts from the points at run time, so a balance
  change can never leave the order stale; the `order` column and the README keep pairs together by the same key.
- `conflicts` names rules that can never be on with this one although they are not mirrors (Rescue Tugs and
  Ironman, Shadow Fleet and Celebrity; "make exclusions ... so they don't correlate", author, 2026-12-07).
  `RuleCatalog` makes the list symmetric; `RuleManager.excludes` covers mirrors and conflicts.
- Every rule does one thing (author, 2026-12-06: "Shadow fleet increasing my sensor range as well as hiding
  me. What? It should only hide"). A second stat is a second rule. No two rules with the same effect: a
  challenge reward does something no other rule does. A rule too small or too rare to notice is removed.
  Single-level rules may pair a mechanic with its price (Loyal Hands, Industrial Zone).
- A text per level is written with `||` in the description (Clumsy Shipwrights level 3).
- Levels since 1.10.0 (author, 2026-12-09: "a 5% change isn't that big. If someone picks a rule at all, it should
  come with a movement in balance"): Combat rules keep three levels but start higher: level I is the old level II, II
  the old III, III the old III plus the II->III step (12.5/25/37.5, 25/50/75; counts 2/3/4, which only have to rise by
  one, the build's count exception). Points by the 1.4.0 formula with the new top rated T x 1.5^1.5, so the old
  values cost what they did and the new III costs more (up to 22 for Deathless and Dazing Pilotage: above the old
  "10 per level" line, because the level is half again as strong; asked whether to cap them at 10, the author said
  "Keep them", 2026-12-09). A golden level the new III would reach was raised
  (Doomslayer 90%, Century War 90%, Phase Hunter 100%, Grounded Conduits a fifth); a negative golden level gives more
  than the new top. Economy and Exploration rules lost the small level I ("remove most levels of rules where it's a
  very small number, for example 10% in thin patrols (not for combat rules, however)"): two levels, the old II and
  III, points 0.35 x top and top. Kept as they were: count rules (+1/+2/+3), rules with a text per level and
  Technological Revolution (the author's 4/8/12). 1.10.1 trimmed the Landlordsector tab the same way ("Yes, trim
  them", author, 2026-12-09). Busy Lanes is 20/50 (golden 100). The `reshape` column (shift or trim, then the pass:
  shift1100 / trim1100 / trim1101) moves old saves once per pass (`RuleManager.reshapeLevels`, keys
  `rbr_reshaped<pass>`; a shifted rule a running challenge needs stays at full level) and the presets file
  (`reshaped<pass>` in it; `RuleSpec.reshapedLevel`, `RESHAPE_PASSES`). A later reshape adds a new pass.
- 2.0.0 (author, 2026-12-09: "the third level of combat rules should be whole numbers. You don't have to be
  mathematically exactly 1.5"): combat levels are whole numbers, 12.5/25/37.5 -> 15/30/45, 7.5/15/22.5 -> 10/20/30,
  2.5/5/7.5 -> 3/6/9, 37.5/75/112.5 -> 40/80/120, 1.25/2.5/3.75 -> 1/2/4. He suggested 15/30/50, but 50% is the golden
  level of most of those rules, so level III stops at 45. Dull Blades is 10/20/30 (2/7/12 points): its golden level is
  -40% and stays the smallest of the damage-taken chain. Points were kept (only Dull Blades changed).
- The Combat tab holds only rules that act in battle ("in general I want combat rules to have only combat-layer
  stuff", 2026-12-09). Rules working on the campaign map belong in Exploration or Economy: Pristine Foes / Junker
  Foes (fleet quality) and Blood Lust (days without a battle) in Exploration, Arms Limitation Treaty in Economy (his
  choice).
- Pay (2.1.0, author, 2026-12-10: "They both have crew /marine payment rules that conflict with one another. Please
  put all of the crew pay stuff in economy [...] and please reduce redundancy"): every pay rule is in Economy and each
  wage has one pair. Greedy Crews / Loyal Hands change crew wages only (`CrewPay`, the crewSalary setting and each
  ship's crew salary), Hazard Pay / Volunteer Corps marine wages only (`MarinePay`). Work Harder! moved to Economy too:
  its golden level pays crew like marines (his text from the golden review, kept).
- Can't Hold It In is 10/20/30%, golden 50% ("the gold level is pretty much equal to level 3 [...] nerf the numbers").
- Primed Systems (2.4.0, author, 2026-12-12: "change the 'cooldown reduction' to 'Charge rate' instead. 80% reduced
  cooldown = 400% charge rate increase, no? Systems expertise skill (combat) does this too. Standardization"): one
  number, the charge rate. +X% makes the cooldown 1 / (1 + X%) as long and charge regeneration X% faster (Systems
  Expertise pairs -33% cooldown with +50% regeneration the same way). Levels 50/100/200%, golden 400% (his 80% shorter
  cooldown) plus no flux to activate (`getSystemFluxCostBonus`, activation cost only) and +2 charges
  (`getSystemUsesBonus`, nothing for systems without charges). Level I is Systems Expertise's +50%, each step doubles,
  the golden level is twice the top like other percent rules. Sticky Systems (2.4.1, "Yes, standardize it"): charge
  rate -25/50/75%, regeneration x(1 - X%) and the cooldown divided by that (x1.33/2/4; it was +25/50/75% before),
  points unchanged; its golden level (recharge only with 2 objectives held) is unchanged.
- Quick Hangars golden (2.4.0): instant rebuilds and the fighter replacement rate of your ships never below 90% (his
  "wing strength"): every launch bay's `getCurrRate` is held at 0.9 or more each combat frame (`PlayerFighters`).
- No Way Back (2.1.0, Economy, negative, 1 point / golden 3, his rule; picture UNGP's No Way Back; golden opened by
  Pathfinder): `RuleLock` stores the time of the last Confirm that changed a rule (`rbr_rulesChangedAt`). Level I: the
  picker refuses to Confirm a change until a cycle (365 days) has passed; golden: never again. The reason shows in the
  picker's problems box; cheat mode is not locked; random rule effects never pick it.

## Build

Never give a dependency on a 0.x mod a version in `mod_info.json`: the 0.98a launcher then never counts it as
met and disables this mod (0.9.1 shipped like that). `checkVersionMetadata` refuses it.

`./gradlew releaseZip` compiles against the game, LunaLib, Achievements - Renewed (its jar in the folder next
door) and Peerless Skills - Renewed, and the newest installed AoTD - Vaults of Knowledge `Vok.jar` (`gradle.properties` names the
game folder), runs the checks and writes `RuleBookRenewed.zip` in this folder.

## Layout

- `data/config/rulebook/rules.csv` - one row per rule: type (`positive` or `negative`; a rule just for fun is
  a positive rule worth 0 points), levels, points and values per level (`|` separated), required mod, unlock
  (`achievement:<id>` of Achievements - Renewed, or `challenge:<id>`), effect class, icon, description with
  `{value}`, order, pair, section.
  `section` is the rule's category, one tab of the picker: Combat, Economy or Exploration
  (`Balance.CATEGORIES`, three since 1.5.0, author, 2026-12-07), or a mod's own category that is a tab only while
  its rules are loaded (`Balance.ALL_CATEGORIES` / `categories()`, 1.9.0: Landlordsector, since 2.6.0 Oddisz's Mods; the build allows
  it only on rows that require landlordsector or from_zero). `goldenName` (1.9.0) gives a golden level its own name, shown at that level
  (`RuleSpec.nameFor`; Low Rates' golden level is Heter Iska, named by the author). Economy holds trade and colony rules,
  Exploration also the fleet, character (experience, story points, levels), reputation, random-rule and
  no-effect rules. Old section names in other mods' rows are mapped by `Balance.legacyCategory`. The picker's "Unlocked by" shows the achievement's how-to (its exact condition), never the hint.
  Icons (1.11.0; the author's rules of 2026-12-09, after he rejected the 1.10 set): `art/render_icons.py` makes every
  PNG (`graphics/rulebook/rules/<name>.png`, 128 px, drawn at 64 px).
  - Every rule has its OWN sprite, and the sprite is a picture of a thing that shows the effect ("It needs to
    resemble the effect"; "all sprites must be unique"). A rule and its mirror are two different pictures (a sad face
    and a happy face, a plugged engine and a clean flame), never one drawing in two colours.
  - Banned: up / down arrows (as a badge or as the idea) and skulls ("you're banned from using the down/up arrows as
    well as skull icons"). There is no enemy marker and no more / less badge any more.
  - Colour is real colour ("I just told you you can use COLOR. COLOR in general. Not change every gold to silver"):
    the body is the rule's green or red, and the telling details have the colour the thing has (orange flames, gold
    coins, cyan energy, steel, wood). Gold is not reserved for anything; never turn accents into one grey or white.
  - A picture of Unofficial New Game Plus (`art/ungp`) or Unofficial Rule Book (`art/urb`, MIT) is used only for the
    rule whose effect is the same as that picture's rule, once (`UNGP_SOURCES`; "I am used to those images and it's
    hard to find the effect I'm looking for"), and shown as it is, in its own colours, at twice its size. Only the
    purple milestone pictures are turned to the rule's colour (`RECOLOUR`). The ban beats the borrowed art: Guard
    Fleet (a skull shield) is not used, Hardened Foes is drawn; the arrow marks of Naval Arms Race, Voyager and Low
    Efficiency Repair are erased from their copies in `art/ungp`. Master Shipwrights is Picture Perfect in green with
    white stars, Clumsy Shipwrights its damaged copy (both hand-edited in `art/urb`).
  - Our drawings are `art/rules/<name>.svg`: a dark fill is a body (solid, rule colour), a bright line inside a body
    is cut out, an element with `data-accent="1"` keeps its own colours and is drawn on top. The drawing guide is
    `art/drawing-guide.md` (read it before drawing a sprite); his favourites to measure against: Wholesale Shells, Blood Lust,
    Explosive Sniper, Plated Foes.
  - Booming Trade is a line chart and Landlordsector's Rising / Falling Prices are bar charts, on his word; keep
    look-alikes apart like that. `python art/render_icons.py --check` lists sprites that look alike and fails on
    two with the same shape; the build fails when two rules share an icon file or two files are the same picture.
  - A rule with a golden level also gets a gold copy, `graphics/rulebook/rules/golden/<name>.png`
    (`RuleSpec.goldenIcon`, checked by the build), drawn while the rule is at that level (1.6.0); the tile's name
    turns gold too (`RuleTile.color(rule, level)`). Edit the SVG or the table, never the PNG.
  `retired` = true marks a rule taken out of the book whose changes stay in saves (market, fleet or character
  modifiers: Roomy Hulls, Fox's Patience, Loyal Colonists, Criminal Imperium, Trade Embargo, EW Smog). It is
  never shown or applied; on every load `RuleManager.cleanRetired` drops its level and undoes its changes. A
  removed rule whose changes end with the battle or the day (combat, fleet member buffs) is simply deleted.
  Loaded merged over all mods by `RuleCatalog` at startup; rows whose required mod is off are dropped before
  their effect class is loaded. A negative rule and its positive mirror share a `pair`; only one can be on.
  Points: negative rules are below zero and give the player points, positive rules cost them; the picker
  shows the cost (`-points`). Per category (`Balance.given/cost/left`), a set whose positive rules cost more
  than its negative rules give cannot be confirmed; there is no setting to turn that off (the LunaLib
  settings "Point budget" and "Every rule unlocked" were removed in 1.1.0). Cheat mode, the key icon in the
  picker's top corner (`ui/CheatToggle`), replaces them: "Unlock all rules" and -5/-1/+1/+5 cheat points per
  category, kept in the save (`RuleState` keys `rbr_cheatMode`, `rbr_cheatUnlockAll`, `rbr_cheatPoints`;
  since 1.6.0 also `rbr_cheatNoGoldenLimit`, "No golden limit": several golden levels per category)
  and counted only while cheat mode is on. Cheat points never count for the meter or New Game Plus.
- `data/config/rulebook/challenges.csv` - one row per challenge, the way UNGP runs them (Andrzej,
  2026-11-10): required negative rules (`rule_id|...`, always at full level; the build refuses a level),
  optional goal (`achievement:<id>[:<count>]`, its count in this save from `Achievements.progress`, must
  hold at the end), helpfulLimit (points of positive rules
  allowed, 0 = none, empty = no cap). No time limits of any kind: no days, no deadline ("Remove all timing
  from challenges. I hate "do it in 180 days"", Andrzej, 2026-11-12); the build refuses a deadlineDays
  column. A challenge starts by itself when its conditions first hold while the player is at
  `Challenges.START_LEVEL` (1), fails for the save when they break after that, and completes at the maximum
  player level. Checked daily, after battles and after every rule change; the picker's Confirm applies its
  changes in one batch (`Challenges.beginBatch`). Challenges are never about another mod: a rule about a
  mod is unlocked by that mod's achievement (Super Sol by `achievement:rbr_sol_quest`). Completion is the achievement
  `rbr_challenge_<id>` (its row here, completed from code with `Achievements.complete`), which opens rules
  whose unlock is `challenge:<id>`.
- `src/rulebookrenewed/rules` - `RuleEffect` hooks: campaign apply/unapply (on load and when a rule's level
  changes: picker, challenges, gifts; never on a timer since 2.3.1, author, 2026-12-12: "only apply rules when they
  change"), `upkeepCampaign` (every 0.25 days, ONLY for rules that are on; by default applyCampaign, because ship
  buffs expire a day after their last refresh and rules reach new ships, colonies, admins and monthly reports that
  way; `MarketRule` overrides it: only its group and the markets that left it, the player's colonies every pass,
  other markets once a day). A profile of a 239-market game (2026-12-12) put the old 0.25-day refreshAll at 3% of
  the main thread: every rule that was off walked every market's buildings to remove nothing. Gladiator Society's
  battle-only levels never went through it (`BattleRules`),
  `onSwitchedOn`, `applyToShip` (combat, first frame each ship is on the field), `applyToMember` (fleet buff),
  `applyToEnemyMember` (enemy ships before they are built). A hard rule and its helpful mirror share one
  effect class; `RuleEffect.enemySign` / `playerSign` turn the rule's type into the direction, values stay
  positive in the CSV. The `pair` column groups mirrors in the picker.
  `MemberStatRule` keeps a `RuleMemberBuff` on every player ship (buffs survive stat rebuilds and expire a day
  after the last refresh). A fleet sync (`FleetData.syncIfNeeded`, checked in the 0.98.5a jar) rebuilds every
  ship's stats without buffs, calls the hull mods' `onFleetSync`, adds up the fleet's cargo, fuel and crew capacity
  and fuel per light-year, and only then applies buffs: a buff alone never reaches those totals (Iron Quartermaster
  did nothing to the cargo limit before 2.4.2). Rules whose buff changes such a stat return true from
  `changesFleetTotals` (Iron Quartermaster, `PlayerFuel`); `FleetTotals`, the hidden hull mod `rbr_fleet_totals`
  (`data/hullmods/hull_mods.csv`, never installed on a ship), applies their buffs once more in `onFleetSync`, before
  the sum. The fuel actually burned (`LogisticsModule`) reads each ship live, so it followed the fuel rules anyway.
  A rule that changed its buffs calls `FleetSync.changed` (2.6.2), never `syncIfNeeded` itself: between `RuleManager.beginBatch`
  and `endBatch` (Confirm, Entropius Mind, a load) the fleet is then worked out once, at the end.
  The game also applies a member's buffs whenever it builds the ship
  itself (its tooltip, its deployment in battle), on a stand-in member where only `getStats()` works: hull, variant,
  captain and id are null, `isFlagship()` is false. A buff that needs the hull size, the variant or the real member
  asks `BuffTarget` (2.6.1), never `member.getHullSpec()`: Wish Upon a Star crashed on it, and Technological
  Revolution's golden level and Antagonism gave up on it and did nothing in battle.
  `CombatStatRule` changes one side's live ship stats (damage, speed, range,
  overload). `EnemyMemberStatRule` is for stats fixed at ship creation (armor): `BattlePrep` buffs enemy
  fleet members when the encounter dialog opens (`RuleBattleListener`) and every frame for ships still in the
  enemy reserve (`RuleCombatPlugin`), and removes the buffs when the battle ends. The armor grid's per-cell
  maximum is set only in its constructor (checked in the 0.98a jar), so armor cannot be raised after a
  ship exists. `HostileFleetBurn` changes hostile fleets in the player's system and hyperspace.
  Other bases: `FleetStatRule` (the player fleet's campaign stats), `CharacterStatRule` (the player's
  character stats: officers, command points, ordnance points), `MarketRule` (the player's colonies or every
  other market), `EnemyKindDamage` (one kind of enemy ship takes more damage), `SettingRule` (scales
  settings.json values the game reads live: bounties, battle XP, ship prices; originals kept and put back;
  since 1.7.0 `SettingScale` keeps one multiplier per rule and key and multiplies them, so two rules on one key
  add up: Work Harder's golden level pays crew like marines on top of Greedy Crews).
  Lucky Streak's golden level sets the save flag `gd_freePlay` that Gambling Den 1.8.0 reads (no tokens).
  Booming Trade and Skimming Clerks (`ColonyIncome`, 1.8.0) do not touch markets: AoTD - Theory of Toolbox
  counts colony income by exports, past the income multiplier ("multiply the end-of-month earnings", author,
  2026-12-08). After the game pays the month (`CoreScript.reportEconomyMonthEnd` rolls the report over and
  stamps it), the rule sees the new stamp on its next refresh, takes the colonies' gross income from that
  report, pays or takes the percent and adds its own line under Colonies. A debt is paid off first; a cut the
  player cannot pay becomes debt. 1.7.0's market income modifiers are removed from old saves once.
  Raid and marine rules (1.8.0): `RaidStrength` (`Stats.PLANETARY_OPERATIONS_MOD`), `RaidCasualties`
  (`PLANETARY_OPERATIONS_CASUALTIES_MULT`), `RaidLoot` (scales the commodities and credits of a raid in
  `ColonyPlayerHostileActListener.reportRaidForValuablesFinishedBeforeCargoShown`, before the loot screen),
  `MarineXp` (`PlayerFleetPersonnelTracker.XP_PER_RAID_MULT`), `MarinePay` (the `marineSalary` setting).
  Oddisz's Mods tab (2.6.0; the author, 2026-12-26: "Put them into the landlordsector category, rename the category
  "Oddisz's Mods""): the Landlordsector rules below and 33 for From Zero 1.10.0 (his grades on the review page of
  2026-12-26; he declined Gatekeeping, Some Assembly Required, Conveyor Belts, Gold-Plated Screws, Spare Parts, Personal
  Space and Team Building: never add those). Effect class `FromZeroRules`, by `pair` (fz_*), writes numbers to sector
  memory `$fz_rb_*` that `fromzero.RuleHooks` reads; the key names never change. The rules on building cost and time
  cover frames and modules together. `Balance.renamed` maps the old tab name in saves (cheat points) and other
  mods' rows. Every golden level opens with its own From Zero achievement (`fz_*`).
  2.6.3: captains have no grades since From Zero 1.14.0, so Diploma Mill and Top of the Class (pair `fz_captains`) write
  `captain_mult`, how strong captains' effects are (the author, 2027-01-01: "make the rule increase/decrease the effets of the
  captain's effects"). He turned down a rule about what captains cost: never add one. The pair needs From Zero 1.15.0
  (`RuleCatalog.parse`).
  Landlordsector rules (1.9.0, RBR-37, then a tab of their own; the author's grades of 2026-12-09 on the review page
  https://claude.ai/artifact/Hwc49rsf14hpBfKCB3o1QE): 22 rules in 11 pairs, section `Landlordsector`, requiredMod
  `landlordsector`, all with the effect class `LandlordRules`, which picks what to change by `pair` (lls_rent,
  lls_wear, lls_repair, lls_renovation, lls_events, lls_traits, lls_applicants, lls_happiness, lls_value,
  lls_interest, lls_homes). It writes sector memory keys `$lls_rb_*` that Landlordsector 1.17.0 reads
  (`landlordsector.RuleHooks`): the keys are the whole contract, no code link either way, so a key name never
  changes. The pair's owner key `$lls_rb_owner_<pair>` keeps the mirror that is off from clearing them.
  `RuleCatalog.recentEnough` hides the tab with a Landlordsector older than 1.17.0. Every golden level opens with
  its own Landlordsector achievement (rows in Landlordsector's achievements.csv, which the build reads next door).
  2.3.0 added three construction pairs for Landlordsector 2.0.0, which builds homes on the player's colonies
  (author: rules to "improve or detriment built housing time, cost, trait rolls"): lls_build_cost (Material Shortage
  / Bulk Materials, `$lls_rb_buildCostMult`), lls_build_time (Permit Delays / Prefab Kits, `$lls_rb_buildTimeMult`,
  Landlordsector floors it at 0.05) and lls_build_flaws (Cut Corners / Building Codes, `$lls_rb_buildFlawMult`, the
  weight of bad house traits on built homes; 0 = none). `RuleCatalog.parse` drops `lls_build_*` rows with a
  Landlordsector older than 2.0.0. Landlordsector 2.0.0 has no construction achievements and only one of its own was
  free, so Cut Corners opens with `lls_child_lost` and the other five with free base achievements (own a colony, 25% of
  the systems, Princess of Persea, an automated ship, the Kallichore Archive). When Landlordsector adds construction
  achievements, move these golden unlocks to them.
  `Scale.by` does the percent push: a rise is a percent bonus, a cut is a multiplier with a 0.05 floor.
  More hooks: `advanceCombat` (every unpaused frame of a campaign battle: Doomslayer, Last Stand),
  `processCombatInput` (the same frame's input events), `advanceCampaign` (every unpaused campaign frame),
  `onPlayerBattleFinished` (after every battle the player is in) and `prepareEnemyFleet` (once per enemy
  fleet when an encounter opens: enemy officer skills, marked per officer).
  A hard rule and its mirror are never on together: `RuleManager.setLevel` switches the other side off.
- `RuleCombatPlugin` (registered in `data/config/settings.json`) stands down outside campaign battles.
- `BattleRules` (2.2.0, the author's request for Gladiator Society - Renewed's arena, 2026-12-10: challenge fights
  with "a couple modifiers switched on only for that battle", "ensure the campaign's rules are not overwritten",
  "ignore everything outside of combat"): another mod sets sector memory `$rbr_battleRules` =
  `"<mode>;<rule id>=<level>;..."` before a battle. `replace`: every Combat rule the campaign has on is off for
  the battle and only the listed ones count (levels up to the golden one, unlocked or not); `add`: listed levels add
  to the campaign's up to the top normal level (never into a golden level the campaign does not already have), and
  a listed rule switches its mirror or conflicting rules off. Only the Combat section. Besieged and Blitz Doctrine
  (`CharacterStatRule`, the character's stats before a battle) keep the campaign's level: no list reaches them.
  `BattleRules.level(rule)` is the battle's level, used by `RuleCombatPlugin`, `BattlePrep`, `RuleBattleListener`
  and Flagship's golden check; everything about the campaign (`RuleState.level`: Challenges, Balance and the New
  Game Plus multiplier, the picker, RuleManager) keeps the stored picks, which are never written. The list counts
  only while the player is in a battle (`player.getBattle()` or combat), so a key left behind does nothing
  (Gladiator also sets it with a one-day expiry). Player ships: rules with `changesPlayerMembers` (MemberStatRule,
  ConditionalMemberRule) are re-buffed at the battle's levels for every ship in the player's reserve
  (`applyToMembersForBattle`, ships made for the battle too), and `restorePlayer` puts the campaign's levels back
  when the battle ends. Enemy fleets of the battle are prepared again at combat start (later waves wait outside the
  reserve). Never rename the key or change the format.
- `RuleState` - chosen levels per save (sector persistent data). `Unlocks` - a thin layer over
  Achievements - Renewed (a required mod, `achievementsrenewed.api.Achievements`; 0.3.0 or newer, checked
  by `AchievementsVersion` at start since mod_info.json cannot name a 0.x version). Since its 0.3.0 that mod
  holds every achievement and its check, the former Rule Book feats too (ids `rbr_<feat>`, rows and checks
  in its `scripts/Feats.java`, battles counted by its own listener), and Rule Book only asks it (`isDone`,
  `progress`). This mod's `achievements.csv` holds only the 13 challenge rows (the build refuses others);
  `tab` there is `Rule Book - Renewed`. Challenges only unlock Rule Book rules; they never pay New Game Plus
  career points (Andrzej, 2026-11-10). Rule Book writes one thing for New Game Plus - Renewed:
  `$rbr_ngpMultiplier`. New Game Plus - Renewed (0.7.0 on) pays its own career points, through its own
  listener, for every achievement except our challenges, which it recognises by the id prefix
  `rbr_challenge_` and the category `Challenges`. So never rename an `rbr_*` achievement (here or in
  Achievements - Renewed) or change its condition, and keep that prefix and category for challenges. The
  build reads Achievements - Renewed's CSV (next door or the installed copy) to check every
  `achievement:` id.
- `Balance` - meter text and the New Game Plus - Renewed multiplier, written to sector memory
  `$rbr_ngpMultiplier` (1 + 3% per net point under budget, at least 0.1).
- `ui/RulePickerPanel` - UNGP's picker layout with native UI: one tab per category, each a positive grid over
  a negative grid, with the category's points under the tabs (or the challenge list) on the left; on the right the hovered rule (only the effect that applies, large), the
  picked rules, challenges whose rules are met, points, problems, Confirm / Cancel. Picks go to a working
  copy and are applied on Confirm. `RuleTile` is one tile (area checkbox, icon, level pips, cost): left
  click picks then raises the level, right click lowers it (mouse polled in `advance`); the mirror of a
  picked rule is disabled ("Conflict with X"); a locked rule shows as `[ ? ]` with "Unlocked by". Each tab
  is a page panel built once and moved off screen when hidden (never remove a scrolling TooltipMakerAPI
  with removeComponent). The Challenges tab's header (`challengesHead`, 2.5.0, a Discord request the author passed on:
  "A 'Golden Rule unlock requirement' overview screen, like the Challenge Unlock' screen [...] Doubles as a 'at a
  glance' check-list"; his "the challenge screen can just have a button to "show golden rules / show challenges"")
  counts done challenges or earned golden levels, and "Show golden levels" / "Show challenges" swaps the challenge list
  for `goldenPage` (`fillGolden`, built again whenever it is shown or refreshed): every golden level by category in the
  grids' order (`BY_COST`), Earned / Open (cheat mode or already picked) / Locked, its effect only once open (secret
  as in the detail box), "Unlocked by" from `Unlocks.goldenSource`, and a red line when the rule itself is locked.
  `ChallengeRow` is one challenge with its rule icons and "Enable required rules",
  which replaces the working rules with exactly the required ones; a later pick that breaks that
  challenge, or one with progress, shows a warning box once. `Presets` keeps four saved rule sets in saves/common
  (`rulebook_renewed_presets.json`); the buttons sit next to the tabs. `RuleBookDialog` hosts the picker;
  `RuleBookIntel` is the permanent intel entry with the open button, under the tag Personal and marked
  important once per save. On a new game `RuleBookDialog(true)` shows the message "You have installed Rule
  Book - Renewed." with "Open it now" / "Later" (LunaLib setting "Ask on a new game").
- `RuleBookAbility` - the Rule Book ability (`data/campaign/abilities.csv`, id `rbr_rulebook`): opens the picker,
  like the Achievements ability of Achievements - Renewed ("Add a player skill like achievements renewed",
  Andrzej, 2026-11-15). Every save gets it on load; the mod never puts it on the bar.
- `compat/peerless` - the only package that may name Peerless Skills - Renewed (`checkPeerlessIsolated`; its API is `peerlessrenewed.PeerlessData`).
- `compat/aotd` - the only package that may name AoTD - Vaults of Knowledge (`checkAotdIsolated`; compiled
  against the newest installed `Vok.jar`). `ResearchCost` (Red Tape, Open Archives) changes the research specs,
  not the options, and sets them again on every refresh: Vaults of Knowledge rebuilds them from its CSV on load.
