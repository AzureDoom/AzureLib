v1.0.0

### Additions
- First release for Minecraft Alpha 1.1.2_01 on Ornithe. Requires OSL 0.29.0 or newer.

### Fixes
- N/A

### Changes
- Molang item names now come from OSL's item registry, such as `minecraft:diamond_sword`.
- Lang files are loaded by OSL instead of AzureLib.

### Developer Notes
- Register items through OSL's `ItemRegistry` if you want Molang queries to match them by name.
