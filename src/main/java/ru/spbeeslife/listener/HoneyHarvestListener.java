package ru.spbeeslife.listener;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerHarvestBlockEvent;
import org.bukkit.inventory.ItemStack;
import io.papermc.paper.event.block.PlayerShearBlockEvent;
import ru.spbeeslife.SPBeeslifePlugin;
import ru.spbeeslife.config.BeeslifeConfig;
import ru.spbeeslife.config.BeeslifeConfig.Harvest;
import ru.spbeeslife.config.BeeslifeConfig.HoneyTier;
import ru.spbeeslife.honey.HoneyItemService;
import ru.spbeeslife.nectar.NectarScan;

public final class HoneyHarvestListener implements Listener {

    private final SPBeeslifePlugin plugin;
    private final HoneyItemService honey;

    public HoneyHarvestListener(SPBeeslifePlugin plugin, HoneyItemService honey) {
        this.plugin = plugin;
        this.honey = honey;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHarvestBottle(PlayerHarvestBlockEvent event) {
        Block block = event.getHarvestedBlock();
        if (block.getType() != Material.BEEHIVE && block.getType() != Material.BEE_NEST) {
            return;
        }
        BeeslifeConfig cfg = plugin.beeslifeConfig();
        Harvest h = cfg.harvest();
        if (h.enabled() && h.gatherGui().enabled()) {
            event.setCancelled(true);
            return;
        }
        if (!h.enabled()) {
            return;
        }
        NectarScan s = scan(block, h);
        HoneyTier tier = h.tierForUniqueFlowers(s.uniqueFlowerTypes());
        if (tier == null) {
            return;
        }
        for (ItemStack stack : event.getItemsHarvested()) {
            if (stack != null && stack.getType() == Material.HONEY_BOTTLE) {
                honey.tagHoneyBottle(stack, tier, s, h);
            }
        }
        if (h.actionBar()) {
            var msg = plugin.messages();
            event.getPlayer()
                    .sendActionBar(
                            Component.text(msg.tr("gather.msg.harvested"), NamedTextColor.GRAY)
                                    .append(tier.displayName(msg)));
        }
        if (cfg.debug()) {
            plugin.getLogger()
                    .info("[harvest] "
                            + event.getPlayer().getName()
                            + " flowers="
                            + s.uniqueFlowerTypes()
                            + " crops="
                            + s.matureCrops()
                            + " tier="
                            + tier.id);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShearHive(PlayerShearBlockEvent event) {
        Block block = event.getBlock();
        if (block.getType() != Material.BEEHIVE && block.getType() != Material.BEE_NEST) {
            return;
        }
        Harvest h = plugin.beeslifeConfig().harvest();
        if (h.enabled() && h.gatherGui().enabled()) {
            if (block.getBlockData() instanceof org.bukkit.block.data.type.Beehive beehive
                    && beehive.getHoneyLevel() >= 5) {
                event.setCancelled(true);
            }
            return;
        }
        if (!h.enabled()) {
            return;
        }
        NectarScan s = scan(block, h);
        HoneyTier tier = h.tierForUniqueFlowers(s.uniqueFlowerTypes());
        if (tier == null) {
            return;
        }
        for (ItemStack stack : event.getDrops()) {
            if (stack != null && stack.getType() == Material.HONEYCOMB) {
                honey.tagHoneycomb(stack, tier, s, h);
            }
        }
    }

    private static NectarScan scan(Block hive, Harvest h) {
        return NectarScan.aroundBlock(hive, h.horizontalRadius(), h.verticalHalfHeight());
    }
}
