package com.hibiscusmc.hmccosmetics.gui;

import com.hibiscusmc.hmccosmetics.api.events.PlayerMenuCloseEvent;
import com.hibiscusmc.hmccosmetics.api.events.PlayerMenuOpenEvent;
import com.hibiscusmc.hmccosmetics.config.Settings;
import com.hibiscusmc.hmccosmetics.cosmetic.CosmeticHolder;
import com.hibiscusmc.hmccosmetics.user.CosmeticUser;
import com.hibiscusmc.hmccosmetics.util.MessagesUtil;
import com.hibiscusmc.hmccosmetics.gui.entry.FillerMenuEntry;
import com.hibiscusmc.hmccosmetics.util.scheduler.Cancellable;
import com.hibiscusmc.hmccosmetics.util.scheduler.HMCCScheduler;
import dev.triumphteam.gui.builder.item.ItemBuilder;
import dev.triumphteam.gui.components.GuiType;
import dev.triumphteam.gui.guis.Gui;
import dev.triumphteam.gui.guis.GuiItem;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.DyedItemColor;
import me.lojosho.hibiscuscommons.hooks.Hooks;
import me.lojosho.hibiscuscommons.util.AdventureUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * A per-open instance of a {@link Menu}: owns the backing inventory, the viewer,
 * the holder and all mutable view state, and performs rendering and shading.
 */
public class MenuView {

    private static final Map<UUID, MenuView> OPEN_VIEWS = new ConcurrentHashMap<>();
    private static final int MAX_OFFSET = 1_000_000;

    private final Menu menu;
    private final Player viewer;
    private final CosmeticHolder holder;
    private final Gui gui;
    private final AtomicReference<Cancellable> refreshTask = new AtomicReference<>();
    private final Map<String, Integer> paneOffsets = new HashMap<>();
    /** Per-pane [offset, maxOffset] from the last resolve, used to clamp steps and hide controls. */
    private final Map<String, int[]> paneBounds = new HashMap<>();
    /** Per-pane category path for directory navigation; absent means the pane's configured root. */
    private final Map<String, String> navPaths = new HashMap<>();
    /** Search filter applied to dynamic pane sources; empty means no filter. */
    private String searchFilter = "";

    public MenuView(@NotNull Menu menu, @NotNull Player viewer, @NotNull CosmeticHolder holder) {
        this.menu = menu;
        this.viewer = viewer;
        this.holder = holder;

        final Component component = AdventureUtils.MINI_MESSAGE.deserialize(Hooks.processPlaceholders(viewer, menu.getTitle()));
        this.gui = Gui.gui()
                .title(component)
                .type(GuiType.CHEST)
                .inventory((title, owner, type) -> Bukkit.createInventory(owner, menu.getRows() * 9, title))
                .create();

        gui.setDefaultClickAction(event -> event.setCancelled(true));

        gui.setOpenGuiAction(event -> {
            Runnable run = () -> {
                if (gui.getInventory().getViewers().isEmpty() && refreshTask.get() != null) {
                    refreshTask.get().cancel();
                    refreshTask.set(null);
                }

                updateMenu();
            };

            if (menu.getRefreshRate() != -1) {
                refreshTask.set(HMCCScheduler.runEntityTimer(viewer, run, 1, menu.getRefreshRate()));
            } else {
                run.run();
            }
        });

        gui.setCloseGuiAction(event -> {
            if (holder instanceof CosmeticUser user) {
                PlayerMenuCloseEvent closeEvent = new PlayerMenuCloseEvent(user, menu, event.getReason());
                HMCCScheduler.runEntity(viewer, () -> Bukkit.getPluginManager().callEvent(closeEvent));
            }

            OPEN_VIEWS.remove(viewer.getUniqueId(), this);

            Cancellable existing = refreshTask.getAndSet(null);
            if (existing != null) existing.cancel();
        });
    }

    /**
     * The view currently open for a player, if any. Used by actions that mutate
     * view state ({@code [PAGE]}, {@code [SCROLL]}).
     */
    @Nullable
    public static MenuView getOpenView(@NotNull UUID uuid) {
        return OPEN_VIEWS.get(uuid);
    }

    @NotNull
    public Menu getMenu() {
        return menu;
    }

    @NotNull
    public Player getViewer() {
        return viewer;
    }

