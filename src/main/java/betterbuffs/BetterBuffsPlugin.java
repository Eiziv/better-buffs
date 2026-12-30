package betterbuffs;

import com.google.inject.Provides;
import java.awt.Color;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.KeyCode;
import net.runelite.api.Menu;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.MenuOpened;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.InfoBoxMenuClicked;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.SkillIconManager;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.DrawManager;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.OverlayMenuEntry;
import net.runelite.client.ui.overlay.infobox.InfoBox;
import net.runelite.client.ui.overlay.infobox.InfoBoxManager;
import net.runelite.client.ui.overlay.infobox.InfoBoxOverlay;
import net.runelite.client.ui.overlay.infobox.LoopTimer;
import net.runelite.client.ui.overlay.infobox.Timer;
import net.runelite.client.ui.overlay.tooltip.Tooltip;
import net.runelite.client.ui.overlay.tooltip.TooltipManager;
import net.runelite.client.util.AsyncBufferedImage;
import net.runelite.client.util.Text;

@PluginDescriptor(
	name = "Better Buffs",
	description = "Extra buff boxes with groups, growth in any direction, sorting, looks and warnings",
	tags = {"infobox", "buffs", "timers", "overlay", "boosts"}
)
public class BetterBuffsPlugin extends Plugin
{
	private static final String MENU_TARGET = "<col=aaffff>Better Buffs</col>";

	@Inject
	private Client client;
	@Inject
	private BetterBuffsConfig config;
	@Inject
	private OverlayManager overlayManager;
	@Inject
	private InfoBoxManager infoBoxManager;
	@Inject
	private TooltipManager tooltipManager;
	@Inject
	private EventBus eventBus;
	@Inject
	private DrawManager drawManager;
	@Inject
	private ItemManager itemManager;
	@Inject
	private SkillIconManager skillIcons;
	@Inject
	private SpriteManager spriteManager;

	final Painter painter = new Painter();
	private final List<GroupOverlay> overlays = new CopyOnWriteArrayList<>();
	/** Boxes taken out of RuneLite's for the frame being drawn. Also the lock for running: the plugin is turned off on another thread than the game's. */
	private final List<InfoBox> taken = new ArrayList<>();
	private boolean running;
	private final Runnable frameDone = this::putBack;
	/** The longest time seen for boxes that only give their time as text. */
	private final Map<Object, long[]> seen = new WeakHashMap<>();

	/** Icons for the preview, by buff name. */
	private final Map<String, BufferedImage> icons = new HashMap<>();

	private volatile List<List<KnownBuff>> preview;
	private volatile GroupSettings[] groups;
	private volatile List<String> hidden;
	private volatile Look look;
	private volatile List<List<Buff>> frame;

	@Provides
	BetterBuffsConfig provideConfig(ConfigManager manager)
	{
		return manager.getConfig(BetterBuffsConfig.class);
	}

	@Override
	protected void startUp()
	{
		frame = null;
		readConfig();
		Rectangle old = runeLiteBoxes();
		for (int n = 1; n <= BetterBuffsConfig.GROUPS; n++)
		{
			GroupOverlay o = new GroupOverlay(this, n);
			overlayManager.add(o);
			if (o.getPreferredLocation() == null)
			{
				// First time: start to the left of RuneLite's own boxes, level with the lowest
				int size = group(n).size;
				Point p = old == null ? new Point(100, 300) : new Point(old.x, old.y + old.height - size);
				o.setPreferredLocation(new Point(Math.max(0, p.x - (old == null ? n - 1 : n + 1) * (size + 10)), Math.max(0, p.y)));
				overlayManager.saveOverlay(o);
			}
			overlays.add(o);
		}
		synchronized (taken)
		{
			running = true;
		}
		drawManager.registerEveryFrameListener(frameDone);
	}

	@Override
	protected void shutDown()
	{
		synchronized (taken)
		{
			running = false;
			putBack();
			seen.clear();
		}
		drawManager.unregisterEveryFrameListener(frameDone);
		overlays.forEach(overlayManager::remove);
		overlays.clear();
		frame = null;
	}

