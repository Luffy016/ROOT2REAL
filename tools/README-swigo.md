# SWIGO widget poses

`app/src/main/res/drawable-nodpi/swigo_*.webp` are rendered from `widget/swigo-character.js` (the approved renderer, unchanged):

    node tools/render-swigo.mjs build/swigo          # needs Microsoft Edge (headless) for SVG -> PNG
    # then: resize each PNG to 480x398 and save as WebP quality 88 (Pillow), named swigo_<mood>.webp

Each pose bakes in the mood halo, pendant glow, sunglasses (happy) and gold sparkles (proud, celebrating, comeback),
because widgets can't layer or animate. Replace with the final exports from widget/ANDROID_HANDOFF.md section 4, keeping the names.