    @NotNull
    public CosmeticHolder getHolder() {
        return holder;
    }

    @NotNull
    public Gui getGui() {
        return gui;
    }

    public void open() {
        Runnable openGuiTask = () -> {
            OPEN_VIEWS.put(viewer.getUniqueId(), this);
            gui.open(viewer);
            updateMenu(); // fixes shading? I know I do this twice but it's easier than writing a whole new class to deal with this shit
        };

        // API
        if (holder instanceof CosmeticUser user) {
            PlayerMenuOpenEvent event = new PlayerMenuOpenEvent(user, menu);
            HMCCScheduler.runEntity(viewer, () -> {
                Bukkit.getPluginManager().callEvent(event);
                if (!event.isCancelled()) {
                    openGuiTask.run();
                }
            });
        }
        // Internal
        else {
            HMCCScheduler.runEntity(viewer, openGuiTask);
        }
    }

    public void updateMenu() {
        Map<Integer, List<MenuEntry>> slots = resolveSlots();

        int row = 0;
        switch (Settings.getShadingType()) {
            case TEXT -> {
                StringBuilder title = new StringBuilder(menu.getTitle());
                for (int i = 0; i < gui.getInventory().getSize(); i++) {
                    // Handles the title
                    if (i % 9 == 0) {
                        if (row == 0) {
                            title.append(Settings.getFirstRowShift()); // Goes back to the start of the gui
                        } else {
                            title.append(Settings.getSequentRowShift());
                        }
                        row += 1;
                    } else {
                        title.append(Settings.getIndividualColumnShift()); // Goes to the next slot
                    }

                    boolean occupied = false;

                    List<MenuEntry> entries = slots.get(i);
                    if (entries != null && !entries.isEmpty()) {
                        updateItem(i, entries, null);

                        ShadeProfile profile = entries.getFirst().shadeProfile(this);
                        if (profile != null) {
                            switch (profile.state()) {
                                case EQUIPPED -> title.append(Settings.getEquippedCosmeticColor());
                                case EQUIPPABLE -> title.append(Settings.getEquipableCosmeticColor());
                                case LOCKED -> title.append(Settings.getLockedCosmeticColor());
                            }
                            occupied = true;
                        }
                    }
                    if (occupied) {
                        title.append(Settings.getBackground().replaceAll("<row>", String.valueOf(row)));
                    } else {
                        title.append(Settings.getClearBackground().replaceAll("<row>", String.valueOf(row)));
                    }
                }
                MessagesUtil.sendDebugMessages("Updated menu with title " + title);
                gui.updateTitle(AdventureUtils.MINI_MESSAGE.deserialize(Hooks.processPlaceholders(viewer, title.toString())));
            }
            case MODERN -> {
                TextColor equippableColor = resolveStateColor(Settings.getEquipableCosmeticColor());
                TextColor equippedColor = resolveStateColor(Settings.getEquippedCosmeticColor());
                TextColor lockedColor = resolveStateColor(Settings.getLockedCosmeticColor());

                for (int i = 0; i < gui.getInventory().getSize(); i++) {
                    List<MenuEntry> entries = slots.get(i);
                    if (entries == null || entries.isEmpty()) continue;
                    MenuEntry first = entries.getFirst();
                    updateItem(i, entries, (itemStack -> {
                        ShadeProfile profile = first.shadeProfile(this);
                        if (profile == null) return;

                        if (profile.itemModel() != null) itemStack.setData(DataComponentTypes.ITEM_MODEL, profile.itemModel());

                        DyedItemColor.Builder builder = DyedItemColor.dyedItemColor();
                        switch (profile.state()) {
                            case EQUIPPED -> builder.color(Color.fromRGB(equippedColor.value()));
                            case EQUIPPABLE -> builder.color(Color.fromRGB(equippableColor.value()));
                            case LOCKED -> builder.color(Color.fromRGB(lockedColor.value()));
                        }

                        itemStack.setData(DataComponentTypes.DYED_COLOR, builder.build());
                    }));
                }
            }
            case null, default -> {
                for (int i = 0; i < gui.getInventory().getSize(); i++) {
                    List<MenuEntry> entries = slots.get(i);
                    if (entries != null && !entries.isEmpty()) {
                        updateItem(i, entries, null);
                    }
                }
            }
        }
    }

