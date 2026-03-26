package ru.spbeeslife.config;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.jetbrains.annotations.Nullable;
import ru.spbeeslife.locale.BeeslifeMessages;

public final class BeeslifeConfig {

    private final boolean debug;
    private final Harvest harvest;

    private BeeslifeConfig(boolean debug, Harvest harvest) {
        this.debug = debug;
        this.harvest = harvest;
    }

    public static BeeslifeConfig from(FileConfiguration cfg, BeeslifeMessages messages) {
        boolean debug = cfg.getBoolean("general.debug", false);
        Harvest h = Harvest.from(cfg.getConfigurationSection("harvest"), messages);
        return new BeeslifeConfig(debug, h);
    }

    public boolean debug() {
        return debug;
    }

    public Harvest harvest() {
        return harvest;
    }

    public static final class Harvest {
        private final boolean enabled;
        private final int horizontalRadius;
        private final int verticalHalfHeight;
        private final boolean actionBar;
        private final CropBonus cropBonus;
        private final List<HoneyTier> tiers;
        private final GatherGui gatherGui;
        private final DynamicConditions dynamic;
        private final HiveEvents events;
        private final Hazards hazards;

        private Harvest(
                boolean enabled,
                int horizontalRadius,
                int verticalHalfHeight,
                boolean actionBar,
                CropBonus cropBonus,
                List<HoneyTier> tiers,
                GatherGui gatherGui,
                DynamicConditions dynamic,
                HiveEvents events,
                Hazards hazards) {
            this.enabled = enabled;
            this.horizontalRadius = horizontalRadius;
            this.verticalHalfHeight = verticalHalfHeight;
            this.actionBar = actionBar;
            this.cropBonus = cropBonus;
            this.tiers = tiers;
            this.gatherGui = gatherGui;
            this.dynamic = dynamic;
            this.events = events;
            this.hazards = hazards;
        }

        static Harvest from(ConfigurationSection sec, BeeslifeMessages messages) {
            if (sec == null) {
                return disabled();
            }
            boolean enabled = sec.getBoolean("enabled", true);
            int hr = Math.max(1, Math.min(16, sec.getInt("scan.horizontal-radius", 6)));
            int vh = Math.max(1, Math.min(8, sec.getInt("scan.vertical-half-height", 3)));
            boolean bar = sec.getBoolean("show-action-bar", true);
            CropBonus cb = CropBonus.from(sec.getConfigurationSection("crop-bonus"));
            List<HoneyTier> tiers = new ArrayList<>();
            for (Map<?, ?> m : sec.getMapList("tiers")) {
                tiers.add(HoneyTier.fromMap(m));
            }
            if (tiers.isEmpty()) {
                tiers.addAll(defaultTiers());
            }
            tiers.sort(Comparator.comparingInt(t -> t.minFlowers));
            GatherGui gg = GatherGui.from(sec.getConfigurationSection("gather-gui"));
            DynamicConditions dc = DynamicConditions.from(sec.getConfigurationSection("dynamic-conditions"));
            HiveEvents events = HiveEvents.from(sec.getConfigurationSection("events"), messages);
            Hazards hazards = Hazards.from(sec.getConfigurationSection("hazards"));
            return new Harvest(enabled, hr, vh, bar, cb, List.copyOf(tiers), gg, dc, events, hazards);
        }

        private static Harvest disabled() {
            return new Harvest(
                    false,
                    6,
                    3,
                    false,
                    CropBonus.disabled(),
                    List.of(),
                    GatherGui.off(),
                    DynamicConditions.off(),
                    HiveEvents.off(),
                    Hazards.off());
        }

        private static List<HoneyTier> defaultTiers() {
            List<HoneyTier> list = new ArrayList<>();
            list.add(new HoneyTier("wild", 0, 2, null, NamedTextColor.GRAY, 0, 0, -1));
            list.add(new HoneyTier("meadow", 3, 5, null, NamedTextColor.YELLOW, 40, 0, -1));
            list.add(new HoneyTier("garden", 6, 999, null, NamedTextColor.GOLD, 100, 0, 0));
            return list;
        }

        public boolean enabled() {
            return enabled;
        }

        public int horizontalRadius() {
            return horizontalRadius;
        }

        public int verticalHalfHeight() {
            return verticalHalfHeight;
        }

        public boolean actionBar() {
            return actionBar;
        }

        public CropBonus cropBonus() {
            return cropBonus;
        }

        public List<HoneyTier> tiers() {
            return tiers;
        }

        public HoneyTier tierForUniqueFlowers(int unique) {
            for (HoneyTier t : tiers) {
                if (unique >= t.minFlowers && unique <= t.maxFlowers) {
                    return t;
                }
            }
            return tiers.isEmpty() ? null : tiers.getFirst();
        }

        public GatherGui gatherGui() {
            return gatherGui;
        }

