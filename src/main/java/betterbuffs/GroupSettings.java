package betterbuffs;

import java.util.List;

/** One group's settings, read once per config change. */
class GroupSettings
{
	int number;
	boolean enabled;
	List<String> buffs;
	int size;
	Direction grow;
	Direction wrap;
	int perLine;
	int gapX;
	int gapY;
	Align align;
	SortMode sort;
	boolean reverse;
	int max;
}
