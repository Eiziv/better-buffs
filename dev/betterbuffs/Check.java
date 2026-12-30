package betterbuffs;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.*;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;

/** Checks the rules and draws a picture of several setups. Run by test.sh. */
public class Check
{
	static int bad;

	static void eq(String what, Object got, Object want)
	{
		if (!Objects.equals(got, want))
		{
			bad++;
			System.out.println("FAIL " + what + ": got " + got + ", want " + want);
		}
	}

	/** The defaults of the settings interface, with some replaced. */
	static BetterBuffsConfig config(Map<String, Object> set)
	{
		return (BetterBuffsConfig) Proxy.newProxyInstance(Check.class.getClassLoader(), new Class[]{BetterBuffsConfig.class}, (p, m, a) ->
			set.containsKey(m.getName()) ? set.get(m.getName())
				: MethodHandlesHelper.callDefault(p, m));
	}

	static class MethodHandlesHelper
	{
		static Object callDefault(Object p, Method m) throws Throwable
		{
			return InvocationHandler.invokeDefault(p, m);
		}
	}

	static GroupSettings group(Object... kv)
	{
		Map<String, Object> s = new HashMap<>();
		for (int i = 0; i < kv.length; i += 2)
		{
			s.put("g1" + kv[i], kv[i + 1]);
		}
		return GroupConfig.read(config(s), 1);
	}

	static String layout(int n, GroupSettings g)
	{
		StringBuilder b = new StringBuilder();
		for (int i = 0; i < n; i++)
		{
			Point p = Layout.place(i, n, g);
			b.append(p.x).append(',').append(p.y).append(' ');
		}
		return b.toString().trim();
	}

	static Buff buff(String name, long left)
	{
		Buff b = new Buff();
		b.name = name;
		b.left = left;
		return b;
	}

	static String known(List<KnownBuff> l)
	{
		List<String> n = new ArrayList<>();
		l.forEach(b -> n.add((b.isUnknown() ? "?" : "") + b.name));
		return String.join(",", n);
	}

	static String names(List<Buff> l)
	{
		StringBuilder b = new StringBuilder();
		l.forEach(x -> b.append(x.name));
		return b.toString();
	}

