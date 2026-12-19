v4.1.4

### Additions
- N/A

### Fixes
- Fixed inverted cube rendering on Minecraft 26.1.2 by restoring back-face culling with `RenderTypes.entityCutoutCull()`, matching the behavior of earlier Minecraft versions.
- Corrected default render types to account for Minecraft's changes to culling behavior.
- Fixed per-bone texture overrides to preserve the original render type's culling behavior.
- Preserved existing non-culling behavior for item, armor, and translucent block entity renderers.

### Changes
- N/A

### Developer Notes
- N/A
