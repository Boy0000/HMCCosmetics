# Menu System (3.0 rework)

The menu system is built from three layers:

- **`Menu`** — the parsed definition of a menu file: title, rows, permission,
  cooldown, refresh rate and a list of panes.
- **`MenuPane`** — a named region of slots with a *content source* and optional
  scroll behavior.
- **`MenuView`** — the per-open runtime instance holding all viewer state:
  scroll offsets, directory navigation, search filter.

Legacy menus (a top-level `items:` block) keep working unchanged: they are loaded
as a single static pane covering the whole inventory.

## Pane schema

```yaml
title: "<white>All Hats"
rows: 4
permission: hmccosmetics.menu.hats   # optional
clickCooldown: 200                   # optional, ms
refreshRate: -1                      # optional, ticks (-1 = off)
panes:
  content:                           # pane id, referenced by control actions
    slots: ["0-26"]                  # viewport; numbers and inclusive ranges
    source: cosmetics                # static | cosmetics | directory | sets
    # ... source-specific options below
  footer:
    slots: ["27-35"]
    source: static
    items: { ... }                   # same item schema as legacy menus
```

Panes are rendered in declaration order; overlapping panes overwrite earlier ones.

## Content sources

### `static`
The legacy `items:` block, scoped to a pane. Item slots are pane-local viewport
indices. Supports the same keys as before: `slots`, `item`, `type`, `priority`,
`actions`, `equippedItem`, `lockedItem`.

### `cosmetics`
Auto-populates from the cosmetic registry.

```yaml
source: cosmetics
filter:
  slot: HELMET             # CosmeticSlot or list of slots
  permission-only: false   # hide cosmetics the viewer cannot equip
  dyeable: true            # optional
  include: [beanie]        # whitelist
  exclude: [frog_hat]      # blacklist
sort: [weight, name]       # sort chain (see Sorting)
item-template:             # optional; material defaults to the cosmetic's own
  lore:
    - "<gray>Enabled: <#6D9DC5>%HMCCosmetics_equipped_<cosmetic_id>%"
equipped-item-template: { ... }   # optional, like per-item equippedItem
locked-item-template: { ... }     # optional, like per-item lockedItem
actions: { onEquip: [...], onUnequip: [...] }  # optional, applied per cosmetic
```

Template strings support the `<cosmetic_id>` placeholder.

### `directory`
Browses the cosmetic category tree like a file manager. Categories come from the
folder structure under `cosmetics/` (e.g. `cosmetics/hats/event/spooky.yml` puts
its cosmetics in `hats/event`) or an explicit `category:` field on the cosmetic.
Cosmetics registered by other plugins land in the `other` category.

```yaml
source: directory
root: ""                   # category path to start at
sort: [weight, name]
include-sets: false        # list sets whose category: matches the browsed path
directory-item:            # default folder icon
  material: CHEST
  name: "<yellow><directory_name>"   # also <directory_path>
layout:                    # per-category overrides
  "hats":
    name: "<green>Hats"
    icon: { material: LEATHER_HELMET }
    weight: 10             # higher = listed first
```

Clicking a folder navigates into it (view state — no extra menu files needed).
A `[BACK] <pane>` action navigates one level up.

### `sets`
Lists cosmetic sets. Supports `filter.include`, `filter.exclude`,
`filter.permission-only` and the same template blocks with `<set_id>`.
Sets without a display item (no set `item:` and no template material) are skipped.

## Scrolling

Any pane with flowing content (`cosmetics`, `directory`, `sets`) can scroll:

```yaml
scroll:
  mode: PAGINATED          # PAGINATED (whole viewport) | LINE (one row/column)
  direction: VERTICAL      # VERTICAL | HORIZONTAL (also sets fill order)
  filler:                  # optional item for empty viewport slots
    material: GRAY_STAINED_GLASS_PANE
    name: " "
```

Controls — either actions on any item:

```
[PAGE]   <pane> next|previous|first|last
[SCROLL] <pane> up|down|left|right [lines]
```

or the `control` item type, which can hide itself at the bounds:

```yaml
type: control
pane: content
control: next              # next | previous | first | last (or up/down/left/right)
hide-when-unusable: true
```

## Sorting

`sort:` chains comparator tokens: `name`, `slot`, `category`, `weight`
(higher `menu.weight` on the cosmetic sorts first). Plugins can register more via
`MenuSorting.register(id, comparator)`.

Cosmetic-side metadata:

```yaml
my_hat:
  slot: HELMET
  category: "hats/event"   # optional, overrides folder-derived category
  menu:
    weight: 10             # optional sort weight
```

## Cosmetic sets

Defined in the `sets/` folder; equipping a set equips every member into its slot.

```yaml
royal_outfit:
  permission-mode: SET     # SET (own node) | MEMBERS (need every member's perm)
  permission: hmccosmetics.set.royal
  equipped-when: ALL       # ALL | ANY
  equip-mode: OVERWRITE    # OVERWRITE | KEEP_EXISTING
  category: "sets"         # optional, for directory panes with include-sets
  cosmetics: [royal_crown, royal_cape]
  item: { material: ..., name: "<gold>Royal Outfit" }
```

Menu usage: `type: cosmetic-set` with `set: royal_outfit` (works in legacy and
pane menus). Placeholder: `%HMCCosmetics_equipped_set_<id>%`.

API: `PlayerSetEquipEvent` / `PlayerSetUnequipEvent` (cancellable; per-member
cosmetic events still fire afterwards), `CosmeticHolder#addCosmetics(Collection)`.

## Search (Minecraft 1.21.6+)

The `[SEARCH]` action opens a dialog input filtering all dynamic panes of the open
menu (case-insensitive match on cosmetic id and display name; directory panes
flatten to the whole subtree). The filter clears when navigating or closing.
On servers below 1.21.6 the `searchUnavailable` message is sent instead; the
dialog code lives in the separate `dialog` module and is never classloaded there.

## Extending

- `Types.addType(Type)` — custom item types. Override the `MenuEntryContext`
  variants of `run`/`setItem` (and `shadeProfile`) to support generated entries
  and shading; node-based methods keep working for existing types.
- `PaneContentSources.register(id, factory)` — custom pane sources.
- `MenuSorting.register(id, comparator)` — custom sort tokens.
- `Actions.addAction(Action)` — custom click actions, unchanged.
