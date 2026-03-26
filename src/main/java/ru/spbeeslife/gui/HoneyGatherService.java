package ru.spbeeslife.gui;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.Nullable;
import ru.spbeeslife.SPBeeslifePlugin;
import ru.spbeeslife.config.BeeslifeConfig;
import ru.spbeeslife.config.BeeslifeConfig.GatherGui;
import ru.spbeeslife.config.BeeslifeConfig.Harvest;
import ru.spbeeslife.config.BeeslifeConfig.HiveEvents;
import ru.spbeeslife.config.BeeslifeConfig.HoneyTier;
import ru.spbeeslife.honey.HoneyItemService;
import ru.spbeeslife.nectar.NectarScan;

public final class HoneyGatherService {

    /** Размер окна сбора — как у большого сундука (9×6). */
    private static final int GATHER_GUI_SIZE = 54;

    private final SPBeeslifePlugin plugin;
    private final NamespacedKeys keys;
    private final ConcurrentHashMap<UUID, BossBar> gatherBossBars = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, Integer> lastCollectedForSound = new ConcurrentHashMap<>();

    public HoneyGatherService(SPBeeslifePlugin plugin) {
        this.plugin = plugin;
        this.keys = new NamespacedKeys(plugin);
    }

    public void hideGatherBar(Player player) {
        UUID id = player.getUniqueId();
        BossBar bar = gatherBossBars.remove(id);
        if (bar != null) {
            player.hideBossBar(bar);
        }
        lastCollectedForSound.remove(id);
    }

    public void tryOpen(Player player, Block block, HoneyGatherHolder.Mode mode, EquipmentSlot hand) {
        Harvest h = plugin.beeslifeConfig().harvest();
        if (!h.enabled() || !h.gatherGui().enabled()) {
            return;
        }
        if (!(block.getBlockData() instanceof org.bukkit.block.data.type.Beehive hiveData)
                || hiveData.getHoneyLevel() < 5) {
            return;
        }
        if (player.getOpenInventory().getTopInventory().getHolder() instanceof HoneyGatherHolder) {
            return;
        }

        GatherGui gg = h.gatherGui();

        DynamicMod mod = resolveDynamicModifier(block.getWorld(), h);
        EventMod event = resolveEventMod(h.events());

        int baseTokens = mode == HoneyGatherHolder.Mode.BOTTLE ? gg.bottleTokens() : gg.honeycombTokens();
        int tokens = baseTokens + mod.tokenDelta + event.tokenDelta;
        int decoys = Math.max(0, gg.decoyCount() + mod.decoyDelta + event.decoyDelta);
        int sticky = h.hazards().enabled() ? h.hazards().stickyCount() : 0;
        int empty = h.hazards().enabled() ? h.hazards().emptyCombCount() : 0;

        int hintSlot = hintSlot(GATHER_GUI_SIZE);
        List<Integer> placement = placementSlots(GATHER_GUI_SIZE, hintSlot);
        int capacity = placement.size();
        int hazardSlots = sticky + empty;
        decoys = Math.min(decoys, Math.max(0, capacity - hazardSlots - 1));
        int maxTokens = Math.max(1, capacity - decoys - hazardSlots);
        tokens = Math.max(1, Math.min(maxTokens, tokens));

        double rewardMultiplier = mod.rewardMultiplier * event.rewardMultiplier;
        double qualityMultiplier = 1.0;

        HoneyGatherHolder holder = new HoneyGatherHolder(
                plugin,
                block.getLocation(),
                mode,
                hand != null ? hand : EquipmentSlot.HAND,
                tokens,
                rewardMultiplier,
                qualityMultiplier,
                event.type);

        var msg = plugin.messages();
        Component title = Component.text(msg.tr("gather.gui.title"), NamedTextColor.GOLD, TextDecoration.BOLD)
                .append(Component.text(msg.tr("gather.gui.title_suffix"), NamedTextColor.YELLOW));
        Inventory inv = Bukkit.createInventory(holder, GATHER_GUI_SIZE, title);
        holder.linkInventory(inv);

        fillGui(inv, mode, tokens, decoys, sticky, empty, hintSlot);
        player.openInventory(inv);
        player.playSound(player.getLocation(), Sound.BLOCK_BEEHIVE_WORK, SoundCategory.BLOCKS, 0.42f, 1.15f);

        if (event.type != HoneyGatherHolder.ActiveEvent.NONE && !event.display.isBlank()) {
            player.sendActionBar(Component.text(msg.tr("gather.event_prefix"), NamedTextColor.GRAY)
                    .append(Component.text(event.display, NamedTextColor.GOLD)));
        }
        scheduleProgressRefresh(player, holder);
    }