        public DynamicConditions dynamic() {
            return dynamic;
        }

        public HiveEvents events() {
            return events;
        }

        public Hazards hazards() {
            return hazards;
        }
    }

    public static final class GatherGui {
        private final boolean enabled;
        private final int bottleTokens;
        private final int honeycombTokens;
        private final int honeycombReward;
        private final int decoyCount;
        private final boolean shuffleTokenSlots;
        private final boolean bossBarProgress;

        private GatherGui(
                boolean enabled,
                int bottleTokens,
                int honeycombTokens,
                int honeycombReward,
                int decoyCount,
                boolean shuffleTokenSlots,
                boolean bossBarProgress) {
            this.enabled = enabled;
            this.bottleTokens = bottleTokens;
            this.honeycombTokens = honeycombTokens;
            this.honeycombReward = honeycombReward;
            this.decoyCount = decoyCount;
            this.shuffleTokenSlots = shuffleTokenSlots;
            this.bossBarProgress = bossBarProgress;
        }

        static GatherGui from(ConfigurationSection sec) {
            if (sec == null) {
                return new GatherGui(true, 7, 9, 3, 2, true, true);
            }
            if (!sec.getBoolean("enabled", true)) {
                return new GatherGui(false, 7, 9, 3, 0, false, false);
            }
            int bt = Math.max(1, Math.min(54, sec.getInt("bottle-tokens", 7)));
            int ht = Math.max(1, Math.min(54, sec.getInt("honeycomb-tokens", 9)));
            int reward = Math.max(1, Math.min(64, sec.getInt("honeycomb-reward-amount", 3)));
            int decoys = Math.max(0, Math.min(20, sec.getInt("decoy-count", 2)));
            boolean shuffle = sec.getBoolean("shuffle-token-slots", true);
            boolean bar = sec.getBoolean("boss-bar-progress", true);
            return new GatherGui(true, bt, ht, reward, decoys, shuffle, bar);
        }

        static GatherGui off() {
            return new GatherGui(false, 7, 9, 3, 0, false, false);
        }

        public boolean enabled() { return enabled; }
        public int bottleTokens() { return bottleTokens; }
        public int honeycombTokens() { return honeycombTokens; }
        public int honeycombRewardAmount() { return honeycombReward; }
        public int decoyCount() { return decoyCount; }
        public boolean shuffleTokenSlots() { return shuffleTokenSlots; }
        public boolean bossBarProgress() { return bossBarProgress; }
    }

    public static final class DynamicConditions {
        private final boolean enabled;
        private final int nightTokenDelta;
        private final int rainTokenDelta;
        private final int stormTokenDelta;
        private final int nightDecoyDelta;
        private final int rainDecoyDelta;
        private final int stormDecoyDelta;
        private final double nightRewardMultiplier;
        private final double rainRewardMultiplier;
        private final double stormRewardMultiplier;

        private DynamicConditions(
                boolean enabled,
                int nightTokenDelta,
                int rainTokenDelta,
                int stormTokenDelta,
                int nightDecoyDelta,
                int rainDecoyDelta,
                int stormDecoyDelta,
                double nightRewardMultiplier,
                double rainRewardMultiplier,
                double stormRewardMultiplier) {
            this.enabled = enabled;
            this.nightTokenDelta = nightTokenDelta;
            this.rainTokenDelta = rainTokenDelta;
            this.stormTokenDelta = stormTokenDelta;
            this.nightDecoyDelta = nightDecoyDelta;
            this.rainDecoyDelta = rainDecoyDelta;
            this.stormDecoyDelta = stormDecoyDelta;
            this.nightRewardMultiplier = nightRewardMultiplier;
            this.rainRewardMultiplier = rainRewardMultiplier;
            this.stormRewardMultiplier = stormRewardMultiplier;
        }

        static DynamicConditions from(ConfigurationSection sec) {
            if (sec == null || !sec.getBoolean("enabled", true)) {
                return off();
            }
            return new DynamicConditions(
                    true,
                    sec.getInt("night.token-delta", 1),
                    sec.getInt("rain.token-delta", 1),
                    sec.getInt("storm.token-delta", 2),
                    sec.getInt("night.decoy-delta", 1),
                    sec.getInt("rain.decoy-delta", 1),
                    sec.getInt("storm.decoy-delta", 2),
                    Math.max(0.1, sec.getDouble("night.reward-multiplier", 1.08)),
                    Math.max(0.1, sec.getDouble("rain.reward-multiplier", 1.08)),
                    Math.max(0.1, sec.getDouble("storm.reward-multiplier", 1.15)));
        }

        static DynamicConditions off() {
            return new DynamicConditions(false, 0, 0, 0, 0, 0, 0, 1.0, 1.0, 1.0);
        }

