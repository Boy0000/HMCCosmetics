package com.hibiscusmc.hmccosmetics.gui;

import com.hibiscusmc.hmccosmetics.config.Settings;
import com.hibiscusmc.hmccosmetics.cosmetic.CosmeticHolder;
import com.hibiscusmc.hmccosmetics.gui.source.StaticPaneSource;
import com.hibiscusmc.hmccosmetics.user.CosmeticUser;
import com.hibiscusmc.hmccosmetics.util.MessagesUtil;
import me.lojosho.shaded.configurate.ConfigurationNode;
import me.lojosho.shaded.configurate.serialize.SerializationException;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.logging.Level;

/**
 * The parsed, immutable definition of a menu: metadata plus a list of {@link MenuPane}s.
 * Opening a menu creates a {@link MenuView}, which owns all per-viewer runtime state.
 */
public class Menu {

    private final String id;
    private final String title;
    private final int rows;
    private final Long cooldown;
    private final ConfigurationNode config;
    private final String permissionNode;
    private final int refreshRate;
    private final List<MenuPane> panes = new ArrayList<>();

    public Menu(String id, @NotNull ConfigurationNode config) {
        this.id = config.node("id").getString(id);
        this.config = config;

        title = config.node("title").getString("chest");
        rows = config.node("rows").getInt(1);
        cooldown = config.node("clickCooldown").getLong(Settings.getDefaultMenuCooldown());
        permissionNode = config.node("permission").getString("");
        refreshRate = config.node("refreshRate").getInt(-1);

        setupPanes();

        Menus.addMenu(this);
    }

    private void setupPanes() {
        ConfigurationNode panesNode = config.node("panes");
        if (panesNode.virtual() || panesNode.childrenMap().isEmpty()) {
            // Legacy schema: the items: block becomes a single static pane covering the whole inventory.
            panes.add(new MenuPane("items", MenuPane.range(0, rows * 9 - 1), new StaticPaneSource(config.node("items"))));
            return;
        }

        for (ConfigurationNode paneConfig : panesNode.childrenMap().values()) {
            String paneId = paneConfig.key().toString();

            List<Integer> viewport;
            try {
                List<String> slotStrings = paneConfig.node("slots").getList(String.class);
                viewport = slotStrings == null ? MenuPane.range(0, rows * 9 - 1) : MenuPane.parseSlots(slotStrings);
            } catch (SerializationException e) {
                MessagesUtil.sendDebugMessages("Invalid slots for pane " + paneId + " in menu " + id, Level.WARNING);
                continue;
            }
            if (viewport.isEmpty()) {
                MessagesUtil.sendDebugMessages("Empty viewport for pane " + paneId + " in menu " + id, Level.WARNING);
                continue;
            }

            String sourceId = paneConfig.node("source").getString("static");
            PaneContentSources.Factory factory = PaneContentSources.get(sourceId);
            if (factory == null) {
                MessagesUtil.sendDebugMessages("Unknown pane source '" + sourceId + "' for pane " + paneId + " in menu " + id, Level.WARNING);
                continue;
            }

            panes.add(new MenuPane(paneId, viewport, factory.create(this, paneConfig), PaneScroll.parse(paneConfig.node("scroll"))));
        }
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public int getRows() {
        return rows;
    }

    public Long getCooldown() {
        return cooldown;
    }

    public ConfigurationNode getConfig() {
        return config;
    }

    public String getPermissionNode() {
        return permissionNode;
    }

    public int getRefreshRate() {
        return refreshRate;
    }

    @NotNull
    public List<MenuPane> getPanes() {
        return panes;
    }

    public void openMenu(CosmeticUser user) {
        openMenu(user, false);
    }

    public void openMenu(@NotNull CosmeticUser user, boolean ignorePermission) {
        Player player = user.getPlayer();
        if (player == null) return;
        openMenu(player, user, ignorePermission);
    }

    public void openMenu(@NotNull Player viewer, @NotNull CosmeticHolder cosmeticHolder) {
        openMenu(viewer, cosmeticHolder, false);
    }

    public void openMenu(@NotNull Player viewer, @NotNull CosmeticHolder cosmeticHolder, boolean ignorePermission) {
        if (!ignorePermission && !permissionNode.isEmpty()) {
            if (!viewer.hasPermission(permissionNode) && !viewer.isOp()) {
                MessagesUtil.sendMessage(viewer, "noPermission");
                return;
            }
        }
        new MenuView(this, viewer, cosmeticHolder).open();
    }

    public boolean canOpen(Player player) {
        if (permissionNode.isEmpty()) return true;
        return player.isOp() || player.hasPermission(permissionNode);
    }

    /**
     * @deprecated entries are priority-sorted inside their {@link PaneContentSource}; see {@link MenuEntry#priority()}.
     */
    @Deprecated(forRemoval = true)
    public static Comparator<MenuItem> priorityCompare = Comparator.comparing(MenuItem::priority).reversed();
}