    private void fillGui(
            Inventory inv,
            HoneyGatherHolder.Mode mode,
            int tokenCount,
            int decoyCount,
            int stickyCount,
            int emptyCombCount,
            int hintSlot) {
        ItemStack filler = createFiller();
        for (int i = 0; i < inv.getSize(); i++) {
            inv.setItem(i, filler.clone());
        }

        List<Integer> pool = new ArrayList<>(tokenSlotPool(inv.getSize()));
        pool.remove(Integer.valueOf(hintSlot));
        Collections.shuffle(pool);

        int cursor = 0;
        for (int i = 0; i < tokenCount && cursor < pool.size(); i++, cursor++) {
            inv.setItem(pool.get(cursor), createToken(mode));
        }

        while (cursor < pool.size() && decoyCount-- > 0) {
            inv.setItem(pool.get(cursor++), createTarDecoy(mode));
        }
        while (cursor < pool.size() && stickyCount-- > 0) {
            inv.setItem(pool.get(cursor++), createStickyHazard());
        }
        while (cursor < pool.size() && emptyCombCount-- > 0) {
            inv.setItem(pool.get(cursor++), createEmptyCombHazard());
        }

        inv.setItem(hintSlot, createHint(mode));
    }

    private ItemStack createFiller() {
        ItemStack s = new ItemStack(Material.ORANGE_STAINED_GLASS_PANE);
        ItemMeta m = s.getItemMeta();
        if (m != null) {
            m.displayName(Component.text(" ", NamedTextColor.DARK_GRAY));
            m.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
            m.getPersistentDataContainer().set(keys.filler, PersistentDataType.BYTE, (byte) 1);
            s.setItemMeta(m);
        }
        return s;
    }

    private ItemStack createHint(HoneyGatherHolder.Mode mode) {
        var msg = plugin.messages();
        ItemStack s = new ItemStack(Material.HONEY_BOTTLE);
        ItemMeta m = s.getItemMeta();
        if (m != null) {
            m.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
            String line1 = mode == HoneyGatherHolder.Mode.BOTTLE
                    ? msg.tr("gather.hint.shift_each_bottle")
                    : msg.tr("gather.hint.shift_each_shears");
            m.displayName(Component.text(msg.tr("gather.hint.title"), NamedTextColor.YELLOW, TextDecoration.ITALIC));
            m.lore(List.of(
                    Component.text(line1, NamedTextColor.GRAY),
                    Component.text(msg.tr("gather.hint.line2"), NamedTextColor.DARK_GRAY),
                    Component.text(msg.tr("gather.hint.line3"), NamedTextColor.DARK_GRAY)));
            m.getPersistentDataContainer().set(keys.filler, PersistentDataType.BYTE, (byte) 1);
            s.setItemMeta(m);
        }
        return s;
    }

    private ItemStack createToken(HoneyGatherHolder.Mode mode) {
        var msg = plugin.messages();
        ItemStack s = new ItemStack(Material.HONEYCOMB);
        ItemMeta m = s.getItemMeta();
        if (m != null) {
            m.displayName(mode == HoneyGatherHolder.Mode.BOTTLE
                    ? Component.text(msg.tr("gather.token.bottle"), NamedTextColor.GOLD)
                    : Component.text(msg.tr("gather.token.shears"), NamedTextColor.YELLOW));
            m.lore(List.of(Component.text(msg.tr("gather.token.lore_shift"), NamedTextColor.GRAY)));
            m.getPersistentDataContainer().set(keys.token, PersistentDataType.BYTE, (byte) 1);
            m.getPersistentDataContainer().set(keys.hazardType, PersistentDataType.STRING, "token");
            s.setItemMeta(m);
        }
        return s;
    }

