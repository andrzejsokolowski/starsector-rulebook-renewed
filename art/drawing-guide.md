# Drawing rule sprites

Rule Book - Renewed is a Starsector mod. Each of its rules has a 128 x 128 sprite, shown at 64 px on a dark teal
screen. The author's rules for them (2026-12-09, after he rejected the 1.10 set):

- "very uncreative sprites [...] Why is grump tenants not just a sad face instead of a happy face?"
- "Slow hangars is just a arrow in a dome. It could have been A clumsy plane pre-flight check icon. Clogged engines is
  a right arrow. It could have actually been an engine sprite. Cmon, be creative!"
- "you're banned from using the down/up arrows as well as skull icons."
- "you need to get creative with how you make a sprite. It needs to resemble the effect. A prime example of how to do
  it good is Wholesale shells, Blood lust, Explosive sniper, Plated foes"
- "all sprites must be unique."
- "I just told you you can use COLOR. COLOR in general."

So: every sprite is a small picture of a THING that shows the rule's effect. A player must get the idea in a second.

## Hard rules

- No arrows of any kind as a "more / less / up / down" sign. No skulls. No plus or minus signs as the idea.
- No words. A single symbol only where the concept names one (7 7 7, %, L, an omega).
- Every sprite must look different from every other sprite: different silhouette, not the same drawing recoloured.
  Look at the pictures that already exist (see "What to look at") and do not repeat them.
- Keep the concept you were given unless it cannot be made readable; then pick another THING that shows the same
  effect, and say so in your report.

## How the renderer reads an SVG

viewBox `0 0 128 128`. Each element is one of:

- **Body**: a shape with a DARK fill (use `{f}`: `#175A36` on a positive rule, `#661F28` on a negative rule), usually
  with a stroke in `{l}` (`#3CEB8C` / `#FF5064`). It is drawn solid, fill and stroke together, in the rule's colour:
  green for a positive rule, red for a negative rule. The body carries the main silhouette.
- **Detail**: a bright line or bright-filled shape (colour `{l}`) with no dark fill. INSIDE a body it is cut out of
  the body (an engraved, see-through line: eyes, panel lines, cracks, a door). OUTSIDE any body it is drawn solid in
  the rule's colour (a ground line, a thin antenna).
- **Accent**: any element with `data-accent="1"`. It keeps its own fill and stroke colours and is drawn on top of
  everything. Use it for what really has another colour: flames orange and yellow, coins and stars gold, glass,
  ice and energy cyan or blue, metal steel grey, wood brown, rust, a red heart, a white page. Dark accents work too.
  Accents cannot be cut by details; build them from several accent elements.
- Groups with `transform` work. Do not use masks, gradients, filters, text elements or `<use>`.

Everything gets the same finish (scanlines, lighter at the top, a glow), so draw flat shapes.

Palette that works on the dark screen: gold `#FFD84A`, orange `#FF9A3C`, yellow `#FFE95C`, white `#F2F5FA`, steel
`#AEB9C8`, dark steel `#6E7A8C`, cyan `#7FE3FF`, blue `#4AA8FF`, pink `#FF7FA8`, brown `#A9743A`, rust `#C8642D`,
leaf green `#7BE04A` (on red rules), red `#FF5A5A` (on green rules), purple `#B57BFF`, ink `#232838` (only over
something light). Very dark colours vanish on the dark screen.

## Drawing rules that make a sprite readable at 64 px

- One big idea per sprite, filling most of the square. Stay inside 6 to 122.
- The body should be at least half of what you see; accents are the telling details, not the whole picture.
- Strokes 5 to 8 wide. Nothing smaller than about 5 px matters. Cut lines at least 4 wide.
- Two or three accent colours at most.
- A mirrored pair (a rule and its opposite) must be two different pictures, not one picture flipped in colour.

## Work loop

1. Draw `art/rules/<name>.svg` (viewBox 0 0 128 128), render it with `python art/render_icons.py <name>`.
2. Look at the PNG at 128 px and at 64 px (the size the game draws). Fix blobs, cropped parts, things too small, accents
   that hide the body.
3. `python art/render_icons.py --check` before a release: it fails on two sprites with the same shape and lists the
   ones that look alike. The build also fails when two rules share an icon file or two files are the same picture.
