package betterbuffs;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;
import javax.inject.Inject;
import net.runelite.api.events.BeforeRender;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.plugins.*;
import net.runelite.client.ui.overlay.*;
import net.runelite.client.ui.overlay.infobox.*;
import net.runelite.client.ui.overlay.infobox.Timer;

/** Only in the test jar: tries the plugin in a real client, prints what it found and quits. */
@PluginDescriptor(name = "Better Buffs self-test")
public class SelfTestPlugin extends Plugin
{
	private BetterBuffsPlugin plugin;
	@Inject InfoBoxManager boxes;
	@Inject OverlayManager overlays;
	@Inject EventBus bus;
	@Inject ConfigManager configs;
	@Inject PluginManager plugins;
	@Inject net.runelite.client.ui.DrawManager draw;
	@Inject net.runelite.client.callback.ClientThread clientThread;
	private int bad;

	private void eq(String what, Object got, Object want)
	{
		boolean ok = Objects.equals(got, want);
		bad += ok ? 0 : 1;
		System.out.println("SELFTEST " + (ok ? "ok   " : "FAIL ") + what + (ok ? "" : ": got " + got + ", want " + want));
	}

	private boolean originals()
	{
		return overlays.anyMatch(o -> o instanceof InfoBoxOverlay);
	}

	private List<String> frame(int group)
	{
		bus.post(new BeforeRender());
		List<String> n = new ArrayList<>();
		plugin.buffs(group).forEach(b -> n.add(b.name));
		return n;
	}

	/** What RuneLite's own boxes hold. */
	private List<String> core()
	{
		List<String> n = new ArrayList<>();
		boxes.getInfoBoxes().stream().filter(b -> b.getName().equals(b.getName().toUpperCase())).forEach(b -> n.add(b.getName()));
		return n;
	}

	private void frameDone()
	{
		draw.processDrawComplete(() -> null);
	}

	private void replacing()
	{
		frameDone();
		List<String> before = core();
		frame(1);
		eq("RuneLite's boxes are empty while drawing", core(), Collections.emptyList());
		frameDone();
		eq("and back in the same order after", core(), before);
		eq("a lost end of frame doesn't matter", frame(1).size(), 3);
		frame(1);
		frameDone();
		eq("still back", core(), before);

		InfoBox extra = timer("EXTRA", 60);
		boxes.addInfoBox(extra);
		int entries = extra.getMenuEntries().size();
		eq("a new buff shows", frame(1).contains("EXTRA"), true);
		frameDone();
		eq("no extra menu options", extra.getMenuEntries().size(), entries);
		boxes.removeInfoBox(extra);
		eq("a buff that ends goes away", frame(1).contains("EXTRA"), false);
		frameDone();
		boxes.addInfoBox(timer("EXTRA", 60));
		frame(1);
		frameDone();
		boxes.removeIf(b -> b.getName().equals("EXTRA"));
		eq("the other way of ending too", frame(1).contains("EXTRA"), false);
		frameDone();

		configs.setConfiguration("betterbuffs", "hidden", "LONG");
		configs.setConfiguration("betterbuffs", "rest", false);
		configs.setConfiguration("betterbuffs", "g1Buffs", "SHORT");
		eq("only the listed one here", frame(1), Collections.singletonList("SHORT"));
		eq("the unlisted one stays in RuneLite's", core(), Collections.singletonList("MID"));
		frameDone();
		configs.setConfiguration("betterbuffs", "instead", false);
		frame(1);
		eq("switched off: all stay in RuneLite's", new TreeSet<>(core()), new TreeSet<>(before));
		frameDone();
		configs.setConfiguration("betterbuffs", "instead", true);
		configs.setConfiguration("betterbuffs", "hidden", "");
		configs.setConfiguration("betterbuffs", "rest", true);
		configs.setConfiguration("betterbuffs", "g1Buffs", "");

		List<InfoBox> many = new ArrayList<>();
		for (int i = 0; i < 17; i++)
		{
			InfoBox b = timer("MANY" + i, 600);
			if (i % 2 == 0)
			{
				// As item icons are
				net.runelite.client.util.AsyncBufferedImage im = new net.runelite.client.util.AsyncBufferedImage(clientThread, 36, 32, 2);
				im.loaded();
				b.setImage(im);
			}
			many.add(b);
			boxes.addInfoBox(b);
		}
		for (String on : new String[]{"false", "true", "false", "true"})
		{
			configs.setConfiguration("betterbuffs", "instead", on);
			long t = System.nanoTime();
			for (int i = 0; i < 3000; i++)
			{
				bus.post(new BeforeRender());
				frameDone();
			}
			System.out.println("SELFTEST ok   20 buffs, replace " + on + ": " + (System.nanoTime() - t) / 3000 / 1000 + " microseconds a frame");
		}
		many.forEach(boxes::removeInfoBox);
		eq("back to the start", new TreeSet<>(core()), new TreeSet<>(before));
		clash();
	}

	/** Frames on two threads at once, while the plugin goes on and off: no box may be lost or doubled. */
	private void clash()
	{
		java.util.concurrent.atomic.AtomicBoolean stop = new java.util.concurrent.atomic.AtomicBoolean();
		int[] frames = {0};
		Thread game = new Thread(() ->
		{
			for (; !stop.get(); frames[0]++)
			{
				plugin.onBeforeRender(new BeforeRender());
				frameDone();
				Thread.yield();
			}
		});
		game.start();
		for (int i = 0; i < 300; i++)
		{
			plugin.shutDown();
			plugin.startUp();
		}
		boolean alive = game.isAlive();
		stop.set(true);
		try
		{
			game.join(5000);
		}
		catch (InterruptedException e)
		{
			bad++;
		}
		frameDone();
		eq("the game kept drawing", alive && frames[0] > 300, true);
		List<String> after = core();
		Collections.sort(after);
		eq("no box lost or doubled when switched off mid-frame", after, Arrays.asList("LONG", "MID", "SHORT"));
	}

