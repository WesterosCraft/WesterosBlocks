# WesterosBlocks

Thousands of decorative building blocks for the [WesterosCraft](https://westeroscraft.com/) server and modpack. Blocks are declared in JSON (`src/main/resources/definitions/WesterosBlocks.json`) and turned into blocks, models, tags and translations at startup and in datagen.

Minecraft 1.21.1, Fabric, Java 21. Mod id `westerosblocks`. Install on both client and server.

- Download: [Modrinth](https://modrinth.com/mod/westerosblocks), or the [WesterosCraft modpack](https://modrinth.com/modpack/the-westeroscraft-modpack)
- Player guide: [westeroscraft.com/docs/modpack/westerosblocks](https://westeroscraft.com/docs/modpack/westerosblocks)
- Block definition format: [wiki](https://github.com/WesterosCraft/WesterosBlocks/wiki) and the JSON schemas in `schemas/`
- Contributor and agent notes: [AGENTS.md](AGENTS.md), [docs/](docs/)

## Requirements

- [Fabric API](https://modrinth.com/mod/fabric-api) 0.116.19 or newer
- [AzureLib](https://modrinth.com/mod/azurelib) 3.2.11 or newer
- [Shield API](https://modrinth.com/mod/shield-api) 2.2.0 or newer
- Recommended on clients: [Polytone](https://modrinth.com/mod/polytone) and [WesterosContinuity](https://modrinth.com/mod/westeroscontinuity), which the textures are made for

## Building

```bash
./gradlew runDatagen   # generate blockstates, models, tags and lang first
./gradlew build        # jar in build/libs/
./gradlew runClient    # dev client
```

The datagen output in `src/main/generated/` is committed. Whenever you change the definitions or an exporter, rerun `runDatagen` and commit what it changes, so blockstate changes show up in the diff for review.

At each release, run `./gradlew updateKnownBlocks` after `runDatagen` and commit the refreshed `definitions/known_blocks.json`: the startup check that keeps existing worlds loading compares against it.

## License

- **Code:** [Apache License 2.0](LICENSE). Copyright WesterosCraft and the WesterosBlocks contributors.
- **Textures, models and sounds:** not covered by Apache. See [LICENSE-ASSETS.md](LICENSE-ASSETS.md). Credit is required and they may not be sold.
- **Third-party art and sounds:** under their own creators' terms. See [CONTRIBUTORS.md](CONTRIBUTORS.md).