    /**
     * Steps a pane's scroll offset (pages for PAGINATED, lines for LINE). The new
     * offset is clamped against the pane's content on the next render.
     */
    public void step(@NotNull String paneId, int delta) {
        int current = paneOffsets.getOrDefault(paneId, 0);
        setOffset(paneId, current + delta);
    }

    public void setOffset(@NotNull String paneId, int offset) {
        paneOffsets.put(paneId, Math.max(0, Math.min(offset, MAX_OFFSET)));
    }

    /**
     * The category path a directory pane is currently browsing, or null when it is
     * at its configured root.
     */
    @Nullable
    public String getNavPath(@NotNull String paneId) {
        return navPaths.get(paneId);
    }

    /**
     * Navigates a directory pane into a category path, resetting its scroll offset
     * and clearing any active search filter.
     */
    public void navigateInto(@NotNull String paneId, @NotNull String path) {
        navPaths.put(paneId, path);
        searchFilter = "";
        setOffset(paneId, 0);
    }

    /**
     * The active search filter; empty when none is set.
     */
    @NotNull
    public String getSearchFilter() {
        return searchFilter;
    }

    /**
     * Applies a search filter and reopens the view (showing a dialog closes the
     * backing inventory). Scroll offsets reset; navigation state survives.
     */
    public void applySearch(@Nullable String filter) {
        searchFilter = filter == null ? "" : filter.trim();
        paneOffsets.replaceAll((paneId, offset) -> 0);
        open();
    }

    /**
     * Navigates a directory pane one level up (the parent category, or back to the
     * pane's root). Returns false if the pane is already at its root.
     */
    public boolean navigateBack(@NotNull String paneId) {
        String current = navPaths.get(paneId);
        if (current == null) return false;
        int split = current.lastIndexOf('/');
        if (split <= 0) {
            navPaths.remove(paneId);
        } else {
            navPaths.put(paneId, current.substring(0, split));
        }
        setOffset(paneId, 0);
        return true;
    }

    /**
     * Whether stepping a pane by the given delta would change its window, based on
     * the bounds computed during the last render. False for non-scrollable panes.
     */
    public boolean canStep(@NotNull String paneId, int delta) {
        int[] bounds = paneBounds.get(paneId);
        if (bounds == null) return false;
        int target = bounds[0] + delta;
        return target >= 0 && target <= bounds[1];
    }

    /**
     * Resolves every pane's content onto absolute inventory slots. Panes are
     * processed in declaration order; overlapping panes overwrite earlier ones.
     */
    @NotNull
    private Map<Integer, List<MenuEntry>> resolveSlots() {
        Map<Integer, List<MenuEntry>> bySlot = new HashMap<>();
        for (MenuPane pane : menu.getPanes()) {
            PaneContent content = pane.getSource().resolve(this);
            List<Integer> viewport = pane.getSlots();

            content.getPositioned().forEach((index, entries) -> {
                if (index < 0 || index >= viewport.size()) return;
                bySlot.put(viewport.get(index), entries);
            });

            PaneScroll scroll = pane.getScroll();
            if (scroll == null) {
                // Flowing entries fill the viewport in order, skipping positioned indices.
                int viewportIndex = 0;
                for (MenuEntry entry : content.getFlowing()) {
                    while (viewportIndex < viewport.size() && content.getPositioned().containsKey(viewportIndex)) viewportIndex++;
                    if (viewportIndex >= viewport.size()) break;
                    bySlot.put(viewport.get(viewportIndex++), List.of(entry));
                }
            } else {
                resolveScrollingPane(pane, scroll, content.getFlowing(), bySlot);
            }
        }
        return bySlot;
    }