	public static void main(String[] a) throws Exception
	{
		// Every pair of directions and alignments: no two boxes share a place
		for (Direction grow : Direction.values())
		{
			for (Direction wrap : Direction.values())
			{
				for (Align al : Align.values())
				{
					GroupSettings g = group("Grow", grow, "Wrap", wrap, "Align", al, "PerLine", 3);
					Set<Point> at = new HashSet<>();
					for (int i = 0; i < 8; i++)
					{
						at.add(Layout.place(i, 8, g));
					}
					eq(grow + "/" + wrap + "/" + al, at.size(), 8);
				}
			}
		}
		eq("default grows from the bottom", layout(3, group()), "0,0 33,0 0,-33");
		eq("the bottom row stays put", layout(7, group()).startsWith("0,0 33,0 "), true);
		eq("column up", layout(3, group("Grow", Direction.UP, "PerLine", 9)), "0,0 0,-33 0,-66");
		eq("centred last line", layout(3, group("Align", Align.CENTER)), "0,0 33,0 16,-33");

		List<Buff> l = Arrays.asList(buff("b", 5000), buff("a", -1), buff("c", 1000));
		eq("soonest first", names(Sorter.arrange(l, group("Sort", SortMode.ENDING_FIRST))), "cba");
		eq("soonest last", names(Sorter.arrange(l, group("Sort", SortMode.ENDING_LAST))), "abc");
		eq("name", names(Sorter.arrange(l, group("Sort", SortMode.NAME))), "abc");
		eq("list", names(Sorter.arrange(l, group("Sort", SortMode.LIST, "Buffs", "c, a"))), "cab");
		eq("limit", names(Sorter.arrange(l, group("Max", 2))), "ba");
		eq("reverse", names(Sorter.arrange(l, group("Reverse", true))), "cab");

		Map<String, Object> s = new HashMap<>();
		s.put("g2Enabled", true);
		s.put("g2Buffs", "Boosts*");
		s.put("g3Enabled", true);
		s.put("g3Buffs", "BoostsPlugin_Special");
		s.put("g4Buffs", "off");
		BetterBuffsConfig c = config(s);
		GroupSettings[] gs = new GroupSettings[4];
		for (int i = 0; i < 4; i++)
		{
			gs[i] = GroupConfig.read(c, i + 1);
		}
		eq("wildcard group", Sorter.groupOf("BoostsPlugin_StatChangeIndicator", gs), 2);
		eq("name beats wildcard", Sorter.groupOf("BoostsPlugin_Special", gs), 3);
		eq("a group that's off", Sorter.groupOf("off", gs), 1);
		eq("everything else", Sorter.groupOf("OVERLOAD", gs), 1);

		Map<String, Object> ps = new HashMap<>();
		ps.put("g2Enabled", true);
		ps.put("g2Buffs", "BoostsPlugin_StatChangeIndicator, SMELLING_SALTS, OVERLOAD, OVERLOAD_RAID, BLIGHTED_OVERLOAD,");
		ps.put("g3Enabled", true);
		ps.put("g3Buffs", "divine_*, SMELING_SALTS, nope*");
		ps.put("g4Buffs", "STAMINA, OOPS");
		BetterBuffsConfig pc = config(ps);
		GroupSettings[] pg = new GroupSettings[4];
		for (int i = 0; i < 4; i++)
		{
			pg[i] = GroupConfig.read(pc, i + 1);
		}
		List<List<KnownBuff>> pick = Preview.pick(pg, Arrays.asList("VENGEANCE", "DIVINE_MAGIC"));
		eq("preview: usual ones", known(pick.get(0)), "Boost Strength,Boost Ranged,PrayerPlugin_PrayerCounter,STAMINA,ANTIVENOM");
		eq("preview: listed", known(pick.get(1)), "BoostsPlugin_StatChangeIndicator,OVERLOAD,OVERLOAD_RAID,SMELLING_SALTS,BLIGHTED_OVERLOAD");
		eq("preview: wildcard", known(pick.get(2)), "DIVINE_SUPER_ATTACK,DIVINE_SUPER_STRENGTH,DIVINE_SUPER_DEFENCE,"
			+ "DIVINE_SUPER_COMBAT,DIVINE_RANGING,DIVINE_BASTION,DIVINE_BATTLEMAGE,?SMELING_SALTS,?nope*");
		eq("preview: group off", known(pick.get(3)), "");

		pg[0].rest = false;
		eq("only listed: not listed", Sorter.shows("STAMINA", pg), false);
		eq("only listed: listed", Sorter.shows("SMELLING_SALTS", pg), true);
		eq("only listed: preview", known(Preview.pick(pg, Arrays.asList()).get(0)), "");
		pg[0].rest = true;
		eq("the rest", Sorter.shows("STAMINA", pg), true);

		eq("clock", Times.parse("1:05"), 65000L);
		eq("hours", Times.parse("1:02:03"), 3723000L);
		eq("a stat isn't a time", Times.parse("118"), -1L);
		eq("null", Times.parse(null), -1L);
		eq("short", Times.format(65000, TimeFormat.SHORT, false, ""), "1m");
		eq("tenths", Times.format(9450, TimeFormat.SECONDS, true, ""), "9.4");

		eq("tooltip", BetterBuffsPlugin.tooltip("Ranged boost", "X", false), "Ranged boost");
		eq("no tooltip", BetterBuffsPlugin.tooltip(null, "X", false), "");
		eq("tooltip with name", BetterBuffsPlugin.tooltip("Ranged boost", "X", true), "Ranged boost</br><col=808080>X</col>");
		eq("name only", BetterBuffsPlugin.tooltip("", "X", true), "<col=808080>X</col>");

		eq("prayer size", iconHeight("PrayerPlugin_PrayerCounter", 30, 30), 27);
		eq("stat size", iconHeight("Boost Strength", 30, 30), 18);
		eq("next change size", iconHeight("BoostsPlugin_StatChangeIndicator", 30, 30), 18);
		eq("potion size", iconHeight("STAMINA", 36, 32), 21);
		eq("other size", iconHeight("VENGEANCE", 30, 30), 12);

		draw(a[0]);
		System.out.println(bad == 0 ? "all checks passed" : bad + " failed");
		System.exit(bad == 0 ? 0 : 1);
	}

