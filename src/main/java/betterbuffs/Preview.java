package betterbuffs;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Decides what the preview shows, with the same rules real buffs go by. */
final class Preview
{
	/** Group 1 gets every buff there is, so it only shows a few. */
	private static final List<String> USUAL = Arrays.asList(
		"Boost Strength", "Boost Ranged", KnownBuff.NEXT_CHANGE, KnownBuff.PRAYER, "STAMINA", "ANTIVENOM", "VENGEANCE");

	private Preview()
	{
	}

	/** The buffs of each group. An empty list means the group lists nothing. */
	static List<List<KnownBuff>> pick(GroupSettings[] gs, List<String> hidden)
	{
		List<List<KnownBuff>> out = new ArrayList<>();
		for (GroupSettings g : gs)
		{
			List<KnownBuff> in = new ArrayList<>();
			for (KnownBuff b : KnownBuff.ALL)
			{
				if (Sorter.find(hidden, b.name) < 0 && Sorter.groupOf(b.name, gs) == g.number
					&& (g.number != 1 || g.rest && USUAL.contains(b.name) || Sorter.find(g.buffs, b.name) >= 0))
				{
					in.add(b);
				}
			}
			for (String s : g.buffs)
			{
				if (g.enabled && KnownBuff.ALL.stream().noneMatch(b -> Sorter.find(Arrays.asList(s), b.name) >= 0)
					&& Sorter.find(hidden, s) < 0 && Sorter.groupOf(s, gs) == g.number)
				{
					in.add(KnownBuff.unknown(s));
				}
			}
			out.add(in);
		}
		return out;
	}
}
