package com.luffbox.smoothsleep;

import com.luffbox.smoothsleep.lib.ConfigHelper;
import com.luffbox.smoothsleep.lib.LoggablePlugin;
import com.luffbox.smoothsleep.lib.Purgeable;
import com.luffbox.smoothsleep.lib.actionbar.ActionBarHelper;
import com.luffbox.smoothsleep.lib.actionbar.PaperActionHelper;
import com.luffbox.smoothsleep.lib.hooks.*;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.Map;

public class DataStore implements Purgeable {

	private final SmoothSleep pl;
	private final Map<World, WorldData> worldData = new HashMap<>();
	private final Map<Player, PlayerData> playerData = new HashMap<>();

	private boolean pluginEnabled = true;

	public ConfigHelper config;
	public UserHelper userHelper;
	public ActionBarHelper actionBarHelper;
	public PlaceholderHelper placeholders;
	public double baseTimeSpeed = 1.0;

	public DataStore(SmoothSleep plugin) {
		pl = plugin;
		config = new ConfigHelper(pl);

		Plugin ess = pl.getServer().getPluginManager().getPlugin("Essentials");
		Plugin cmi = pl.getServer().getPluginManager().getPlugin("CMI");
		if (ess != null && ess.isEnabled()) { userHelper = new EssUserHelper(pl); }
		else if (cmi != null && cmi.isEnabled()) { userHelper = createCmiUserHelper(); }
		else if (SmoothSleep.serverType == LoggablePlugin.ServerType.PURPUR) { userHelper = new PurpurUserHelper(); }
		else { userHelper = new DefUserHelper(); }

		Plugin papi = pl.getServer().getPluginManager().getPlugin("PlaceholderAPI");
		if (papi != null && papi.isEnabled()) {
			placeholders = new PlaceholderAPIHelper(pl);
		} else { placeholders = new DefPlaceholderHelper(pl); }

		// SmoothSleep now requires Paper (or a Paper fork), so the Adventure-backed action bar is always available.
		actionBarHelper = new PaperActionHelper();

		SmoothSleep.logDebug("DataStore initialized");
	}

	// CMI is hooked reflectively so the plugin doesn't need a compile-time dependency on its API.
	// If anything goes wrong setting up the hook, fall back to a sensible default rather than failing to load.
	private UserHelper createCmiUserHelper() {
		try {
			return new CmiUserHelper(pl);
		} catch (Throwable t) {
			SmoothSleep.logWarning("Failed to hook into CMI (" + t.getMessage() + "), falling back to default user handling");
			return SmoothSleep.serverType == LoggablePlugin.ServerType.PURPUR ? new PurpurUserHelper() : new DefUserHelper();
		}
	}

	public void init() {
		if (config == null) { SmoothSleep.logDebug("DataStore#init() - Config null"); }
		if (config.worlds == null || config.worlds.isEmpty()) { SmoothSleep.logDebug("DataStore#init() - No worlds in config"); }
		config.worlds.forEach((w, ws) -> {
			WorldData wd = new WorldData(pl, w, ws);
			worldData.put(w, wd);
			wd.getPlayers().forEach(plr -> playerData.put(plr, new PlayerData(pl, plr)));
		});
	}

	public void reload() {
		purgeData();
		config.reload();
		init();
	}

	public boolean worldEnabled(World w) { return config.worlds.containsKey(w); }

	public PlayerData addPlayer(Player plr) {
		PlayerData pd;
		if (!playerData.containsKey(plr)) {
			pd = new PlayerData(pl, plr);
			playerData.put(plr, pd);
		} else { pd = playerData.get(plr); }
		return pd;
	}

	public void removePlayer(Player plr) {
		PlayerData pd = playerData.remove(plr);
		if (pd != null) pd.purgeData();
	}

	public boolean isPluginEnabled() { return pluginEnabled; }
	public void setPluginEnabled(boolean enabled) {
		pluginEnabled = enabled;
		pl.getServer().getScheduler().runTaskLater(pl, () -> {
			for (WorldData wd : worldData.values()) {
				for (PlayerData pd : wd.getPlayerData()) {
					pd.clearActionBar();
					pd.clearTitles();
					pd.hideBossBar();
				}
			}
		}, 1L);
	}

	public Map<World, WorldData> getWorldData() { return new HashMap<>(worldData); }
	public WorldData getWorldData(World w) { return w == null ? null : worldData.get(w); }
	public WorldData getWorldData(Player p) { return p == null ? null : worldData.get(p.getWorld()); }
	public PlayerData getPlayerData(Player p) { return p == null ? null : playerData.get(p); }

	@Override
	public void purgeData() {
		if (!worldData.isEmpty()) {
			worldData.values().forEach(WorldData::purgeData);
			worldData.clear();
		}
		if (!playerData.isEmpty()) {
			playerData.values().forEach(PlayerData::purgeData);
			playerData.clear();
		}
	}
}
