# Dev instructions (internal)

Notes for maintainers and collaborators on **iska_lib** and AMDT consumer mods.  
Consumer-specific copy also lives in `Another-Industrialization-…/DEV_INSTRUCTIONS.md`.

## iska_lib API vs consumer mods

### Library — OK
- Recyclable **code** (machine engine, GUI helpers, power SPI, factory geometry, locks/marks, …)
- Recyclable **sounds** and **textures** (generic bars, slots, panels, shared SFX)
- Generic lang only: power labels (RF/FE/UF), generic port roles (Input / Output / Both)

### Consumer mods — keep there
- Machine **block/item names**, **mode** names, typed sector / HUD labels
- Register sector display names on `PortColorRegistry` with consumer `gui.<mod>.*` keys
- Layouts, BE, recipes, JEI, auto-assemble, fat Screen/Menu wrappers

### Port colors
- Lib defaults: **colors** only for common slot-block ids
- Consumers add **names** (and may override colors)

## Machine engine (WIP)
- `@apiNote` on layout/storage/BE: **not for public mods yet** — private WIP consumers only until marked ready
- Every machine BE has **`ownerPlayer`** (nullable until claimed; adding it must not break worlds without owner)
- **Released** builds: breaking persisted BE shape (slots, NBT keys, handler sizes) must migrate. Prefer `machineDataVersion` + path. Trap: NeoForge `StacksResourceHandler.deserialize` can shrink/grow to NBT length — re-align to layout after load
- **IDE-only** throwaway worlds: migration optional

## Power
- Technical id/NBT: `fe`; UI default label **RF** via `PowerDisplayNames` (overridable / clearable)
- Tank-as-power = existing FLUID/GAS SlotBlock **mB**, not a second energy storage
- Multi-channel produce/consume; layout `.power(...)`; `MachineFuelBurn` in lib

## GUI extraction (status)
Already in lib (among others): lock/port/factory grid, FactoryController SPI, power channels, ChromeLayout, SideConfigSlotOverlay, MachineGuiHost/Descriptor.  
Still in consumers: fat `MachineScreen` / `MachineMenu`, concrete IO grids, modes, JEI ghost.

Packages of interest:

```
net.unfamily.iskalib.client.gui.machine
net.unfamily.iskalib.machine.gui
net.unfamily.iskalib.machine.port
net.unfamily.iskalib.machine.lock
net.unfamily.iskalib.machine.factory
net.unfamily.iskalib.machine.power
```

## Minecraft / NeoForge 26.+ conventions
- Prefer a NeoForge version **slightly older** than latest when bumping (only when asked to change versions)
- `@OnlyIn` is **deprecated** — do not use for new code
- Recipe JSON syntax changed — verify before add/modify
- Item models need **both** `assets/<mod>/items/` and `assets/<mod>/models/item/`
- Do **not** nest two GUI classes; use one GUI with sub-menus
- New logs: gate under config (`dev` / `logging`); ask how to enable/disable before wiring

## Versions / git
- Do not bump project versions unless asked
- Do not push/commit unless explicitly requested for that change
- Do not scan unrelated mods for “references” unless they are a dependency or explicitly requested
