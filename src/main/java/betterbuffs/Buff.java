package betterbuffs;

import java.awt.Color;
import java.awt.image.BufferedImage;

/** What one box shows this frame. */
class Buff
{
	String name;
	String text;
	Color textColor;
	BufferedImage image;
	/** Milliseconds left, or -1 if the buff has no time. */
	long left = -1;
	/** Milliseconds in total, or -1 if not known. */
	long total = -1;
	Object source;

	boolean timed()
	{
		return left >= 0;
	}
}