        public boolean enabled() { return enabled; }
        public int nightTokenDelta() { return nightTokenDelta; }
        public int rainTokenDelta() { return rainTokenDelta; }
        public int stormTokenDelta() { return stormTokenDelta; }
        public int nightDecoyDelta() { return nightDecoyDelta; }
        public int rainDecoyDelta() { return rainDecoyDelta; }
        public int stormDecoyDelta() { return stormDecoyDelta; }
        public double nightRewardMultiplier() { return nightRewardMultiplier; }
        public double rainRewardMultiplier() { return rainRewardMultiplier; }
        public double stormRewardMultiplier() { return stormRewardMultiplier; }
    }

    public static final class HiveEvents {
        private final boolean enabled;
        private final double triggerChance;
        private final Event calm;
        private final Event angry;
        private final Event nectarBurst;

        private HiveEvents(boolean enabled, double triggerChance, Event calm, Event angry, Event nectarBurst) {
            this.enabled = enabled;
            this.triggerChance = triggerChance;
            this.calm = calm;
            this.angry = angry;
            this.nectarBurst = nectarBurst;
        }

        static HiveEvents from(ConfigurationSection sec, BeeslifeMessages messages) {
            if (sec == null || !sec.getBoolean("enabled", true)) {
                return off();
            }
            double chance = Math.min(1.0, Math.max(0.0, sec.getDouble("trigger-chance", 0.35)));
            Event calm = Event.from(sec.getConfigurationSection("types.calm_swarm"), "calm_swarm", messages);
            Event angry = Event.from(sec.getConfigurationSection("types.angry_swarm"), "angry_swarm", messages);
            Event burst = Event.from(sec.getConfigurationSection("types.nectar_burst"), "nectar_burst", messages);
            return new HiveEvents(true, chance, calm, angry, burst);
        }

        static HiveEvents off() {
            return new HiveEvents(false, 0.0, Event.none(), Event.none(), Event.none());
        }

        public boolean enabled() { return enabled; }
        public double triggerChance() { return triggerChance; }
        public Event calm() { return calm; }
        public Event angry() { return angry; }
        public Event nectarBurst() { return nectarBurst; }

        public static final class Event {
            private final String id;
            private final String display;
            private final int weight;
            private final int tokenDelta;
            private final int decoyDelta;
            private final double rewardMultiplier;

            private Event(String id, String display, int weight, int tokenDelta, int decoyDelta, double rewardMultiplier) {
                this.id = id;
                this.display = display;
                this.weight = weight;
                this.tokenDelta = tokenDelta;
                this.decoyDelta = decoyDelta;
                this.rewardMultiplier = rewardMultiplier;
            }

            static Event from(ConfigurationSection sec, String id, BeeslifeMessages messages) {
                String fallback = messages.eventDisplay(id);
                if (sec == null) {
                    return new Event(id, fallback, 1, 0, 0, 1.0);
                }
                String cfgDisp = sec.getString("display");
                String display = (cfgDisp != null && !cfgDisp.isBlank()) ? cfgDisp.trim() : fallback;
                return new Event(
                        id,
                        display,
                        Math.max(0, sec.getInt("weight", 1)),
                        sec.getInt("token-delta", 0),
                        sec.getInt("decoy-delta", 0),
                        Math.max(0.1, sec.getDouble("reward-multiplier", 1.0)));
            }

            static Event none() {
                return new Event("none", "", 0, 0, 0, 1.0);
            }

            public String id() { return id; }
            public String display() { return display; }
            public int weight() { return weight; }
            public int tokenDelta() { return tokenDelta; }
            public int decoyDelta() { return decoyDelta; }
            public double rewardMultiplier() { return rewardMultiplier; }
        }
    }

    public static final class Hazards {
        private final boolean enabled;
        private final int stickyCount;
        private final int emptyCombCount;
        private final int emptyCombPenalty;

        private Hazards(boolean enabled, int stickyCount, int emptyCombCount, int emptyCombPenalty) {
            this.enabled = enabled;
            this.stickyCount = stickyCount;
            this.emptyCombCount = emptyCombCount;
            this.emptyCombPenalty = emptyCombPenalty;
        }

        static Hazards from(ConfigurationSection sec) {
            if (sec == null || !sec.getBoolean("enabled", true)) {
                return off();
            }
            return new Hazards(
                    true,
                    Math.max(0, Math.min(6, sec.getInt("sticky-count", 1))),
                    Math.max(0, Math.min(6, sec.getInt("empty-comb-count", 1))),
                    Math.max(1, Math.min(5, sec.getInt("empty-comb-token-penalty", 1))));
        }

        static Hazards off() {
            return new Hazards(false, 0, 0, 1);
        }

        public boolean enabled() { return enabled; }
        public int stickyCount() { return stickyCount; }
        public int emptyCombCount() { return emptyCombCount; }
        public int emptyCombPenalty() { return emptyCombPenalty; }
    }