	static Look look(Object... kv) throws Exception
	{
		Map<String, Object> s = new HashMap<>();
		for (int i = 0; i < kv.length; i += 2)
		{
			s.put((String) kv[i], kv[i + 1]);
		}
		BetterBuffsConfig c = config(s);
		Look k = new Look();
		for (Field f : Look.class.getDeclaredFields())
		{
			Object v = BetterBuffsConfig.class.getMethod(f.getName()).invoke(c);
			f.set(k, v instanceof net.runelite.client.config.FontType ? ((net.runelite.client.config.FontType) v).getFont() : v);
		}
		return k;
	}

	/** How tall an icon that fills its picture ends up in a box of 31 with a different size for each kind. */
	static int iconHeight(String name, int w, int h) throws Exception
	{
		Buff b = buff(name, -1);
		b.text = "";
		b.image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = b.image.createGraphics();
		g.setColor(Color.RED);
		g.fillRect(0, 0, w, h);
		BufferedImage out = new BufferedImage(31, 31, BufferedImage.TYPE_INT_ARGB);
		new Painter().paint(out.createGraphics(), 0, 0, 31, b, look("prayerIconScale", 90, "statIconScale", 60, "iconScale", 80, "otherIconScale", 40), 0);
		int n = 0;
		for (int y = 0; y < 31; y++)
		{
			n += new Color(out.getRGB(15, y)).getRed() > 200 ? 1 : 0;
		}
		return n;
	}

	static void draw(String file) throws Exception
	{
		int w = 1000, h = 330, z = 2;
		BufferedImage im = new BufferedImage(w * z, h * z, BufferedImage.TYPE_INT_RGB);
		BufferedImage small = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = small.createGraphics();
		g.setColor(new Color(0x4B3A66));
		g.fillRect(0, 0, w, h);
		Object[][] t = {
			{"default", group(), look()},
			{"one column up", group("Grow", Direction.UP, "PerLine", 9), look("progress", Progress.BAR_BOTTOM, "progressColor", new Color(0xAAFFFF))},
			{"row, centred", group("PerLine", 4, "Align", Align.CENTER), look("progress", Progress.BORDER, "progressColor", new Color(0xAAFFFF), "borderWidth", 2, "radius", 6)},
			{"grow left", group("Grow", Direction.LEFT, "PerLine", 3), look("textPlace", TextPlace.CENTER, "iconOpacity", 50, "radius", 16)},
			{"size 48", group("Size", 48), look("font", net.runelite.client.config.FontType.BOLD, "timeFormat", TimeFormat.SHORT, "warnBackground", true)},
			{"size 20, plain", group("Size", 20, "PerLine", 5), look("borderWidth", 0, "radius", 0, "background", new Color(0, true), "outline", false)},
		};
		Painter p = new Painter();
		for (int i = 0; i < t.length; i++)
		{
			GroupSettings s = (GroupSettings) t[i][1];
			int x = 40 + i * 165 + (s.grow == Direction.LEFT ? 80 : 0);
			g.setColor(Color.WHITE);
			g.setFont(((Look) look()).font);
			g.drawString((String) t[i][0], 40 + i * 165, 20);
			// 13 s on the clock: some samples are inside the last ten seconds
			List<Buff> b = Sorter.arrange(BetterBuffsPlugin.Samples.make(13_000), s);
			for (int j = 0; j < b.size(); j++)
			{
				Point at = Layout.place(j, b.size(), s);
				p.paint(g, x + at.x, 260 + at.y, s.size, b.get(j), (Look) t[i][2], 0);
			}
			g.setColor(new Color(0xAAFFFF));
			g.drawLine(x, 262 + s.size, x + s.size, 262 + s.size);
		}
		im.createGraphics().drawImage(small, 0, 0, w * z, h * z, null);
		ImageIO.write(im, "png", new File(file));
	}
}
