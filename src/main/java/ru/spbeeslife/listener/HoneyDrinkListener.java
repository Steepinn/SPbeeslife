package ru.spbeeslife.listener;

import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import ru.spbeeslife.SPBeeslifePlugin;
import ru.spbeeslife.config.BeeslifeConfig.Harvest;
import ru.spbeeslife.config.BeeslifeConfig.HoneyTier;
import ru.spbeeslife.honey.HoneyItemService;

public final class HoneyDrinkListener implements Listener {

    private final SPBeeslifePlugin plugin;
    private final HoneyItemService honey;

    public HoneyDrinkListener(SPBeeslifePlugin plugin, HoneyItemService honey) {
        this.plugin = plugin;
        this.honey = honey;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrinkHoney(PlayerItemConsumeEvent event) {
        ItemStack item = event.getItem();
        if (item.getType() != Material.HONEY_BOTTLE) {
            return;
        }
        Harvest h = plugin.beeslifeConfig().harvest();
        if (!h.enabled()) {
            return;
        }
        String tierId = honey.readTierId(item);
        if (tierId == null) {
            return;
        }
        HoneyTier tier = honey.resolveTier(tierId, h);
        if (tier == null) {
            return;
        }
        double q = honey.readQuality(item);
        int regenTicks = scaleTicks(tier.drinkRegenTicks, q);
        if (regenTicks > 0) {
            event.getPlayer()
                    .addPotionEffect(
                            new PotionEffect(
                                    PotionEffectType.REGENERATION,
                                    regenTicks,
                                    Math.max(0, tier.drinkRegenAmplifier),
                                    false,
                                    true,
                                    true));
        }
        if (tier.drinkSaturationAmplifier >= 0) {
            int satTicks = scaleTicks(40, q);
            event.getPlayer()
                    .addPotionEffect(
                            new PotionEffect(
                                    PotionEffectType.SATURATION,
                                    Math.max(1, satTicks),
                                    Math.max(0, tier.drinkSaturationAmplifier),
                                    false,
                                    true,
                                    true));
        }
    }

    private static int scaleTicks(int base, double quality) {
        if (base <= 0) {
            return 0;
        }
        double m = 0.35 + 0.65 * Math.clamp(quality, 0.0, 1.0);
        return Math.max(1, (int) Math.round(base * m));
    }
}
