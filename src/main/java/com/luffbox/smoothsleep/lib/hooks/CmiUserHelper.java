package com.luffbox.smoothsleep.lib.hooks;

import com.luffbox.smoothsleep.SmoothSleep;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;

/**
 * User helper for CMI. CMI no longer publishes its API to a public Maven repository, so rather than carry a
 * fragile compile-time dependency we hook into it reflectively. All reflected types are guaranteed to be present
 * at runtime because this helper is only constructed when the CMI plugin is installed and enabled.
 */
public class CmiUserHelper implements UserHelper {

	private final Object playerManager;
	private final Method getUserMethod;
	private final Method getNickNameMethod;
	private final Method isAfkMethod;
	private final Method isVanishedMethod;

	public CmiUserHelper(SmoothSleep plugin) throws ReflectiveOperationException {
		Class<?> cmiClass = Class.forName("com.Zrips.CMI.CMI");
		Object cmi = cmiClass.getMethod("getInstance").invoke(null);
		if (cmi == null) { throw new NullPointerException("CMI.getInstance() returned null"); }

		playerManager = cmiClass.getMethod("getPlayerManager").invoke(cmi);
		getUserMethod = playerManager.getClass().getMethod("getUser", Player.class);

		Class<?> cmiUserClass = Class.forName("com.Zrips.CMI.Containers.CMIUser");
		getNickNameMethod = cmiUserClass.getMethod("getNickName");
		isAfkMethod = cmiUserClass.getMethod("isAfk");
		isVanishedMethod = cmiUserClass.getMethod("isVanished");

		SmoothSleep.logInfo("Hooked to CMI");
	}

	@Override
	public String getNickname(Player p) {
		try {
			return (String) getNickNameMethod.invoke(getUser(p));
		} catch (Exception e) {
			return p.getDisplayName();
		}
	}

	@Override
	public boolean isAfk(Player p) {
		try {
			return (boolean) isAfkMethod.invoke(getUser(p));
		} catch (Exception e) {
			return false;
		}
	}

	@Override
	public boolean isVanished(Player p) {
		try {
			return (boolean) isVanishedMethod.invoke(getUser(p));
		} catch (Exception e) {
			return false;
		}
	}

	private Object getUser(Player p) throws ReflectiveOperationException {
		return getUserMethod.invoke(playerManager, p);
	}
}
