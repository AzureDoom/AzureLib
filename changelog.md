v3.2.16

### Additions
- N/A

### Fixes
- Fixed GeckoLib trying to load models and animations from AzureLib-only mods when both libraries are installed, which filled the log with warnings and parsing errors.

### Changes
- N/A

### Developer Notes
- GeckoLib now skips your mod's assets if your mod requires `azurelib` and doesn't list `geckolib` as a dependency. This matches on mod ID, so assets under a different namespace are still scanned.
- NeoForge: declare `azurelib` with `type = "required"` in `neoforge.mods.toml`. Fabric: list it under `depends` in `fabric.mod.json`.
- If your mod uses both libraries, also declare `geckolib` or its GeckoLib models and animations won't load. An optional dependency is enough (`type = "optional"` on NeoForge, `suggests` or `recommends` on Fabric).