    private ItemStack createTarDecoy(HoneyGatherHolder.Mode mode) {
        var msg = plugin.messages();
        ItemStack s = new ItemStack(Material.HONEYCOMB);
        ItemMeta m = s.getItemMeta();
        if (m != null) {
            m.displayName(Component.text(msg.tr("gather.tar.title"), NamedTextColor.DARK_GRAY, TextDecoration.ITALIC));
            m.lore(List.of(Component.text(msg.tr("gather.tar.lore"), NamedTextColor.DARK_GRAY)));
            m.getPersistentDataContainer().set(keys.decoy, PersistentDataType.BYTE, (byte) 1);
            m.getPersistentDataContainer().set(keys.hazardType, PersistentDataType.STRING, "tar");
            s.setItemMeta(m);
        }
        return s;
    }

    private ItemStack createStickyHazard() {
        var msg = plugin.messages();
        ItemStack s = new ItemStack(Material.SLIME_BALL);
        ItemMeta m = s.getItemMeta();
        if (m != null) {
            m.displayName(Component.text(msg.tr("gather.sticky.title"), NamedTextColor.GREEN));
            m.lore(List.of(Component.text(msg.tr("gather.sticky.lore"), NamedTextColor.DARK_GRAY)));
            m.getPersistentDataContainer().set(keys.hazardType, PersistentDataType.STRING, "sticky");
            s.setItemMeta(m);
        }
        return s;
    }

    private ItemStack createEmptyCombHazard() {
        var msg = plugin.messages();
        ItemStack s = new ItemStack(Material.HONEYCOMB);
        ItemMeta m = s.getItemMeta();
        if (m != null) {
            m.displayName(Component.text(msg.tr("gather.empty_comb.title"), NamedTextColor.GRAY));
            m.lore(List.of(Component.text(msg.tr("gather.empty_comb.lore"), NamedTextColor.DARK_GRAY)));
            m.getPersistentDataContainer().set(keys.hazardType, PersistentDataType.STRING, "empty_comb");
            s.setItemMeta(m);
        }
        return s;
    }

    public enum HazardKind {
        NONE,
        TAR,
        STICKY,
        EMPTY_COMB,
        TOKEN,
        FILLER
    }

    public HazardKind hazardOf(@Nullable ItemStack stack) {
        if (stack == null || stack.getType().isAir()) {
            return HazardKind.NONE;
        }
        if (isFiller(stack)) {
            return HazardKind.FILLER;
        }
        if (isToken(stack)) {
            return HazardKind.TOKEN;
        }
        ItemMeta m = stack.getItemMeta();
        if (m == null) {
            return HazardKind.NONE;
        }
        String kind = m.getPersistentDataContainer().get(keys.hazardType, PersistentDataType.STRING);
        if (kind == null) {
            return HazardKind.NONE;
        }
        return switch (kind) {
            case "tar" -> HazardKind.TAR;
            case "sticky" -> HazardKind.STICKY;
            case "empty_comb" -> HazardKind.EMPTY_COMB;
            default -> HazardKind.NONE;
        };
    }

    public boolean isToken(@Nullable ItemStack stack) {
        if (stack == null || stack.getType().isAir()) {
            return false;
        }
        ItemMeta m = stack.getItemMeta();
        if (m == null) {
            return false;
        }
        Byte b = m.getPersistentDataContainer().get(keys.token, PersistentDataType.BYTE);
        return b != null && b == 1;
    }

    public boolean isFiller(@Nullable ItemStack stack) {
        if (stack == null || stack.getType().isAir()) {
            return false;
        }
        ItemMeta m = stack.getItemMeta();
        if (m == null) {
            return false;
        }
        Byte b = m.getPersistentDataContainer().get(keys.filler, PersistentDataType.BYTE);
        return b != null && b == 1;
    }

    public void scheduleTryComplete(Player player, HoneyGatherHolder holder) {
        plugin.getServer().getScheduler().runTask(plugin, () -> tryComplete(player, holder));
    }

