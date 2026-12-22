package dev.rlx.client.hud;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import dev.rlx.client.Lang;
import dev.rlx.client.RlxClient;
import dev.rlx.client.RlxConfig;
import dev.rlx.client.Theme;
import java.awt.image.BufferedImage;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Clips: Taste einmal druecken startet die Aufnahme, nochmal druecken beendet sie.
 * Die Bilder (JPEG, 30 pro Sekunde, hoechstens 1280 Pixel breit) landen in einem Clip-Ordner,
 * der Launcher wandelt sie danach in ein MP4 um. Kein Ton.
 */
public final class Clips {
	private static final int MAX_W = 1280;
	private static final long PERIOD = 33_333_333L;
	private static final long MAX_NANOS = 5L * 60L * 1_000_000_000L;
	private static final Object LOCK = new Object();
	private static final AtomicInteger pending = new AtomicInteger();

	private static volatile boolean recording;
	private static volatile boolean errored;
	private static volatile String errMsg = "";
	private static volatile boolean grabbing;
	private static long grabStart;
	private static Path dir;
	private static long startNs;
	private static long lastNs;
	private static int count;
	private static int lockW;
	private static int lockH;
	private static final List<Long> times = new ArrayList<>();
	private static ExecutorService pool;
	private static Method grabMethod;
	private static boolean grabSearched;

	private Clips() {
	}

	public static boolean active() {
		return recording;
	}

	private static Path baseDir() {
		String p = System.getProperty("rlx.clips");
		if (p != null && !p.isBlank()) {
			return Paths.get(p);
		}
		return FabricLoader.getInstance().getGameDir().resolve("rlx-clips");
	}

	private static void say(Minecraft mc, String text) {
		try {
			if (mc.player != null) {
				mc.player.displayClientMessage(Component.literal("[RLX] " + text), true);
			}
		} catch (Throwable t) {
			// Meldung ist nur ein Extra
		}
	}

	public static void toggle(Minecraft mc) {
		if (!RlxConfig.clipsOn) {
			return;
		}
		if (recording) {
			stop(mc);
		} else {
			start(mc);
		}
	}

	private static Method findGrab() {
		if (!grabSearched) {
			grabSearched = true;
			for (Method m : Screenshot.class.getDeclaredMethods()) {
				if (!Modifier.isStatic(m.getModifiers()) || !m.getName().equals("takeScreenshot")) {
					continue;
				}
				Class<?>[] p = m.getParameterTypes();
				boolean two = p.length == 2 && p[0] == RenderTarget.class && p[1] == Consumer.class;
				boolean three = p.length == 3 && p[0] == RenderTarget.class && p[1] == int.class && p[2] == Consumer.class;
				boolean one = p.length == 1 && p[0] == RenderTarget.class && m.getReturnType() == NativeImage.class;
				if (two || three || one) {
					m.setAccessible(true);
					grabMethod = m;
					break;
				}
			}
		}
		return grabMethod;
	}

	private static void start(Minecraft mc) {
		if (mc.player == null) {
			return;
		}
		if (findGrab() == null) {
			say(mc, Lang.t("Clips are not supported in this version"));
			return;
		}
		try {
			String name = "clip_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
			Path d = baseDir().resolve(name);
			Files.createDirectories(d);
			Files.writeString(d.resolve(".recording"), "1");
			synchronized (LOCK) {
				dir = d;
				count = 0;
				lockW = 0;
				lockH = 0;
				times.clear();
			}
			errored = false;
			errMsg = "";
			grabbing = false;
			pending.set(0);
			pool = Executors.newSingleThreadExecutor(r -> {
				Thread t = new Thread(r, "rlx-clips");
				t.setDaemon(true);
				return t;
			});
			startNs = System.nanoTime();
			lastNs = 0;
			recording = true;
			say(mc, Lang.t("Clip recording started"));
		} catch (Throwable t) {
			RlxClient.LOGGER.warn("Clip konnte nicht gestartet werden", t);
			say(mc, Lang.t("Clip failed") + ": " + t.getClass().getSimpleName());
		}
	}

	public static void stop(Minecraft mc) {
		if (!recording) {
			return;
		}
		recording = false;
		final Path d;
		final List<Long> t;
		final int n;
		final int w;
		final int h;
		synchronized (LOCK) {
			d = dir;
			t = new ArrayList<>(times);
			n = Math.min(count, t.size());
			w = lockW;
			h = lockH;
		}
		final ExecutorService p = pool;
		boolean failed = errored;
		p.execute(() -> finish(d, t, n, w, h));
		p.shutdown();
		if (failed) {
			say(mc, Lang.t("Clip failed") + ": " + errMsg);
		} else {
			say(mc, Lang.t("Clip saved"));
		}
	}