	/**
	 * Returns the taken boxes to RuneLite as soon as the frame is drawn. They can't stay out: the plugin a box belongs to
	 * looks for it there when the buff ends, and nothing would tell us that it did.
	 */
	private void putBack()
	{
		synchronized (taken)
		{
			taken.forEach(infoBoxManager::addInfoBox);
			taken.clear();
		}
	}

	/** Where RuneLite's own boxes are, or null if there are none on screen. */
	private Rectangle runeLiteBoxes()
	{
		Rectangle[] biggest = {null};
		overlayManager.anyMatch(o ->
		{
			Rectangle b = o.getBounds();
			if (o instanceof InfoBoxOverlay && !b.isEmpty()
				&& (biggest[0] == null || b.width * b.height > biggest[0].width * biggest[0].height))
			{
				biggest[0] = new Rectangle(b);
			}
			return false;
		});
		return biggest[0];
	}

	private void readConfig()
	{
		GroupSettings[] g = new GroupSettings[BetterBuffsConfig.GROUPS];
		for (int n = 1; n <= g.length; n++)
		{
			g[n - 1] = GroupConfig.read(config, n);
		}
		Look k = new Look();
		k.background = config.background();
		k.border = config.border();
		k.borderWidth = config.borderWidth();
		k.radius = config.radius();
		k.prayerIconScale = config.prayerIconScale();
		k.statIconScale = config.statIconScale();
		k.iconScale = config.iconScale();
		k.otherIconScale = config.otherIconScale();
		k.iconOpacity = config.iconOpacity();
		k.font = config.font().getFont();
		k.textPlace = config.textPlace();
		k.outline = config.outline();
		k.ownTextColor = config.ownTextColor();
		k.textColor = config.textColor();
		k.timeFormat = config.timeFormat();
		k.tenths = config.tenths();
		k.progress = config.progress();
		k.progressColor = config.progressColor();
		k.progressFills = config.progressFills();
		k.warnSeconds = config.warnSeconds();
		k.warnColor = config.warnColor();
		k.warnText = config.warnText();
		k.warnBorder = config.warnBorder();
		k.warnBackground = config.warnBackground();
		k.flash = config.flash();
		k.flashMillis = Math.max(100, config.flashMillis());
		hidden = Text.fromCSV(config.hidden());
		look = k;
		preview = Preview.pick(g, hidden);
		groups = g;
	}

	GroupSettings group(int n)
	{
		return groups[n - 1];
	}

	Look look()
	{
		return look;
	}

	List<Buff> buffs(int n)
	{
		List<List<Buff>> f = frame;
		return f == null ? new ArrayList<>() : f.get(n - 1);
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged e)
	{
		if (BetterBuffsConfig.GROUP.equals(e.getGroup()))
		{
			readConfig();
		}
	}

	@Subscribe
	public void onProfileChanged(ProfileChanged e)
	{
		readConfig();
	}

	/** Collects the buffs once per frame, before the overlays draw them. */
	@Subscribe
	public void onBeforeRender(BeforeRender e)
	{
		putBack(); // in case the last frame never finished
		GroupSettings[] gs = groups;
		List<List<Buff>> raw = new ArrayList<>();
		for (GroupSettings ignored : gs)
		{
			raw.add(new ArrayList<>());
		}
		boolean preview = config.preview();
		collect(gs, preview, raw);
		if (preview)
		{
			for (GroupSettings g : gs)
			{
				List<KnownBuff> picked = this.preview.get(g.number - 1);
				raw.get(g.number - 1).addAll(picked.isEmpty()
					? Samples.make(System.currentTimeMillis())
					: previewBuffs(picked, System.currentTimeMillis()));
			}
		}
		List<List<Buff>> done = new ArrayList<>();
		for (GroupSettings g : gs)
		{
			done.add(Sorter.arrange(raw.get(g.number - 1), g));
		}
		frame = done;

		if (config.tooltips() && !client.isMenuOpen())
		{
			Buff b = hovered();
			if (b != null && b.source instanceof KnownBuff)
			{
				tooltipManager.add(new Tooltip(tooltip(((KnownBuff) b.source).description, b.name, true)));
			}
			else if (b != null && b.source instanceof InfoBox)
			{
				String tip = tooltip(((InfoBox) b.source).getTooltip(), b.name, config.names());
				if (!tip.isEmpty())
				{
					tooltipManager.add(new Tooltip(tip));
				}
			}
		}
	}

