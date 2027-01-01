v4.1.18

### Additions
- N/A

### Fixes
- Fixed identity-registered animated items being unable to stack due to differing AzureLib UUIDs.
- Fixed duplicate animation identities when partially splitting item stacks.

### Changes
- Improved animation identity handling when merging, splitting, and transferring item stacks while preserving normal item metadata comparisons.

### Developer Notes
- AzureLib item identities are now ignored during supported stacking operations while remaining intact for animation dispatch and inventory synchronization.
