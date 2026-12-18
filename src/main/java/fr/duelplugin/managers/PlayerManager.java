package fr.duelplugin.managers;

import fr.duelplugin.DuelPlugin;
import fr.duelplugin.models.DuelPlayer;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PlayerManager {

    private final DuelPlugin plugin;
    private final Map<UUID, DuelPlayer> players;
    private final File dataFile;
    private FileConfiguration dataConfig;

    public PlayerManager(DuelPlugin plugin) {
        this.plugin = plugin;
        this.players = new HashMap<>();
        this.dataFile = new File(plugin.getDataFolder(), "players.yml");
        loadData();
    }

    public void loadData() {
        if (!dataFile.exists()) {
            try {
                plugin.getDataFolder().mkdirs();
                dataFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().warning("Failed to create players.yml: " + e.getMessage());
            }
        }
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
        for (String key : dataConfig.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                DuelPlayer dp = new DuelPlayer(uuid);

                // Load per-mode stats first (they also seed the in-memory totals)
                var modesSection = dataConfig.getConfigurationSection(key + ".modes");
                if (modesSection != null) {
                    for (String mode : modesSection.getKeys(false)) {
                        int modeKills = modesSection.getInt(mode + ".kills", 0);
                        int modeDeaths = modesSection.getInt(mode + ".deaths", 0);
                        for (int i = 0; i < modeKills; i++) dp.addKill(mode);
                        for (int i = 0; i < modeDeaths; i++) dp.addDeath(mode);
                    }
                }

                // Totals always come from the saved totals so per-mode stats
                // are not counted twice (fall back to the per-mode sum otherwise)
                dp.setTotals(
                        dataConfig.getInt(key + ".kills", dp.getTotalKills()),
                        dataConfig.getInt(key + ".deaths", dp.getTotalDeaths()));

                // Restore win streaks exactly as saved
                dp.setStreaks(
                        dataConfig.getInt(key + ".winstreak", 0),
                        dataConfig.getInt(key + ".bestwinstreak", 0));

                players.put(uuid, dp);
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to load player data for: " + key + " (" + e.getMessage() + ")");
            }
        }
    }

    public void saveData() {
        for (Map.Entry<UUID, DuelPlayer> entry : players.entrySet()) {
            String uuid = entry.getKey().toString();
            DuelPlayer dp = entry.getValue();
            dataConfig.set(uuid + ".kills", dp.getTotalKills());
            dataConfig.set(uuid + ".deaths", dp.getTotalDeaths());
            dataConfig.set(uuid + ".winstreak", dp.getWinStreak());
            dataConfig.set(uuid + ".bestwinstreak", dp.getBestWinStreak());

            // Persist per-mode stats so they survive a restart
            dataConfig.set(uuid + ".modes", null);
            dp.getKillsByMode().forEach((mode, kills) ->
                    dataConfig.set(uuid + ".modes." + mode + ".kills", kills));
            dp.getDeathsByMode().forEach((mode, deaths) ->
                    dataConfig.set(uuid + ".modes." + mode + ".deaths", deaths));
        }
        try {
            dataConfig.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to save players.yml: " + e.getMessage());
        }
    }

    public DuelPlayer getDuelPlayer(UUID uuid) {
        return players.computeIfAbsent(uuid, DuelPlayer::new);
    }

    public void saveAndUnload() {
        saveData();
        players.clear();
    }
}