	private List<Buff> previewBuffs(List<KnownBuff> picked, long now)
	{
		List<Buff> out = new ArrayList<>();
		for (KnownBuff k : picked)
		{
			Buff b = new Buff();
			b.source = k;
			b.name = k.name;
			b.image = icon(k);
			b.textColor = Color.WHITE;
			if (k.isBoost())
			{
				b.text = "118";
				b.textColor = Color.GREEN;
			}
			else
			{
				// Different lengths, so that sorting and warnings show
				b.total = 20_000L + Math.floorMod(k.name.hashCode(), 10) * 15_000L;
				b.left = b.total - now % b.total;
				b.text = Times.format(b.left, TimeFormat.CLOCK, false, null);
			}
			out.add(b);
		}
		return out;
	}

	/** Null until the game has loaded it. */
	private BufferedImage icon(KnownBuff k)
	{
		if (icons.containsKey(k.name))
		{
			return icons.get(k.name);
		}
		BufferedImage im = null;
		if (k.skill != null)
		{
			im = skillIcons.getSkillImage(k.skill);
		}
		else if (k.item >= 0)
		{
			AsyncBufferedImage item = itemManager.getImage(k.item);
			// It's blank until then, and the painter keeps what it has scaled
			item.onLoaded(() -> painter.forget(item));
			im = item;
		}
		else if (k.sprite >= 0)
		{
			spriteManager.getSpriteAsync(k.sprite, 0, s -> icons.put(k.name, s));
		}
		else
		{
			im = Samples.questionMark();
		}
		icons.putIfAbsent(k.name, im);
		return im;
	}

	static String tooltip(String tip, String name, boolean names)
	{
		tip = tip == null ? "" : tip;
		if (!names)
		{
			return tip;
		}
		return (tip.isEmpty() ? "" : tip + "</br>") + "<col=808080>" + name + "</col>";
	}

	/** Sorts RuneLite's boxes into the groups, and takes them out of RuneLite's for this frame. */
	private void collect(GroupSettings[] gs, boolean preview, List<List<Buff>> raw)
	{
		boolean instead = config.instead();
		synchronized (taken)
		{
			if (!running)
			{
				return; // turned off while this frame was starting: nothing would put them back
			}
			for (InfoBox box : infoBoxManager.getInfoBoxes())
			{
				Buff b = read(box);
				if (b == null)
				{
					continue;
				}
				boolean hide = Sorter.find(hidden, b.name) >= 0;
				if (!hide && !Sorter.shows(b.name, gs))
				{
					continue; // left to RuneLite
				}
				if (instead)
				{
					infoBoxManager.removeInfoBox(box);
					taken.add(box);
				}
				if (!hide && !preview)
				{
					raw.get(Sorter.groupOf(b.name, gs) - 1).add(b);
				}
			}
		}
	}

	private Buff read(InfoBox box)
	{
		if (!box.render())
		{
			return null;
		}
		Buff b = new Buff();
		b.source = box;
		b.name = box.getName();
		b.text = box.getText();
		b.textColor = box.getTextColor();
		b.image = box.getImage();
		if (box instanceof Timer)
		{
			Timer t = (Timer) box;
			b.left = Math.max(0, Duration.between(Instant.now(), t.getEndTime()).toMillis());
			b.total = t.getDuration().toMillis();
		}
		else if (!(box instanceof LoopTimer)) // those start over, so they never run out
		{
			b.left = Times.parse(b.text);
			if (b.left >= 0)
			{
				long[] s = seen.computeIfAbsent(box, x -> new long[]{b.left, b.left});
				if (b.left > s[1])
				{
					s[0] = b.left; // renewed
				}
				s[1] = b.left;
				b.total = s[0];
			}
		}
		return b;
	}

	private Buff hovered()
	{
		net.runelite.api.Point m = client.getMouseCanvasPosition();
		if (m == null)
		{
			return null;
		}
		for (GroupOverlay o : overlays)
		{
			Buff b = o.at(m.getX(), m.getY());
			if (b != null)
			{
				return b;
			}
		}
		return null;
	}

