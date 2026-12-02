v4.1.0

### Additions
- Added the Simple API, providing a simplified approach to registering animators, renderers, and animation controllers.
- Added blend spaces for blending animations based on configurable input values.
- Added animation pose weighting and improved animation sequence and stage playback support.
- Added bone sockets and attachments, allowing models and rendered objects to attach to animated bones.
- Added bone-based hitboxes with configurable damage multipliers, interaction zones, and anchor points.
- Added solid and platform colliders, allowing entities to stand on or collide with animated bones.
- Added limb health and severing support.
- Added inverse kinematics (IK) support.
- Added secondary motion through configurable spring bones, including collision support and maximum deflection limits.
- Added support for Bedrock `poly_mesh` geometry, including smooth shading, skinning, and configurable mesh parts.
- Added support for clipping cube UV coordinates using `clip_uvs`.
- Added independent emissive maps with grayscale brightness control, animated texture support, and per-bone glow customization.
- Added overlay model layers.
- Added configurable translucency sorting for rendered geometry.
- Added first-person armor rendering support.
- Added morph compatibility support.

### Fixes
- Fixed spring bone chains excessively rotating or flipping when constrained by collisions or distant particle positions.
- Fixed spring bone simulation being evaluated multiple times when certain HUD mods render animated entities.
- Fixed cloned items retaining the original item's AzureLib animation identity.
- Fixed bones scaled to zero on all three axes continuing to render collapsed geometry.
- Fixed resource pack metadata warnings on both Fabric and NeoForge.
- Fixed rendering API incompatibilities introduced during the backport from Minecraft 26.3 to 26.1.2.

### Changes
- Backported the latest AzureLib features and improvements from the Minecraft 26.3 branch to 26.1.2.
- Reworked the MoLang system, including expression compilation and evaluation improvements.
- Improved animation performance on models with large bone counts by using fixed bone arrays and skipping animation channels that have returned to their bind pose.
- Improved animation controller blending, transitions, and procedural animation handling.
- Improved item animation identity management and animator caching.
- Improved rendering performance and geometry processing.
- Improved animated texture handling, including independent emissive texture animation.
- Improved bone matrix tracking and attachment transformations.
- Improved Fabric and NeoForge integration.
- Expanded the documentation with guides and examples covering the newly backported features.
- Updated Blockbench documentation, including rigging, mesh creation, animation, exporting, and the AzureLib Rig Panel.

### Developer Notes
- `AzCachedBoneUpdateUtil` now provides overloads accepting an `AzBoneSnapshot` directly and returning whether the animation channel is at rest. Existing `Map` overloads remain supported.
- Added `AzBoneCache#invalidateBoneArrays()`. Call this when directly replacing or removing entries in `getBoneSnapshotsByName()`. Changing existing snapshot values does not require invalidation.
- Bones scaled to zero on all three axes no longer render their descendants. Tracked matrices and per-bone render layers are not updated for the affected subtree.
- Added `AzSpringBone.Builder#maxDeflection(degrees)` to limit how far a spring bone can rotate away from its animated direction during a single solve. Defaults to 180 degrees.
- Mesh parts configured with `"shading": "smooth"` support averaged vertex normals and a configurable `smooth_angle`, defaulting to 60 degrees. Meshes using flat shading retain their exported normals.
- Armor trim rendering continues to use the Minecraft 26.1.2 texture atlas system rather than the dynamic palette system introduced in 26.3.
- Features introduced by this backport are available on both Fabric and NeoForge.