	/** Beim Beenden des Spiels eine laufende Aufnahme sauber abschliessen. */
	public static void onStopping(Minecraft mc) {
		if (recording) {
			stop(mc);
			try {
				if (pool != null) {
					pool.awaitTermination(5, TimeUnit.SECONDS);
				}
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
		}
	}

	private static void finish(Path d, List<Long> t, int n, int w, int h) {
		try {
			if (n <= 0) {
				try (var s = Files.walk(d)) {
					s.sorted(java.util.Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
				}
				return;
			}
			StringBuilder list = new StringBuilder("ffconcat version 1.0\n");
			for (int i = 0; i < n; i++) {
				double dur = i + 1 < n ? Math.max(0.001, (t.get(i + 1) - t.get(i)) / 1000.0) : 0.034;
				list.append(String.format(Locale.ROOT, "file 'frame_%06d.jpg'\nduration %.3f\n", i + 1, dur));
			}
			list.append(String.format(Locale.ROOT, "file 'frame_%06d.jpg'\n", n));
			Files.writeString(d.resolve("list.txt"), list.toString(), StandardCharsets.UTF_8);
			double seconds = (t.get(n - 1) - t.get(0)) / 1000.0 + 0.034;
			String json = String.format(Locale.ROOT,
					"{\"fps\":30,\"width\":%d,\"height\":%d,\"frames\":%d,\"seconds\":%.2f,\"created\":%d,\"name\":\"%s\"}",
					w, h, n, seconds, System.currentTimeMillis(), d.getFileName().toString());
			Files.writeString(d.resolve("clip.json"), json, StandardCharsets.UTF_8);
		} catch (Throwable e) {
			RlxClient.LOGGER.warn("Clip konnte nicht abgeschlossen werden", e);
		} finally {
			try {
				Files.deleteIfExists(d.resolve(".recording"));
			} catch (Throwable ignored) {
				// egal
			}
		}
	}

	/** Pro Bild einmal aufrufen (am Ende des HUD). Nimmt hoechstens 30 Bilder pro Sekunde auf. */
	public static void frame(Minecraft mc) {
		if (!recording) {
			return;
		}
		long now = System.nanoTime();
		if (now - startNs > MAX_NANOS) {
			stop(mc);
			say(mc, Lang.t("Clip ended automatically (5 minutes)"));
			return;
		}
		if (errored) {
			stop(mc);
			return;
		}
		if (grabbing && now - grabStart > 2_000_000_000L) {
			grabbing = false;
		}
		if (grabbing || pending.get() > 24) {
			return;
		}
		if (count > 0 && now - lastNs < PERIOD) {
			return;
		}
		grabbing = true;
		grabStart = now;
		lastNs = now;
		final long offsetMs = (now - startNs) / 1_000_000L;
		try {
			RenderTarget rt = mc.getMainRenderTarget();
			Method m = grabMethod;
			Consumer<NativeImage> sink = img -> consume(img, offsetMs);
			int pc = m.getParameterCount();
			if (pc == 2) {
				m.invoke(null, rt, sink);
			} else if (pc == 3) {
				m.invoke(null, rt, 1, sink);
			} else {
				NativeImage img = (NativeImage) m.invoke(null, rt);
				sink.accept(img);
			}
		} catch (Throwable t) {
			grabbing = false;
			errored = true;
			errMsg = t.getClass().getSimpleName();
			RlxClient.LOGGER.warn("Clip-Bild konnte nicht aufgenommen werden", t);
		}
	}

	private static void consume(NativeImage img, long offsetMs) {
		try {
			if (!recording) {
				return;
			}
			int w = img.getWidth();
			int h = img.getHeight();
			if (lockW == 0) {
				lockW = Math.min(w, MAX_W) & ~1;
				lockH = ((int) Math.round(h * (double) lockW / w)) & ~1;
			}
			if (lockW < 2 || lockH < 2) {
				throw new IllegalStateException("size");
			}
			final int fw = lockW;
			final int fh = lockH;
			final int[] px = new int[fw * fh];
			for (int y = 0; y < fh; y++) {
				int sy = (int) ((long) y * h / fh);
				for (int x = 0; x < fw; x++) {
					px[y * fw + x] = img.getPixel((int) ((long) x * w / fw), sy);
				}
			}
			final int idx;
			final Path file;
			synchronized (LOCK) {
				idx = ++count;
				times.add(offsetMs);
				file = dir.resolve(String.format(Locale.ROOT, "frame_%06d.jpg", idx));
			}
			pending.incrementAndGet();
			pool.execute(() -> {
				try {
					BufferedImage bi = new BufferedImage(fw, fh, BufferedImage.TYPE_INT_RGB);
					bi.setRGB(0, 0, fw, fh, px, 0, fw);
					ImageIO.write(bi, "jpg", file.toFile());
				} catch (Throwable t) {
					errored = true;
					errMsg = t.getClass().getSimpleName();
				} finally {
					pending.decrementAndGet();
				}
			});
		} catch (Throwable t) {
			errored = true;
			errMsg = t.getClass().getSimpleName();
		} finally {
			try {
				img.close();
			} catch (Throwable ignored) {
				// egal
			}
			grabbing = false;
		}
	}

	/** Roter Punkt und Zeit oben in der Mitte, solange aufgenommen wird. */
	public static void drawIndicator(GuiGraphics g, Minecraft mc) {
		if (!recording) {
			return;
		}
		long sec = (System.nanoTime() - startNs) / 1_000_000_000L;
		String text = "REC " + sec / 60 + ":" + String.format(Locale.ROOT, "%02d", sec % 60);
		int w = mc.font.width(text);
		int cx = mc.getWindow().getGuiScaledWidth() / 2;
		int x = cx - (w + 12) / 2;
		g.fill(x - 4, 4, x + w + 16, 18, 0xB00A0A18);
		boolean blink = (System.currentTimeMillis() / 600) % 2 == 0;
		int c = blink ? 0xFFFF3B3B : 0xFF8A2020;
		g.fill(x + 1, 8, x + 7, 14, c);
		g.fill(x, 9, x + 8, 13, c);
		g.drawString(mc.font, text, x + 12, 7, 0xFFFFFFFF, false);
	}
}