    public void scheduleProgressRefresh(Player player, HoneyGatherHolder holder) {
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (!(player.getOpenInventory().getTopInventory().getHolder() instanceof HoneyGatherHolder open)
                    || open != holder) {
                return;
            }
            refreshProgressAndSounds(player, holder);
        });
    }

    private void refreshProgressAndSounds(Player player, HoneyGatherHolder holder) {
        GatherGui gg = plugin.beeslifeConfig().harvest().gatherGui();
        int expected = holder.expectedTokens();
        int collected = countTokensIn(player.getInventory()) + countTokensOnCursor(player);
        float prog = expected <= 0 ? 1f : Math.min(1f, collected / (float) expected);

        UUID id = player.getUniqueId();
        if (gg.bossBarProgress()) {
            BossBar old = gatherBossBars.remove(id);
            if (old != null) {
                player.hideBossBar(old);
            }
            var msg = plugin.messages();
            Component label = Component.text(msg.tr("gather.bossbar.progress"), NamedTextColor.GOLD)
                    .append(Component.text(collected + " / " + expected, NamedTextColor.YELLOW));
            BossBar bar = BossBar.bossBar(label, prog, BossBar.Color.YELLOW, BossBar.Overlay.PROGRESS);
            gatherBossBars.put(id, bar);
            player.showBossBar(bar);
        }

        int last = lastCollectedForSound.getOrDefault(id, 0);
        if (collected > last) {
            float pitch = 0.95f + Math.min(0.4f, (collected - last) * 0.08f);
            player.playSound(player.getLocation(), Sound.BLOCK_BEEHIVE_DRIP, SoundCategory.PLAYERS, 1.55f, pitch);
            lastCollectedForSound.put(id, collected);
        }
    }

    public void onDecoyMistake(Player player, HoneyGatherHolder holder) {
        hideGatherBar(player);
        holder.setAbortedByDecoy(true);
        holder.getInventory().clear();
        cleanupTokens(player);
        Location loc = player.getLocation();
        player.playSound(loc, Sound.BLOCK_HONEY_BLOCK_BREAK, SoundCategory.BLOCKS, 1.15f, 0.55f);
        player.playSound(loc, Sound.ENTITY_SLIME_SQUISH, SoundCategory.PLAYERS, 0.95f, 0.45f);
        player.closeInventory();
        player.sendMessage(Component.text(plugin.messages().tr("gather.msg.tar_fail"), NamedTextColor.RED));
    }

    public void onStickyMistake(Player player, HoneyGatherHolder holder) {
        player.addPotionEffect(new org.bukkit.potion.PotionEffect(
                org.bukkit.potion.PotionEffectType.SLOWNESS, 40, 1, false, true, true));
        player.playSound(player.getLocation(), Sound.BLOCK_HONEY_BLOCK_STEP, SoundCategory.BLOCKS, 0.9f, 0.7f);
        player.sendActionBar(Component.text(plugin.messages().tr("gather.msg.sticky"), NamedTextColor.YELLOW));
        scheduleProgressRefresh(player, holder);
    }

    public void onEmptyCombMistake(Player player, HoneyGatherHolder holder) {
        int penalty = plugin.beeslifeConfig().harvest().hazards().emptyCombPenalty();
        boolean removed = false;
        for (int i = 0; i < penalty; i++) {
            removed |= removeOneToken(player);
        }
        player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, SoundCategory.PLAYERS, 0.7f, 0.85f);
        if (removed) {
            player.sendActionBar(Component.text(plugin.messages().tr("gather.msg.empty_comb"), NamedTextColor.RED));
        }
        scheduleProgressRefresh(player, holder);
    }

    private boolean removeOneToken(Player player) {
        ItemStack cursor = player.getItemOnCursor();
        if (isToken(cursor)) {
            int amount = cursor.getAmount();
            if (amount <= 1) {
                player.setItemOnCursor(null);
            } else {
                cursor.setAmount(amount - 1);
                player.setItemOnCursor(cursor);
            }
            return true;
        }
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (isToken(s)) {
                int amount = s.getAmount();
                if (amount <= 1) {
                    inv.setItem(i, null);
                } else {
                    s.setAmount(amount - 1);
                    inv.setItem(i, s);
                }
                return true;
            }
        }
        return false;
    }

    private void tryComplete(Player player, HoneyGatherHolder holder) {
        if (holder.completed()) {
            return;
        }
        if (!(player.getOpenInventory().getTopInventory().getHolder() instanceof HoneyGatherHolder open)
                || open != holder) {
            return;
        }
        Inventory top = player.getOpenInventory().getTopInventory();
        if (countTokensIn(top) > 0) {
            return;
        }
        int inPlayer = countTokensIn(player.getInventory()) + countTokensOnCursor(player);
        if (inPlayer < holder.expectedTokens()) {
            return;
        }
        if (!validateHive(holder.hiveLocation())) {
            hideGatherBar(player);
            holder.setQuietFailClose(true);
            player.closeInventory();
            cleanupTokens(player);
            player.sendMessage(Component.text(plugin.messages().tr("gather.msg.hive_not_ready"), NamedTextColor.RED));
            return;
        }

        hideGatherBar(player);
        top.clear();
        holder.setCompleted(true);
        player.closeInventory();
        cleanupTokens(player);
        applyReward(player, holder);
    }

    private static boolean validateHive(Location loc) {
        Block b = loc.getBlock();
        if (b.getType() != Material.BEEHIVE && b.getType() != Material.BEE_NEST) {
            return false;
        }
        if (!(b.getBlockData() instanceof org.bukkit.block.data.type.Beehive hive)) {
            return false;
        }
        return hive.getHoneyLevel() >= 5;
    }

    private void applyReward(Player player, HoneyGatherHolder holder) {
        Block block = holder.hiveLocation().getBlock();
        if (!(block.getBlockData() instanceof org.bukkit.block.data.type.Beehive hive)) {
            return;
        }

        Harvest h = plugin.beeslifeConfig().harvest();
        if (holder.mode() == HoneyGatherHolder.Mode.BOTTLE && !consumeOneGlassBottle(player, holder.hand())) {
            player.sendMessage(Component.text(plugin.messages().tr("gather.msg.need_bottle"), NamedTextColor.RED));
            return;
        }

        org.bukkit.block.data.type.Beehive empty = (org.bukkit.block.data.type.Beehive) hive.clone();
        empty.setHoneyLevel(0);
        block.setBlockData(empty, true);

        NectarScan scan = NectarScan.aroundBlock(block, h.horizontalRadius(), h.verticalHalfHeight());
        HoneyTier tier = h.tierForUniqueFlowers(scan.uniqueFlowerTypes());
        HoneyItemService honey = plugin.honeyItemService();

        int amountMultiplier = Math.max(1, (int) Math.floor(holder.rewardMultiplier()));
        double qualityScale = Math.max(0.5, holder.qualityMultiplier());

        if (holder.mode() == HoneyGatherHolder.Mode.BOTTLE) {
            for (int i = 0; i < amountMultiplier; i++) {
                ItemStack bottle = new ItemStack(Material.HONEY_BOTTLE);
                if (tier != null) {
                    // qualityScale applies by pretending more mature crops in metadata signal
                    NectarScan scaled = new NectarScan(scan.uniqueFlowerTypes(), (int) Math.round(scan.matureCrops() * qualityScale));
                    honey.tagHoneyBottle(bottle, tier, scaled, h);
                }
                giveOrDrop(player, bottle);
            }
            if (h.actionBar() && tier != null) {
                var msg = plugin.messages();
                player.sendActionBar(
                        Component.text(msg.tr("gather.msg.harvested"), NamedTextColor.GRAY).append(tier.displayName(msg)));
            }
            player.playSound(player.getLocation(), Sound.ITEM_BOTTLE_FILL, SoundCategory.PLAYERS, 0.9f, 1f);
        } else {
            int amount = Math.max(1, (int) Math.round(h.gatherGui().honeycombRewardAmount() * holder.rewardMultiplier()));
            for (int i = 0; i < amount; i++) {
                ItemStack comb = new ItemStack(Material.HONEYCOMB);
                if (tier != null) {
                    NectarScan scaled = new NectarScan(scan.uniqueFlowerTypes(), (int) Math.round(scan.matureCrops() * qualityScale));
                    honey.tagHoneycomb(comb, tier, scaled, h);
                }
                giveOrDrop(player, comb);
            }
            player.playSound(player.getLocation(), Sound.BLOCK_BEEHIVE_SHEAR, SoundCategory.BLOCKS, 0.85f, 1.05f);
        }

        var msg = plugin.messages();
        player.showTitle(Title.title(
                Component.text(msg.tr("gather.title.success"), NamedTextColor.GOLD, TextDecoration.BOLD),
                Component.text(msg.tr("gather.title.success_sub"), NamedTextColor.YELLOW),
                Title.Times.times(Duration.ofMillis(8L * 50), Duration.ofMillis(45L * 50), Duration.ofMillis(12L * 50))));

        if (plugin.beeslifeConfig().debug()) {
            plugin.getLogger().info("[gather] " + player.getName() + " event=" + holder.activeEvent());
        }
    }

    private DynamicMod resolveDynamicModifier(World world, Harvest h) {
        var dc = h.dynamic();
        if (!dc.enabled()) {
            return new DynamicMod(0, 0, 1.0);
        }
        long time = world.getTime();
        boolean night = time >= 13000 && time <= 23000;
        boolean storm = world.isThundering();
        boolean rain = world.hasStorm();

        int token = 0;
        int decoy = 0;
        double reward = 1.0;

        if (night) {
            token += dc.nightTokenDelta();
            decoy += dc.nightDecoyDelta();
            reward *= dc.nightRewardMultiplier();
        }
        if (storm) {
            token += dc.stormTokenDelta();
            decoy += dc.stormDecoyDelta();
            reward *= dc.stormRewardMultiplier();
        } else if (rain) {
            token += dc.rainTokenDelta();
            decoy += dc.rainDecoyDelta();
            reward *= dc.rainRewardMultiplier();
        }
        return new DynamicMod(token, decoy, reward);
    }

    private EventMod resolveEventMod(HiveEvents events) {
        if (!events.enabled() || Math.random() > events.triggerChance()) {
            return EventMod.none();
        }
        List<HiveEvents.Event> all = List.of(events.calm(), events.angry(), events.nectarBurst());
        int total = all.stream().mapToInt(HiveEvents.Event::weight).sum();
        if (total <= 0) {
            return EventMod.none();
        }
        int roll = (int) (Math.random() * total);
        int acc = 0;
        for (HiveEvents.Event e : all) {
            acc += e.weight();
            if (roll < acc) {
                HoneyGatherHolder.ActiveEvent type = switch (e.id()) {
                    case "calm_swarm" -> HoneyGatherHolder.ActiveEvent.CALM;
                    case "angry_swarm" -> HoneyGatherHolder.ActiveEvent.ANGRY;
                    case "nectar_burst" -> HoneyGatherHolder.ActiveEvent.BURST;
                    default -> HoneyGatherHolder.ActiveEvent.NONE;
                };
                return new EventMod(type, e.display(), e.tokenDelta(), e.decoyDelta(), e.rewardMultiplier());
            }
        }
        return EventMod.none();
    }

    private boolean consumeOneGlassBottle(Player player, EquipmentSlot preferred) {
        PlayerInventory inv = player.getInventory();
        if (preferred == EquipmentSlot.OFF_HAND) {
            if (tryTakeBottleFromHand(inv, true)) return true;
            if (tryTakeBottleFromHand(inv, false)) return true;
        } else {
            if (tryTakeBottleFromHand(inv, false)) return true;
            if (tryTakeBottleFromHand(inv, true)) return true;
        }
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s != null && s.getType() == Material.GLASS_BOTTLE && s.getAmount() >= 1) {
                s.setAmount(s.getAmount() - 1);
                inv.setItem(i, s.getAmount() <= 0 ? null : s);
                return true;
            }
        }
        return false;
    }

    private static boolean tryTakeBottleFromHand(PlayerInventory inv, boolean offHand) {
        ItemStack stack = offHand ? inv.getItemInOffHand() : inv.getItemInMainHand();
        if (stack == null || stack.getType() != Material.GLASS_BOTTLE || stack.getAmount() < 1) {
            return false;
        }
        stack.setAmount(stack.getAmount() - 1);
        if (offHand) {
            inv.setItemInOffHand(stack.getAmount() <= 0 ? null : stack);
        } else {
            inv.setItemInMainHand(stack.getAmount() <= 0 ? null : stack);
        }
        return true;
    }

    private static void giveOrDrop(Player player, ItemStack item) {
        var left = player.getInventory().addItem(item);
        for (ItemStack drop : left.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), drop);
        }
    }

    public void onFailedClose(Player player, HoneyGatherHolder holder) {
        hideGatherBar(player);
        boolean quiet = holder.quietFailClose();
        holder.setQuietFailClose(false);
        holder.getInventory().clear();
        cleanupTokens(player);
        if (quiet) {
            return;
        }
        player.playSound(player.getLocation(), Sound.BLOCK_BEEHIVE_DRIP, SoundCategory.BLOCKS, 0.25f, 0.75f);
        player.sendMessage(Component.text(plugin.messages().tr("gather.msg.quit_early"), NamedTextColor.GRAY));
    }

    private void cleanupTokens(Player player) {
        stripGatherItems(player.getInventory());
        ItemStack c = player.getItemOnCursor();
        HazardKind kind = hazardOf(c);
        if (kind == HazardKind.TOKEN || kind == HazardKind.TAR || kind == HazardKind.STICKY || kind == HazardKind.EMPTY_COMB) {
            player.setItemOnCursor(null);
        }
    }

    private void stripGatherItems(PlayerInventory inv) {
        ItemStack[] contents = inv.getContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack s = contents[i];
            HazardKind kind = hazardOf(s);
            if (kind == HazardKind.TOKEN || kind == HazardKind.TAR || kind == HazardKind.STICKY || kind == HazardKind.EMPTY_COMB) {
                inv.setItem(i, null);
            }
        }
    }

    private int countTokensIn(Inventory inv) {
        int n = 0;
        for (ItemStack s : inv.getContents()) {
            if (isToken(s)) {
                n += s.getAmount();
            }
        }
        return n;
    }

    private int countTokensOnCursor(Player player) {
        ItemStack c = player.getItemOnCursor();
        return isToken(c) ? c.getAmount() : 0;
    }

    private static int hintSlot(int invSize) {
        return switch (invSize) {
            case 45 -> 22;
            case 54 -> 31;
            default -> 22;
        };
    }

    private static List<Integer> tokenSlotPool(int invSize) {
        int rows = invSize / 9;
        List<Integer> list = new ArrayList<>();
        for (int row = 1; row < rows - 1; row++) {
            for (int col = 1; col < 8; col++) {
                list.add(row * 9 + col);
            }
        }
        return list;
    }

    private record DynamicMod(int tokenDelta, int decoyDelta, double rewardMultiplier) {}

    private record EventMod(
            HoneyGatherHolder.ActiveEvent type,
            String display,
            int tokenDelta,
            int decoyDelta,
            double rewardMultiplier) {
        static EventMod none() {
            return new EventMod(HoneyGatherHolder.ActiveEvent.NONE, "", 0, 0, 1.0);
        }
    }

    private record NamespacedKeys(
            org.bukkit.NamespacedKey token,
            org.bukkit.NamespacedKey filler,
            org.bukkit.NamespacedKey decoy,
            org.bukkit.NamespacedKey hazardType) {
        NamespacedKeys(SPBeeslifePlugin p) {
            this(
                    new org.bukkit.NamespacedKey(p, "gui_honey_drop"),
                    new org.bukkit.NamespacedKey(p, "gui_filler"),
                    new org.bukkit.NamespacedKey(p, "gui_decoy"),
                    new org.bukkit.NamespacedKey(p, "gui_hazard_kind"));
        }
    }

    /** Слоты внутри рамки (без внешнего кольца стекла), без слота подсказки — для капель и ловушек. */
    private static List<Integer> placementSlots(int invSize, int hintSlot) {
        List<Integer> pool = new ArrayList<>(tokenSlotPool(invSize));
        pool.remove(Integer.valueOf(hintSlot));
        return pool;
    }
}
