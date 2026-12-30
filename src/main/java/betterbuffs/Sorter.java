package betterbuffs;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import net.runelite.client.util.WildcardMatcher;

final class Sorter
{
	private Sorter()
	{
	}

	/** Index of the first pattern that matches, or -1. */
	static int find(List<String> patterns, String name)
	{
		for (int i = 0; i < patterns.size(); i++)
		{
			if (WildcardMatcher.matches(patterns.get(i), name))
			{
				return i;
			}
		}
		return -1;
	}

	/** The group a buff goes in: where it's listed by name, else the first with a matching wildcard, else 1. */
	static int groupOf(String name, GroupSettings[] gs)
	{
		for (GroupSettings g : gs)
		{
			if (g.enabled && g.buffs.stream().anyMatch(name::equalsIgnoreCase))
			{
				return g.number;
			}
		}
		for (GroupSettings g : gs)
		{
			if (g.number != 1 && g.enabled && find(g.buffs, name) >= 0)
			{
				return g.number;
			}
		}
		return 1;
	}

	/** Whether the buff is listed somewhere, or group 1 takes the rest. */
	static boolean shows(String name, GroupSettings[] gs)
	{
		return gs[0].rest || groupOf(name, gs) != 1 || find(gs[0].buffs, name) >= 0;
	}

	/** Sorted, turned around and cut to the group's limit. Equal buffs keep RuneLite's order. */
	static List<Buff> arrange(List<Buff> in, GroupSettings g)
	{
		List<Buff> out = new ArrayList<>(in);
		Comparator<Buff> by = null;
		switch (g.sort)
		{
			case LIST:
				by = Comparator.comparingInt(b ->
				{
					int i = find(g.buffs, b.name);
					return i < 0 ? Integer.MAX_VALUE : i;
				});
				break;
			case ENDING_FIRST:
				// Buffs without a time never end, so they count as the longest
				by = Comparator.comparingLong(b -> b.timed() ? b.left / 1000 : Long.MAX_VALUE);
				break;
			case ENDING_LAST:
				by = Comparator.comparingLong(b -> b.timed() ? -(b.left / 1000) : Long.MIN_VALUE);
				break;
			case NAME:
				by = Comparator.comparing(b -> b.name, String.CASE_INSENSITIVE_ORDER);
				break;
			default:
		}
		if (by != null)
		{
			out.sort(by);
		}
		if (g.reverse)
		{
			Collections.reverse(out);
		}
		return g.max > 0 && out.size() > g.max ? new ArrayList<>(out.subList(0, g.max)) : out;
	}
}