    public static final class CropBonus {
        private final boolean enabled;
        private final double perCrop;
        private final double max;

        private CropBonus(boolean enabled, double perCrop, double max) {
            this.enabled = enabled;
            this.perCrop = perCrop;
            this.max = max;
        }

        static CropBonus from(ConfigurationSection sec) {
            if (sec == null || !sec.getBoolean("enabled", true)) {
                return disabled();
            }
            double per = Math.max(0, sec.getDouble("points-per-mature-crop", 0.02));
            double max = Math.max(0, sec.getDouble("max-bonus", 0.15));
            return new CropBonus(true, per, max);
        }

        static CropBonus disabled() {
            return new CropBonus(false, 0, 0);
        }

        public boolean enabled() { return enabled; }
        public double perCrop() { return perCrop; }
        public double max() { return max; }
    }

    public static final class HoneyTier {
        public final String id;
        public final int minFlowers;
        public final int maxFlowers;
        private final @Nullable String nameOverride;
        private final NamedTextColor tierColor;
        public final int drinkRegenTicks;
        public final int drinkRegenAmplifier;
        public final int drinkSaturationAmplifier;

        HoneyTier(
                String id,
                int minFlowers,
                int maxFlowers,
                @Nullable String nameOverride,
                NamedTextColor tierColor,
                int drinkRegenTicks,
                int drinkRegenAmplifier,
                int drinkSaturationAmplifier) {
            this.id = id;
            this.minFlowers = minFlowers;
            this.maxFlowers = maxFlowers;
            this.nameOverride = nameOverride;
            this.tierColor = tierColor;
            this.drinkRegenTicks = drinkRegenTicks;
            this.drinkRegenAmplifier = drinkRegenAmplifier;
            this.drinkSaturationAmplifier = drinkSaturationAmplifier;
        }

        public Component displayName(BeeslifeMessages messages) {
            String plain = (nameOverride != null && !nameOverride.isBlank()) ? nameOverride : messages.tierName(id);
            return Component.text(plain, tierColor);
        }

        static HoneyTier fromMap(Map<?, ?> m) {
            String id = stringVal(m.get("id"), "custom");
            int min = intVal(m.get("min-unique-flowers"), 0);
            int max = intVal(m.get("max-unique-flowers"), 99);
            @Nullable String nameOverride = null;
            if (m.containsKey("name") && m.get("name") != null) {
                String s = m.get("name").toString().trim();
                if (!s.isEmpty()) {
                    nameOverride = s;
                }
            }
            NamedTextColor color = parseColor(stringVal(m.get("name-color"), "YELLOW"));
            int regenTicks = intVal(m.get("drink-regen-ticks"), 0);
            int regenAmp = intVal(m.get("drink-regen-amplifier"), 0);
            int satAmp = intVal(m.get("drink-saturation-amplifier"), -1);
            return new HoneyTier(id, min, max, nameOverride, color, regenTicks, regenAmp, satAmp);
        }

        private static String stringVal(Object o, String def) {
            if (o == null) return def;
            String s = o.toString();
            return s.isBlank() ? def : s;
        }

        private static int intVal(Object o, int def) {
            if (o instanceof Number n) return n.intValue();
            if (o instanceof String s) {
                try {
                    return Integer.parseInt(s.trim());
                } catch (NumberFormatException ignored) {
                    return def;
                }
            }
            return def;
        }

        private static NamedTextColor parseColor(String raw) {
            if (raw == null || raw.isBlank()) {
                return NamedTextColor.YELLOW;
            }
            return switch (raw.trim().toUpperCase(Locale.ROOT)) {
                case "BLACK" -> NamedTextColor.BLACK;
                case "DARK_BLUE" -> NamedTextColor.DARK_BLUE;
                case "DARK_GREEN" -> NamedTextColor.DARK_GREEN;
                case "DARK_AQUA" -> NamedTextColor.DARK_AQUA;
                case "DARK_RED" -> NamedTextColor.DARK_RED;
                case "DARK_PURPLE" -> NamedTextColor.DARK_PURPLE;
                case "GOLD" -> NamedTextColor.GOLD;
                case "GRAY", "GREY" -> NamedTextColor.GRAY;
                case "DARK_GRAY", "DARK_GREY" -> NamedTextColor.DARK_GRAY;
                case "BLUE" -> NamedTextColor.BLUE;
                case "GREEN" -> NamedTextColor.GREEN;
                case "AQUA" -> NamedTextColor.AQUA;
                case "RED" -> NamedTextColor.RED;
                case "LIGHT_PURPLE" -> NamedTextColor.LIGHT_PURPLE;
                case "YELLOW" -> NamedTextColor.YELLOW;
                case "WHITE" -> NamedTextColor.WHITE;
                default -> NamedTextColor.YELLOW;
            };
        }
    }
}
