# SWIGO widget frames

`app/src/main/res/drawable-nodpi/swigo_*.webp` are rendered from `widget/swigo-character.js` (the approved renderer, unchanged):

    node tools/render-swigo.mjs build/swigo     # needs Microsoft Edge (headless) for SVG -> PNG
    # then: resize each PNG to 400x332 and save as WebP quality 85 (Pillow), named swigo_<name>.webp

- `swigo_<mood>`: one pose per mood with the halo, pendant glow, sunglasses (happy) and sparkles baked in.
- `swigo_<pose>_b`: the same pose with the eyes shut, for blinks.
- `swigo_pat_squish`, `swigo_celebrating_r1..r4`: squash and sway frames.

The widget plays them as 8-frame loops in a ViewFlipper (`widget/Clips.kt`, `res/layout/swigo_flip_*.xml`):
bob and tremble come from padding nudges, so they need no extra images. Replace with final exports keeping the names.