    /**
     * Windows a scrollable pane's flowing entries onto its viewport. The viewport is
     * reordered to the scroll axis (row-major for VERTICAL, column-major for HORIZONTAL)
     * so LINE mode shifts exactly one row/column per step.
     */
    private void resolveScrollingPane(@NotNull MenuPane pane, @NotNull PaneScroll scroll, @NotNull List<MenuEntry> flowing, @NotNull Map<Integer, List<MenuEntry>> bySlot) {
        List<Integer> fillOrder = new ArrayList<>(pane.getSlots());
        int lineCount;
        if (scroll.direction() == PaneScroll.Direction.HORIZONTAL) {
            fillOrder.sort(Comparator.comparingInt((Integer slot) -> slot % 9).thenComparingInt(slot -> slot / 9));
            lineCount = (int) fillOrder.stream().map(slot -> slot % 9).distinct().count();
        } else {
            fillOrder.sort(Comparator.comparingInt((Integer slot) -> slot / 9).thenComparingInt(slot -> slot % 9));
            lineCount = (int) fillOrder.stream().map(slot -> slot / 9).distinct().count();
        }

        int viewportSize = fillOrder.size();
        int stride = Math.max(1, Math.ceilDiv(viewportSize, Math.max(1, lineCount)));
        int total = flowing.size();

        int maxOffset;
        int step;
        if (scroll.mode() == PaneScroll.Mode.PAGINATED) {
            step = viewportSize;
            maxOffset = Math.max(0, Math.ceilDiv(total, Math.max(1, viewportSize)) - 1);
        } else {
            step = stride;
            maxOffset = Math.max(0, Math.ceilDiv(total, stride) - lineCount);
        }

        int offset = Math.max(0, Math.min(paneOffsets.getOrDefault(pane.getId(), 0), maxOffset));
        paneOffsets.put(pane.getId(), offset);
        paneBounds.put(pane.getId(), new int[]{offset, maxOffset});

        int skip = Math.min(offset * step, total);
        List<MenuEntry> window = flowing.subList(skip, Math.min(skip + viewportSize, total));

        for (int i = 0; i < viewportSize; i++) {
            if (i < window.size()) {
                bySlot.put(fillOrder.get(i), List.of(window.get(i)));
            } else if (scroll.filler() != null) {
                bySlot.put(fillOrder.get(i), List.of(new FillerMenuEntry(scroll.filler())));
            }
        }
    }

    private void updateItem(int slot, @NotNull List<MenuEntry> entries, @Nullable Consumer<ItemStack> shading) {
        for (MenuEntry entry : entries) {
            ItemStack modifiedItem = entry.render(this, slot);
            if (modifiedItem == null) continue;
            if (shading != null) {
                // Shading decoration is best-effort: a failure here must never stop the item from
                // being placed, otherwise the whole menu renders empty.
                try {
                    shading.accept(modifiedItem);
                } catch (Exception e) {
                    MessagesUtil.sendDebugMessages("Failed to apply shading to menu item in slot " + slot + ": " + e.getMessage());
                }
            }
            if (modifiedItem.getType().isAir()) continue;
            GuiItem guiItem = ItemBuilder.from(modifiedItem).asGuiItem();
            guiItem.setAction(event -> {
                UUID uuid = viewer.getUniqueId();
                if (Settings.isMenuClickCooldown()) {
                    Long userCooldown = Menus.getCooldown(uuid);
                    if (userCooldown != 0 && (System.currentTimeMillis() - Menus.getCooldown(uuid) <= menu.getCooldown())) {
                        MessagesUtil.sendDebugMessages("Cooldown for " + viewer.getUniqueId() + " System time: " + System.currentTimeMillis() + " Cooldown: " + Menus.getCooldown(viewer.getUniqueId()) + " Difference: " + (System.currentTimeMillis() - Menus.getCooldown(viewer.getUniqueId())));
                        MessagesUtil.sendMessage(viewer, "onClickCooldown");
                        return;
                    } else {
                        Menus.addCooldown(uuid, System.currentTimeMillis());
                    }
                }
                MessagesUtil.sendDebugMessages("Updated Menu Item in slot number " + slot);
                final ClickType clickType = event.getClick();
                entry.click(this, slot, clickType);
                updateMenu();
            });

            MessagesUtil.sendDebugMessages("Set an item in slot " + slot + " in the menu of " + menu.getId());
            gui.updateItem(slot, guiItem);
            break;
        }
    }

    /**
     * Resolves a MiniMessage-formatted color string into a {@link TextColor}, falling back to white
     * if the string is null or carries no explicit color (avoids an NPE when used for MODERN shading dye).
     */
    private static TextColor resolveStateColor(String miniMessage) {
        if (miniMessage == null) return NamedTextColor.WHITE;
        TextColor color = MiniMessage.miniMessage().deserialize(miniMessage).color();
        return color != null ? color : NamedTextColor.WHITE;
    }
}
