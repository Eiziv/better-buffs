package betterbuffs;

import java.awt.Color;
import java.awt.Font;

/** Appearance and warnings, shared by all groups. Read once per config change. */
class Look
{
	Color background;
	Color border;
	int borderWidth;
	int radius;
	/** One size per kind of icon, since some pictures have empty space around them and others don't. */
	int prayerIconScale;
	int statIconScale;
	/** Potions and other items. */
	int iconScale;
	int otherIconScale;
	int iconOpacity;
	Font font;
	TextPlace textPlace;
	boolean outline;
	boolean ownTextColor;
	Color textColor;
	TimeFormat timeFormat;
	boolean tenths;
	Progress progress;
	Color progressColor;
	boolean progressFills;
	int warnSeconds;
	boolean warnText;
	boolean warnBorder;
	Color warnColor;
	boolean warnBackground;
	boolean flash;
	int flashMillis;
}
