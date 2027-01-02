v1.1.20

### Additions
- Added client-side compatibility with legacy and newer ReachFix versions for animated entity hitboxes.

### Fixes
- Fixed a startup crash when using AzureLib alongside older ReachFix versions, including ReachFix 1.0.8 used by RLCraft.
- Fixed custom animated hitbox targeting being bypassed when ReachFix replaces vanilla entity targeting.

### Changes
- Integrated AzureLib's custom hitbox picking with ReachFix's own targeting logic while preserving its reach calculations, block obstruction checks, and vehicle interaction rules.

### Developer Notes
- Existing vanilla hitbox targeting and server-side ReachFix compatibility remain unchanged.
