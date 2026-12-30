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

			plugins.setPluginEnabled(plugin, false);
			plugins.stopPlugin(plugin);
			eq("RuneLite's boxes are still there", originals(), true);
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
