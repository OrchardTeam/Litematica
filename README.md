# Litematica for Eaglercraft

An unofficial port of [Litematica](https://github.com/maruohon/litematica) and [MaLiLib](https://github.com/maruohon/malilib) by masa (Minecraft 1.12.2, Forge) to Eaglercraft 1.8.8. Not made or supported by masa.

## Folders

- `src/main` Litematica, changed for Minecraft 1.8 and Eaglercraft in December 2026
- `malilib` the MaLiLib library, changed the same way
- `src/shim` small replacements for the classes 1.8 and the browser don't have, and `LitematicaHooks`, which the client calls

## What's different

- Schematics are stored in the browser. "Import from PC" and "Download" replace the schematics folder.
- `.litematic`, `.schematic` and vanilla structure `.nbt` files work. Blocks that aren't in 1.8 turn into air.
- Pasting uses `/setblock` in singleplayer too, so it needs cheats and leaves chests empty.
- Saved chests are empty unless the client knows what's in them.
- The schematic is built on the main thread.

## License

LGPL 3 (`COPYING.LESSER.txt` and `COPYING.txt`), the same as Litematica and MaLiLib.
