
## Project Overview

WesterosBlocks is a Minecraft 1.21.1 Fabric mod that adds thousands of custom blocks with a data-driven JSON definition system. The mod uses a sophisticated block registration and data generation architecture to create blocks from JSON definitions rather than hardcoding them.

**Mod ID**: `westerosblocks`
**Minecraft Version**: 1.21.1
**Mod Loader**: Fabric
**Java Version**: 21

## Build Commands

```bash
# Build the mod (creates JAR in build/libs/)
./gradlew build

# Run Minecraft client with the mod
./gradlew runClient

# Run data generation (generates block states, models, lang files)
./gradlew runDatagen

# Clean build artifacts
./gradlew clean
```

## License

- **Code:** [Apache License 2.0](LICENSE). Copyright WesterosCraft and the WesterosBlocks contributors.
- **Textures, models and sounds:** not covered by Apache. See [LICENSE-ASSETS.md](LICENSE-ASSETS.md). Credit is required and they may not be sold.
- **Third-party art and sounds:** under their own creators' terms. See [CONTRIBUTORS.md](CONTRIBUTORS.md).
