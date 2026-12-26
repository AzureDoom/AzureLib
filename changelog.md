v3.3.16

### Additions
- N/A

### Fixes
- Fixed GeckoLib trying to load models and animations from AzureLib-only mods when both libraries are installed, which filled the log with errors and could make GeckoLib's resource reload fail.

### Changes
- N/A

### Developer Notes
- GeckoLib now skips your mod's assets if your mod requires `azurelib` and doesn't list `geckolib3` as a dependency. This matches on mod ID, so assets under a different namespace are still scanned.
- Forge: declare `azurelib` with `mandatory=true` in `mods.toml`. Fabric: list it under `depends` in `fabric.mod.json`.
- If your mod uses both libraries, also declare `geckolib3` or its GeckoLib models and animations won't load. An optional dependency is enough (`mandatory=false` on Forge, `suggests` or `recommends` on Fabric).
