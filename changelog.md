v1.1.11

### Additions
- Added opt-in automatic sound keyframe playback using existing `sounds.json` definitions, removing the need for individual sound playback callbacks.
- Added built-in sound handlers for entities, block entities, items, and custom animatable types.
- Added contextual sound playback through `AzSoundContext` and `AzSoundContextResolver`.
- Added support for dynamic volume, pitch, sound categories, positional and non-positional playback, and distance attenuation.
- Added support for per-keyframe sound customization and conditional playback suppression.
- Added inverted cubes: a cube flagged `"azurelib:invert_faces": true` in its geometry is rendered inside out (faces wound the other way, normals pointing inward), set with the new **Invert Faces** option in the AzureLib Blockbench plugin. No negative cube dimensions needed.

### Fixes
- N/A

### Changes
- N/A

### Developer Notes
- Automatic sound playback can be enabled through the new `AzAnimationSounds` utility.
- Sound context resolvers provide access to the full `AzSoundKeyframeEvent`, allowing playback properties to be dynamically determined based on the animation, sound identifier, or animatable state.
- Sound definitions and registration remain the responsibility of the mod developer.
- Automatic sound playback is entirely client-side. Developers should account for duplicate playback when using multiple animation controllers or rendering contexts.
- All existing manual sound keyframe implementations remain fully backwards compatible. Automatic playback is entirely opt-in and requires no changes to existing implementations.
