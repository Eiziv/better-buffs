package betterbuffs;

import java.awt.Point;

/** Places boxes outward from the anchor box, which is always at 0,0. */
final class Layout
{
	private Layout()
	{
	}

	/** Position of box i of n, relative to the anchor box. */
	static Point place(int i, int n, GroupSettings g)
	{
		int per = Math.max(1, g.perLine);
		Direction wrap = g.wrap.sameAxis(g.grow) ? (g.grow.dx == 0 ? Direction.RIGHT : Direction.UP) : g.wrap;
		int line = i / per;
		int slot = i % per;
		int inLine = Math.min(per, n - line * per);
		int stepX = g.size + g.gapX;
		int stepY = g.size + g.gapY;
		int step = g.grow.dx == 0 ? stepY : stepX;

		// With one incomplete line only, centre on the anchor box instead of on an invisible full line.
		int full = n < per ? 1 : per;
		int shift = 0;
		if (g.align == Align.CENTER)
		{
			shift = (full - inLine) * step / 2;
		}
		else if (g.align == Align.END)
		{
			shift = (full - inLine) * step;
		}

		int along = slot * step + shift;
		return new Point(
			g.grow.dx * along + wrap.dx * line * stepX,
			g.grow.dy * along + wrap.dy * line * stepY);
	}
}
