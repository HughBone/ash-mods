package com.advancementabilities;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Whether a class (below a given base) declares its own version of a method, so locked actions only show a message when they'd really do something. */
public final class Overrides {
	private static final Map<String, Boolean> cache = new ConcurrentHashMap<>();

	private Overrides() {}

	public static boolean overrides(Class<?> cls, Class<?> base, String method) {
		return cache.computeIfAbsent(cls.getName() + "#" + method, k -> {
			for (Class<?> c = cls; c != null && c != base; c = c.getSuperclass()) {
				for (Method m : c.getDeclaredMethods()) {
					if (m.getName().equals(method)) {
						return true;
					}
				}
			}
			return false;
		});
	}
}
