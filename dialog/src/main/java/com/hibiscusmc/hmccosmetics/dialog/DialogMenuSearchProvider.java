package com.hibiscusmc.hmccosmetics.dialog;

import com.hibiscusmc.hmccosmetics.gui.MenuView;
import com.hibiscusmc.hmccosmetics.gui.search.MenuSearch;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Search input built on the Minecraft 1.21.6+ Dialog API. Only classloaded through
 * {@link MenuSearch} after a runtime availability check.
 */
public class DialogMenuSearchProvider implements MenuSearch.Provider {

    private static final String SEARCH_INPUT_KEY = "hmcc_menu_search";

    @Override
    public void openSearchDialog(@NotNull MenuView view) {
        Dialog dialog = Dialog.create(builder -> builder.empty()
                .type(DialogType.notice(
                        ActionButton.builder(Component.text("Search"))
                                .action(DialogAction.customClick((response, audience) -> {
                                    String filter = response.getText(SEARCH_INPUT_KEY);
                                    view.applySearch(filter == null ? "" : filter);
                                }, ClickCallback.Options.builder().build()))
                                .build()
                ))
                .base(DialogBase.builder(Component.text("Search Cosmetics"))
                        .canCloseWithEscape(true)
                        .inputs(List.of(
                                DialogInput.text(SEARCH_INPUT_KEY, Component.text("Filter cosmetics containing..."))
                                        .initial(view.getSearchFilter())
                                        .build()
                        ))
                        .build()
                ));

        view.getViewer().showDialog(dialog);
    }
}
