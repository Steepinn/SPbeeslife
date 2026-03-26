package ru.spbeeslife;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import ru.spbeeslife.config.BeeslifeConfig;
import ru.spbeeslife.honey.HoneyItemService;
import ru.spbeeslife.gui.HoneyGatherService;
import ru.spbeeslife.listener.HoneyDrinkListener;
import ru.spbeeslife.listener.HoneyGatherGuiListener;
import ru.spbeeslife.listener.HoneyGatherInteractListener;
import ru.spbeeslife.listener.HoneyHarvestListener;
import ru.spbeeslife.locale.BeeslifeMessages;

public final class SPBeeslifePlugin extends JavaPlugin implements CommandExecutor {

    private BeeslifeConfig beeslifeConfig;
    private BeeslifeMessages messages;
    private HoneyItemService honeyItemService;
    private HoneyGatherService gatherService;

    @Override
    public void onEnable() {
        StartupBanner.print(this);
        saveDefaultConfig();
        saveResource("lang/messages_en.yml", false);
        saveResource("lang/messages_ru.yml", false);
        reloadBeeslifeConfig();
        getServer().getPluginManager().registerEvents(new HoneyHarvestListener(this, honeyItemService), this);
        getServer().getPluginManager().registerEvents(new HoneyDrinkListener(this, honeyItemService), this);
        getServer().getPluginManager().registerEvents(new HoneyGatherInteractListener(this), this);
        getServer().getPluginManager().registerEvents(new HoneyGatherGuiListener(this), this);
        var cmd = getCommand("spbeeslife");
        if (cmd != null) {
            cmd.setExecutor(this);
        } else {
            getLogger().severe("Command spbeeslife is not declared in plugin.yml");
        }
    }

    public BeeslifeMessages messages() {
        return messages;
    }

    public BeeslifeConfig beeslifeConfig() {
        return beeslifeConfig;
    }

    public HoneyItemService honeyItemService() {
        return honeyItemService;
    }

    public HoneyGatherService gatherService() {
        return gatherService;
    }

    private void reloadBeeslifeConfig() {
        reloadConfig();
        String lang = getConfig().getString("general.language", "en");
        messages = BeeslifeMessages.load(this, lang);
        beeslifeConfig = BeeslifeConfig.from(getConfig(), messages);
        if (honeyItemService == null) {
            honeyItemService = new HoneyItemService(this);
        }
        if (gatherService == null) {
            gatherService = new HoneyGatherService(this);
        }
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args) {
        String name = command.getName();
        if (!name.equalsIgnoreCase("spbeeslife") && !name.equalsIgnoreCase("spbees")) {
            return false;
        }
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("spbeeslife.admin.reload")) {
                sender.sendMessage(Component.text(messages.tr("command.no-permission"), NamedTextColor.RED));
                return true;
            }
            reloadBeeslifeConfig();
            sender.sendMessage(Component.text(messages.tr("command.reloaded"), NamedTextColor.GREEN));
            return true;
        }
        return false;
    }
}
