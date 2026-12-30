package betterbuffs;

import java.util.List;

/** One group's settings, read once per config change. */
class GroupSettings
{
	int number;
	boolean enabled;
	/** Only for group 1: also show every buff that no group lists. */
	boolean rest;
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
