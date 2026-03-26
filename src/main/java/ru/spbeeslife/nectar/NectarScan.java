package ru.spbeeslife.nectar;

import java.util.HashSet;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;

/** Оценка «окружения улья»: сколько разных цветов и зрелых культур вокруг блока. */
public record NectarScan(int uniqueFlowerTypes, int matureCrops) {

    public static NectarScan aroundBlock(Block hive, int horizontalRadius, int verticalHalfHeight) {
        World world = hive.getWorld();
        if (world == null) {
            return new NectarScan(0, 0);
        }
        int bx = hive.getX();
        int by = hive.getY();
        int bz = hive.getZ();
        Set<Material> flowers = new HashSet<>();
        int crops = 0;
        int hr = horizontalRadius;
        int vh = verticalHalfHeight;
        for (int dx = -hr; dx <= hr; dx++) {
            for (int dz = -hr; dz <= hr; dz++) {
                for (int dy = -vh; dy <= vh; dy++) {
                    Block b = world.getBlockAt(bx + dx, by + dy, bz + dz);
                    Material type = b.getType();
                    if (type.isAir()) {
                        continue;
                    }
                    if (Tag.FLOWERS.isTagged(type)) {
                        flowers.add(type);
                    }
                    if (Tag.CROPS.isTagged(type) && b.getBlockData() instanceof Ageable age) {
                        if (age.getAge() >= age.getMaximumAge()) {
                            crops++;
                        }
                    }
                }
            }
        }
        return new NectarScan(flowers.size(), crops);
    }
}
