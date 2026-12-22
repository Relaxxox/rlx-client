package dev.rlx.client.hud;

import dev.rlx.client.RlxClient;
import dev.rlx.client.RlxConfig;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Blendet einzelne Partikel aus. Ohne Mixin: Die Partikel-Erzeuger von Minecraft werden per Reflection
 * (ueber den Feldtyp, ohne Namen) in einen Filter verpackt. Klappt etwas nicht, bleiben alle Partikel normal.
 */
public final class ParticleFilter {
	private static boolean failed;
	private static int cooldown;
	private static boolean wrapped;

	private ParticleFilter() {
	}

	/** Gehoert der Partikel zu denen, die der Spieler ausgeblendet hat? */
	public static boolean hidden(Object options) {
		if (!RlxConfig.particlesOn || RlxConfig.hiddenParticles.isEmpty() || !(options instanceof ParticleOptions po)) {
			return false;
		}
		try {
			return RlxConfig.hiddenParticles.contains(String.valueOf(BuiltInRegistries.PARTICLE_TYPE.getKey(po.getType())));
		} catch (Throwable t) {
			return false;
		}
	}

	private static final class Filter implements InvocationHandler {
		final Object original;

		Filter(Object original) {
			this.original = original;
		}

		@Override
		public Object invoke(Object proxy, java.lang.reflect.Method method, Object[] args) throws Throwable {
			if (method.getDeclaringClass() != Object.class && args != null && args.length > 0 && hidden(args[0])) {
				return null;
			}
			try {
				return method.invoke(original, args);
			} catch (InvocationTargetException e) {
				throw e.getCause();
			}
		}
	}

	public static void tick(Minecraft client) {
		if (failed || client.level == null || client.particleEngine == null) {
			return;
		}
		if (--cooldown > 0) {
			return;
		}
		cooldown = 40;
		boolean want = RlxConfig.particlesOn && !RlxConfig.hiddenParticles.isEmpty();
		if (!want && !wrapped) {
			return;
		}
		try {
			boolean any = scan(client.particleEngine, want);
			for (Field f : Minecraft.class.getDeclaredFields()) {
				if (f.getType().getSimpleName().equals("ParticleResources")) {
					f.setAccessible(true);
					Object res = f.get(client);
					if (res != null) {
						any |= scan(res, want);
					}
				}
			}
			wrapped = want && any;
		} catch (Throwable t) {
			failed = true;
			RlxClient.LOGGER.warn("Partikel-Filter nicht verfuegbar", t);
		}
	}

	/** Sucht in einem Objekt alle Maps, deren Werte Partikel-Erzeuger sind, und verpackt oder entpackt sie. */
	@SuppressWarnings("unchecked")
	private static boolean scan(Object holder, boolean wrap) throws Exception {
		boolean found = false;
		for (Field f : holder.getClass().getDeclaredFields()) {
			if (!Map.class.isAssignableFrom(f.getType())) {
				continue;
			}
			f.setAccessible(true);
			Object value = f.get(holder);
			if (!(value instanceof Map<?, ?> raw)) {
				continue;
			}
			Map<Object, Object> map = (Map<Object, Object>) raw;
			List<Object> keys = new ArrayList<>(map.keySet());
			for (Object key : keys) {
				Object v = map.get(key);
				if (!(v instanceof ParticleProvider<?>)) {
					continue;
				}
				found = true;
				boolean ours = Proxy.isProxyClass(v.getClass()) && Proxy.getInvocationHandler(v) instanceof Filter;
				if (wrap && !ours) {
					map.put(key, Proxy.newProxyInstance(ParticleProvider.class.getClassLoader(), new Class<?>[] {ParticleProvider.class}, new Filter(v)));
				} else if (!wrap && ours) {
					map.put(key, ((Filter) Proxy.getInvocationHandler(v)).original);
				}
			}
		}
		return found;
	}
}
