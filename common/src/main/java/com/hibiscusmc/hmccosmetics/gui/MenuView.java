package com.hibiscusmc.hmccosmetics.gui;

import com.hibiscusmc.hmccosmetics.api.events.PlayerMenuCloseEvent;
import com.hibiscusmc.hmccosmetics.api.events.PlayerMenuOpenEvent;
import com.hibiscusmc.hmccosmetics.config.Settings;
import com.hibiscusmc.hmccosmetics.cosmetic.CosmeticHolder;
import com.hibiscusmc.hmccosmetics.user.CosmeticUser;
import com.hibiscusmc.hmccosmetics.util.MessagesUtil;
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

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * A per-open instance of a {@link Menu}: owns the backing inventory, the viewer,
 * the holder and all mutable view state, and performs rendering and shading.
 */
public class MenuView {

    private final Menu menu;
    private final Player viewer;
    private final CosmeticHolder holder;
    private final Gui gui;
    private final AtomicReference<Cancellable> refreshTask = new AtomicReference<>();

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

            Cancellable existing = refreshTask.getAndSet(null);
            if (existing != null) existing.cancel();
        });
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

            // Flowing entries fill the viewport in order, skipping positioned indices.
            int viewportIndex = 0;
            for (MenuEntry entry : content.getFlowing()) {
                while (viewportIndex < viewport.size() && content.getPositioned().containsKey(viewportIndex)) viewportIndex++;
                if (viewportIndex >= viewport.size()) break;
                bySlot.put(viewport.get(viewportIndex++), List.of(entry));
            }
        }
        return bySlot;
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
