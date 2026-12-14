# Mars graded sites (experiment)

Design: reject steep terrain before placement, choose median surface elevation, create an apron at the building's floor level, and grade a bounded transition to the original terrain. A registered terrain piece executes before the existing vanilla pool piece, clipped to the current chunk. No extra worldgen dependencies, mixins, background jobs, or global caches.

The existing outpost NBT has its main floor at local Y=4. Keep non-building air below that level excluded from the template. The template pool and structure-set frequency are unchanged.

Parameters: floor_y 4, apron 3 blocks, blend 8 blocks, max_relief 8 blocks over nine height samples, max_earthwork 12 blocks per column. Sites on steeper terrain are skipped, not retried nearby. Unsuitable individual columns (non-natural surface, deep cut, liquids, cave opening at cut level) are left alone. The template still places ordinary air as designed. Not intended for multisegment jigsaw complexes.

## Verify before merging

1. gradlew.bat compileJava
2. Create a fresh Mars world and use /locate structure wahacraft:mechanicus_outpost. Test multiple natural sites, all four rotations, entry height, corners, terrain blend and chunk boundaries.
3. Compare three fresh-world runs per branch, same seed, mods and settings, using /wahacraft pregen planet "wahacraft:mars" 1024 and /wahacraft pregen status. Record chunks/s and actual outpost count (strict relief filter can change the count).
4. Check for worldgen warnings with C2ME/Noisium and test saving/reloading partially generated structures.
5. Keep main unchanged until compilation, visuals and performance are acceptable. Do not benchmark /locate alone as representative of normal generation.