	@Subscribe
	public void onMenuOpened(MenuOpened e)
	{
		if (!client.isKeyPressed(KeyCode.KC_SHIFT) || config.preview())
		{
			return;
		}
		Buff b = hovered();
		if (b == null || !(b.source instanceof InfoBox))
		{
			return;
		}
		InfoBox box = (InfoBox) b.source;
		Menu menu = client.getMenu();
		add(menu, "Hide this buff", () -> config.hidden(append(config.hidden(), b.name)));
		int now = Sorter.groupOf(b.name, groups);
		for (int n = BetterBuffsConfig.GROUPS; n >= 1; n--)
		{
			int to = n;
			if (n != now && group(n).enabled)
			{
				add(menu, "Move to group " + n, () -> move(b.name, to));
			}
		}
		// What the buff's own plugin offers. RuneLite's Detach, Flip and Delete only apply to its own boxes.
		for (OverlayMenuEntry entry : box.getMenuEntries())
		{
			String option = entry.getOption();
			if (!"Detach".equals(option) && !"Flip".equals(option) && !"Delete".equals(option))
			{
				menu.createMenuEntry(-1)
					.setOption(option)
					.setTarget(entry.getTarget())
					.setType(MenuAction.RUNELITE)
					.onClick(x -> eventBus.post(new InfoBoxMenuClicked(entry, box)));
			}
		}
	}

	private static MenuEntry add(Menu menu, String option, Runnable run)
	{
		return menu.createMenuEntry(-1)
			.setOption(option)
			.setTarget(MENU_TARGET)
			.setType(MenuAction.RUNELITE)
			.onClick(x -> run.run());
	}

	private void move(String name, int to)
	{
		for (int n = 1; n <= BetterBuffsConfig.GROUPS; n++)
		{
			List<String> list = new ArrayList<>(group(n).buffs);
			boolean changed = list.removeIf(s -> s.equalsIgnoreCase(name));
			// Group 1 gets everything unlisted, but only a listing there beats another group's wildcard
			if (n == to)
			{
				changed = list.add(name);
			}
			if (changed)
			{
				GroupConfig.setBuffs(config, n, Text.toCSV(list));
			}
		}
	}

	private static String append(String csv, String name)
	{
		List<String> list = new ArrayList<>(Text.fromCSV(csv));
		list.add(name);
		return Text.toCSV(list);
	}

	/** Stand-ins for groups that list nothing. */
	static final class Samples
	{
		private static final Color[] COLORS = {
			new Color(0xC0392B), new Color(0x27AE60), new Color(0x2980B9), new Color(0x8E44AD), new Color(0xD4AC0D)};
		private static final BufferedImage[] ICONS = new BufferedImage[COLORS.length];

		static List<Buff> make(long now)
		{
			List<Buff> out = new ArrayList<>();
			for (int i = 0; i < 5; i++)
			{
				if (ICONS[i] == null)
				{
					ICONS[i] = icon(COLORS[i]);
				}
				Buff b = new Buff();
				b.name = "Sample " + (i + 1);
				b.image = ICONS[i];
				b.textColor = Color.WHITE;
				if (i == 0)
				{
					b.text = "118";
					b.textColor = Color.GREEN;
				}
				else
				{
					b.total = i * 20_000L;
					b.left = b.total - now % b.total;
					b.text = Times.format(b.left, TimeFormat.CLOCK, false, null);
				}
				out.add(b);
			}
			return out;
		}

		static BufferedImage questionMark()
		{
			BufferedImage im = new BufferedImage(20, 20, BufferedImage.TYPE_INT_ARGB);
			java.awt.Graphics2D g = im.createGraphics();
			g.setFont(net.runelite.client.ui.FontManager.getRunescapeBoldFont().deriveFont(24f));
			g.setColor(new Color(0xFF6B6B));
			g.drawString("?", (20 - g.getFontMetrics().stringWidth("?")) / 2, 18);
			g.dispose();
			return im;
		}

		private static BufferedImage icon(Color c)
		{
			BufferedImage im = new BufferedImage(24, 24, BufferedImage.TYPE_INT_ARGB);
			java.awt.Graphics2D g = im.createGraphics();
			g.setColor(c.darker());
			g.fillOval(3, 3, 18, 18);
			g.setColor(c);
			g.fillOval(5, 5, 14, 14);
			g.dispose();
			return im;
		}
	}
}
