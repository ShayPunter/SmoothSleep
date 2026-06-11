package com.luffbox.smoothsleep.lib.hooks;

import org.bukkit.entity.Player;

import java.lang.reflect.Method;

/**
 * User helper for Purpur servers. Purpur adds a {@code Player#isAfk()} method that isn't part of the Paper API
 * we compile against, so it's invoked reflectively (it's guaranteed present when the server is detected as Purpur).
 */
public class PurpurUserHelper implements UserHelper {

	private Method isAfkMethod;

	public PurpurUserHelper() {
		try {
			isAfkMethod = Player.class.getMethod("isAfk");
		} catch (NoSuchMethodException ignored) {
			isAfkMethod = null;
		}
	}

	@Override
	public String getNickname(Player p) { return p.getDisplayName(); }

	@Override
	public boolean isAfk(Player p) {
		if (isAfkMethod == null) { return false; }
		try {
			return (boolean) isAfkMethod.invoke(p);
		} catch (Exception e) {
			return false;
		}
	}

	@Override
	public boolean isVanished(Player p) { return false; }
}