	private GroupOverlay overlay(int n)
	{
		GroupOverlay[] f = {null};
		overlays.anyMatch(o ->
		{
			if (o.getName().equals("BetterBuffsGroup" + n))
			{
				f[0] = (GroupOverlay) o;
			}
			return false;
		});
		return f[0];
	}

	@Override
	protected void startUp()
	{
		javax.swing.Timer t = new javax.swing.Timer(1500, e -> run());
		t.setRepeats(false);
		t.start();
	}

	private Timer timer(String name, int seconds)
	{
		return new Timer(seconds, ChronoUnit.SECONDS, new BufferedImage(20, 20, BufferedImage.TYPE_INT_ARGB), this)
		{
			@Override
			public String getName()
			{
				return name;
			}
		};
	}

	private void run()
	{
		try
		{
			plugin = (BetterBuffsPlugin) plugins.getPlugins().stream().filter(p -> p instanceof BetterBuffsPlugin).findFirst().get();
			eq("started", plugins.isPluginActive(plugin), true);
			boxes.addInfoBox(timer("LONG", 90));
			boxes.addInfoBox(timer("SHORT", 5));
			boxes.addInfoBox(timer("MID", 40));
			// Another plugin that hides RuneLite's boxes, if there is one, has to work next to this one
			for (Plugin other : plugins.getPlugins())
			{
				if (other.getClass().getSimpleName().equals("HideInfoboxesPlugin"))
				{
					frame(1);
					eq("the other plugin hides RuneLite's boxes", originals(), false);
					eq("ours still shows them", frame(1).size(), 3);
					plugins.setPluginEnabled(other, false);
					plugins.stopPlugin(other);
					eq("they come back when it's off", originals(), true);
				}
			}
			eq("RuneLite's boxes are left alone", originalsAfterFrame(), true);
			List<String> all = frame(1);
			eq("all three shown", new TreeSet<>(all), new TreeSet<>(Arrays.asList("LONG", "SHORT", "MID")));

			replacing();
			configs.setConfiguration("betterbuffs", "g1Sort", SortMode.ENDING_FIRST);
			eq("sorted by time left", frame(1), Arrays.asList("SHORT", "MID", "LONG"));
			configs.setConfiguration("betterbuffs", "g2Enabled", true);
			configs.setConfiguration("betterbuffs", "g2Buffs", "MI*");
			eq("moved to group 2", frame(2), Collections.singletonList("MID"));
			configs.setConfiguration("betterbuffs", "hidden", "LONG");
			eq("hidden", frame(1), Collections.singletonList("SHORT"));
			configs.setConfiguration("betterbuffs", "hidden", "");
			configs.setConfiguration("betterbuffs", "g2Enabled", false);
			frame(1);

			GroupOverlay o = overlay(1);
			eq("has a place", o.getPreferredLocation() != null, true);
			o.getBounds().setLocation(100, 300);
			BufferedImage im = new BufferedImage(260, 400, BufferedImage.TYPE_INT_ARGB);
			Graphics2D g = im.createGraphics();
			g.translate(100, 300);
			eq("reports one box, whatever it holds", o.render(g), new Dimension(31, 31));
			ImageIO.write(im, "png", new File(System.getProperty("user.home"), "selftest.png"));
			eq("third box is above the first", Optional.ofNullable(o.at(110, 275)).map(b -> b.name).orElse(null), "LONG");

			configs.setConfiguration("betterbuffs", "preview", true);
			eq("preview of group 1", frame(1).contains("Boost Strength"), true);
			configs.setConfiguration("betterbuffs", "g2Enabled", true);
			configs.setConfiguration("betterbuffs", "g2Buffs", "SMELLING_SALTS, Boost Ranged, STAMINA, OOPS");
			eq("preview of group 2", new TreeSet<>(frame(2)), new TreeSet<>(Arrays.asList("SMELLING_SALTS", "Boost Ranged", "STAMINA", "OOPS")));
			eq("icons that don't need the game", plugin.buffs(2).stream().filter(b -> b.image != null).count() >= 2, true);
			eq("not in group 1 as well", frame(1).contains("STAMINA"), false);
			overlay(2).render(new BufferedImage(200, 200, BufferedImage.TYPE_INT_ARGB).createGraphics());
			configs.setConfiguration("betterbuffs", "g2Enabled", false);
			configs.setConfiguration("betterbuffs", "preview", false);

			frame(1);
			eq("taken when turned off", core().isEmpty(), true);
			plugins.setPluginEnabled(plugin, false);
			plugins.stopPlugin(plugin);
			eq("RuneLite's boxes are still there", originals(), true);
			eq("and full again", core().size(), 3);
			eq("its own are gone", overlay(1), null);
		}
		catch (Throwable x)
		{
			bad++;
			x.printStackTrace(System.out);
		}
		System.out.println("SELFTEST " + (bad == 0 ? "all passed" : bad + " failed"));
		Runtime.getRuntime().halt(bad);
	}

	private boolean originalsAfterFrame()
	{
		frame(1);
		return originals();
	}
}
