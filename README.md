# Biomancy: Waste Disposal

An addon for [Mackery6969's NeoForge 1.21.1 port of Biomancy](https://github.com/Mackery6969/Biomancy).
Living machines eat, so living machines excrete: every craft leaves corrosive sludge behind, and you have to deal with it.

## How it works

- **Sludge production:** every finished craft in a **Decomposer**, **Digester**, **Bio-Lab** or **Bio-Forge** adds sludge to the machine:
  `(baseWastePerCraft + nutrientsBurned × wastePerNutrient) × machineMultiplier` mB.
- **Piping it out:** every side of a machine is a normal NeoForge fluid handler. Create pumps, Mekanism pipes and similar can
  **drain sludge** from it, and nutrient fluid can still be **piped in** as before. Machines also push sludge into any adjacent
  fluid handler that accepts it (a Cloaca, a tank, a pipe that takes input).
- **Overflow:** a machine holds `wasteCapacity` mB. In the default `LEAK` mode, a full machine spills a bucket of sludge
  into the world next to it and keeps working. In `CLOG` mode it stops crafting until it's drained instead.
- **Sludge is corrosive,** like stomach acid. Creatures standing in it take damage and get Hunger. Each random tick it rots a
  neighboring block: plants and leaves (`#biomancy_waste:dissolves_in_sludge`) dissolve, grass/podzol/mycelium/farmland/moss turn to dirt, and dirt turns to coarse dirt.
  Leave waste unchecked and the land around your lab dies.
- **Cloaca:** a fleshy disposal block with a sludge tank. It can be filled by pipes or buckets, but nothing can be drained back out of it.
  It digests `digestAmount` mB every `digestTime` ticks and drops byproducts (bone meal, bone fragments, bile) into the
  container below it, or onto the ground. Comparators read how full it is.
- **Inspecting a machine:** sneak and right-click it with an empty hand.

All numbers live in the server config (`serverconfig/biomancy_waste-server.toml`). The tags, the byproduct loot table
(`biomancy_waste:gameplay/cloaca_digestion`) and the recipe can be changed with a datapack.

## Building and testing

The addon hooks Biomancy through string-targeted mixins (`BiomancyMachineMixin`), so it **compiles without Biomancy**:

```bash
./gradlew build
```

To run it, or to run the GameTests against the real machines, put the Biomancy port jar and GeckoLib into `./libs`
(this folder is git-ignored):

```bash
./gradlew runGameTestServer
```

The mixins in `com.mackery6969.biomancywaste.mixin` target these Biomancy members by name: `MachineBlockEntity#serverTick`,
`doesRecipeResultFitIntoOutputInv`, `FuelHandler#addFuelAmount`, each machine's `getFluidConsumer()`, `BioForgeBlockEntity#serverTick`,
and `BioForgeMenu#consumeCraftingIngredients` / `canCraft` / the `bioforge` field. If the port renames one of them, the game fails at
startup (or when the Bio-Forge menu first opens). Update the matching mixin when that happens.
