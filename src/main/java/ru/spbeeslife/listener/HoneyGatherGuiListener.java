package ru.spbeeslife.listener;

import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import ru.spbeeslife.SPBeeslifePlugin;
import ru.spbeeslife.gui.HoneyGatherHolder;
import ru.spbeeslife.gui.HoneyGatherService;

public final class HoneyGatherGuiListener implements Listener {

    private final SPBeeslifePlugin plugin;

    public HoneyGatherGuiListener(SPBeeslifePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof HoneyGatherHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof HoneyGatherHolder holder)) {
            return;
        }
        HoneyGatherService svc = plugin.gatherService();
        Player player = (Player) event.getWhoClicked();
        try {
            Inventory top = event.getView().getTopInventory();
            Inventory clicked = event.getClickedInventory();
            int topSize = top.getSize();

            if (event.getClick() == ClickType.NUMBER_KEY) {
                int hotbar = event.getHotbarButton();
                if (hotbar >= 0 && event.getRawSlot() < topSize) {
                    event.setCancelled(true);
                    return;
                }
            }

            if (clicked != null && clicked.equals(top)) {
                ItemStack current = event.getCurrentItem();
                HoneyGatherService.HazardKind kind = svc.hazardOf(current);

                if (kind == HoneyGatherService.HazardKind.TAR) {
                    event.setCancelled(true);
                    svc.onDecoyMistake(player, holder);
                    return;
                }
                if (kind == HoneyGatherService.HazardKind.STICKY) {
                    event.setCancelled(true);
                    svc.onStickyMistake(player, holder);
                    return;
                }
                if (kind == HoneyGatherService.HazardKind.EMPTY_COMB) {
                    event.setCancelled(true);
                    svc.onEmptyCombMistake(player, holder);
                    return;
                }
                if (kind == HoneyGatherService.HazardKind.FILLER) {
                    event.setCancelled(true);
                    return;
                }
                if (kind == HoneyGatherService.HazardKind.TOKEN) {
                    if (!event.isShiftClick()) {
                        event.setCancelled(true);
                        player.playSound(
                                player.getLocation(),
                                Sound.BLOCK_NOTE_BLOCK_HAT,
                                SoundCategory.PLAYERS,
                                0.65f,
                                0.68f);
                        return;
                    }
                    ItemStack cursor = event.getCursor();
                    if (cursor != null && !cursor.getType().isAir() && !svc.isToken(cursor)) {
                        event.setCancelled(true);
                        return;
                    }
                    svc.scheduleTryComplete(player, holder);
                    return;
                }
                event.setCancelled(true);
                return;
            }

            if (clicked != null && clicked.equals(event.getView().getBottomInventory())) {
                if (event.isShiftClick()) {
                    event.setCancelled(true);
                    return;
                }
                svc.scheduleTryComplete(player, holder);
            }
        } finally {
            svc.scheduleProgressRefresh(player, holder);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof HoneyGatherHolder holder)) {
            return;
        }
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }
        if (holder.completed()) {
            return;
        }
        if (holder.abortedByDecoy()) {
            holder.setAbortedByDecoy(false);
            return;
        }
        plugin.gatherService().onFailedClose(player, holder);
    }
}
