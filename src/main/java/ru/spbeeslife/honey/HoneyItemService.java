package ru.spbeeslife.honey;

import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.Nullable;
import ru.spbeeslife.SPBeeslifePlugin;
import ru.spbeeslife.config.BeeslifeConfig.Harvest;
import ru.spbeeslife.config.BeeslifeConfig.HoneyTier;
import ru.spbeeslife.nectar.NectarScan;

public final class HoneyItemService {

    private final SPBeeslifePlugin plugin;
    private final NamespacedKey keyTier;
    private final NamespacedKey keyQuality;

    public HoneyItemService(SPBeeslifePlugin plugin) {
        this.plugin = plugin;
        this.keyTier = new NamespacedKey(plugin, "honey_tier");
        this.keyQuality = new NamespacedKey(plugin, "honey_quality");
    }

    public void tagHoneyBottle(ItemStack stack, HoneyTier tier, NectarScan scan, Harvest harvest) {
        if (stack == null || stack.getType().isAir()) {
            return;
        }
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return;
        }
        double quality = computeQuality(scan, harvest);
        meta.getPersistentDataContainer().set(keyTier, PersistentDataType.STRING, tier.id);
        meta.getPersistentDataContainer().set(keyQuality, PersistentDataType.DOUBLE, quality);
        var msg = plugin.messages();
        meta.displayName(tier.displayName(msg));
        List<Component> lore = new ArrayList<>();
        lore.add(
                Component.text(msg.tr("item.honey_bottle.lore_flowers"), NamedTextColor.DARK_GRAY)
                        .append(Component.text(scan.uniqueFlowerTypes(), NamedTextColor.GRAY)));
        if (scan.matureCrops() > 0) {
            lore.add(
                    Component.text(msg.tr("item.honey_bottle.lore_crops"), NamedTextColor.DARK_GRAY)
                            .append(Component.text(scan.matureCrops(), NamedTextColor.GRAY)));
        }
        meta.lore(lore);
        stack.setItemMeta(meta);
    }

    public void tagHoneycomb(ItemStack stack, HoneyTier tier, NectarScan scan, Harvest harvest) {
        if (stack == null || stack.getType().isAir()) {
            return;
        }
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return;
        }
        double quality = computeQuality(scan, harvest);
        meta.getPersistentDataContainer().set(keyTier, PersistentDataType.STRING, tier.id);
        meta.getPersistentDataContainer().set(keyQuality, PersistentDataType.DOUBLE, quality);
        var msg = plugin.messages();
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text(msg.tr("item.honeycomb.lore_apiary"), NamedTextColor.DARK_GRAY)
                .append(tier.displayName(msg)));
        lore.add(
                Component.text(msg.tr("item.honeycomb.lore_quality"), NamedTextColor.DARK_GRAY)
                        .append(Component.text(String.format("%.0f%%", quality * 100.0), NamedTextColor.GRAY)));
        meta.lore(lore);
        stack.setItemMeta(meta);
    }

    private static double computeQuality(NectarScan scan, Harvest harvest) {
        double q = Math.min(1.0, scan.uniqueFlowerTypes() / 10.0);
        var cb = harvest.cropBonus();
        if (cb.enabled() && scan.matureCrops() > 0) {
            q += Math.min(cb.max(), scan.matureCrops() * cb.perCrop());
        }
        return Math.min(1.0, q);
    }

    public @Nullable String readTierId(ItemStack stack) {
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return null;
        }
        return meta.getPersistentDataContainer().get(keyTier, PersistentDataType.STRING);
    }

    public double readQuality(ItemStack stack) {
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return 0;
        }
        Double q = meta.getPersistentDataContainer().get(keyQuality, PersistentDataType.DOUBLE);
        return q != null ? q : 0;
    }

    public @Nullable HoneyTier resolveTier(String id, Harvest harvest) {
        if (id == null) {
            return null;
        }
        for (HoneyTier t : harvest.tiers()) {
            if (t.id.equals(id)) {
                return t;
            }
        }
        return null;
    }
}
