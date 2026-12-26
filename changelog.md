v1.1.17

### Additions
- N/A

### Fixes
- Fixed GeckoLib trying to load models and animations from AzureLib-only mods when both libraries are installed, which filled the log with errors.

### Changes
- N/A

### Developer Notes
- GeckoLib now skips your mod's assets if your mod requires `azurelib` and doesn't list `geckolib3` as a dependency. This matches on mod ID, so assets under a different namespace are still scanned.
- Declare it in your `@Mod` annotation with `dependencies = "required-after:azurelib"`.
- If your mod uses both libraries, also declare `geckolib3` or its GeckoLib models and animations won't load. An optional dependency is enough: `"required-after:azurelib;after:geckolib3"`.
