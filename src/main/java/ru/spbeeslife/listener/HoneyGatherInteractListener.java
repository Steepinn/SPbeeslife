package ru.spbeeslife.listener;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Beehive;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import ru.spbeeslife.SPBeeslifePlugin;
import ru.spbeeslife.gui.HoneyGatherHolder;
import ru.spbeeslife.gui.HoneyGatherService;

public final class HoneyGatherInteractListener implements Listener {

    private final SPBeeslifePlugin plugin;

    public HoneyGatherInteractListener(SPBeeslifePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Block block = event.getClickedBlock();
        if (block == null) {
            return;
        }
        if (block.getType() != Material.BEEHIVE && block.getType() != Material.BEE_NEST) {
            return;
        }
        if (!(block.getBlockData() instanceof Beehive hive) || hive.getHoneyLevel() < 5) {
            return;
        }

        var harvest = plugin.beeslifeConfig().harvest();
        if (!harvest.enabled() || !harvest.gatherGui().enabled()) {
            return;
        }

        ItemStack item = event.getItem();
        if (item == null || item.getType().isAir()) {
            return;
        }

        HoneyGatherHolder.Mode mode;
        if (item.getType() == Material.GLASS_BOTTLE) {
            mode = HoneyGatherHolder.Mode.BOTTLE;
        } else if (item.getType() == Material.SHEARS) {
            mode = HoneyGatherHolder.Mode.SHEARS;
        } else {
            return;
        }

        event.setCancelled(true);
        event.setUseInteractedBlock(Event.Result.DENY);
        event.setUseItemInHand(Event.Result.DENY);

        EquipmentSlot hand = event.getHand() != null ? event.getHand() : EquipmentSlot.HAND;
        HoneyGatherService svc = plugin.gatherService();
        svc.tryOpen(event.getPlayer(), block, mode, hand);
    }
}
