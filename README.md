# Biomancy: Waste Disposal

An addon for [Mackery6969's NeoForge 1.21.1 port of Biomancy](https://github.com/Mackery6969/Biomancy).
Living machines eat, so living machines excrete: every craft leaves organic waste behind, and you have to deal with it.

## How it works

- **Waste production:** each finished craft in a **Decomposer**, **Digester** or **Bio-Lab** adds waste units to the machine:
  `(baseWastePerCraft + nutrientsBurned × wastePerNutrient) × machineMultiplier`.
- **Ejection:** at regular intervals, a machine pushes its waste as **Organic Waste** items into any adjacent block tagged
  `#biomancy_waste:accepts_waste` (by default the Cloaca, chests, barrels, hoppers, Storage Sacs and Fleshkin Chests).
- **Clogging:** a machine holding `maxStoredWaste` or more stops crafting and oozes sludge particles until the waste is drained.
  If `spillWhenClogged` is on, it dumps the waste on the ground and keeps working.
- **Cloaca:** a fleshy disposal block. It accepts Organic Waste (from machines, hoppers or by hand), digests one item every
  `digestTime` ticks and drops byproducts (bone meal, bone fragments, bile) into the container below it, or onto the ground.
  You can't pull waste back out of it. Comparators read how full it is.
- **Inspecting a machine:** sneak and right-click it with an empty hand.
- Organic Waste also works in a composter, and the Decomposer can break it down.

All numbers live in the server config (`serverconfig/biomancy_waste-server.toml`). The block tag, the byproduct loot table
(`biomancy_waste:gameplay/cloaca_digestion`) and the recipes can be changed with a datapack.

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

If a Biomancy update renames `MachineBlockEntity#serverTick`, `doesRecipeResultFitIntoOutputInv` or `FuelHandler#addFuelAmount`,
the mixin will fail at startup. Update the targets in `BiomancyMachineMixin` when that happens.
