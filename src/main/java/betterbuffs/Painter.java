package betterbuffs;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.WeakHashMap;

/** Draws one box. Knows nothing about the game, so it can be tested on its own. */
class Painter
{
	private static final class Scaled
	{
		int size;
		BufferedImage image;
	}

	private final Map<BufferedImage, Scaled> scaled = new WeakHashMap<>();

	void paint(Graphics2D g0, int x, int y, int size, Buff b, Look k, long now)
	{
		Graphics2D g = (Graphics2D) g0.create();
		try
		{
			g.translate(x, y);
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			boolean warn = b.timed() && k.warnSeconds > 0 && b.left <= k.warnSeconds * 1000L;
			// 1 at the peak of a flash, 0 in between
			double pulse = warn && k.flash ? (1 + Math.cos(2 * Math.PI * (now % k.flashMillis) / k.flashMillis)) / 2 : 1;

			Shape box = new RoundRectangle2D.Double(0, 0, size, size, k.radius * 2, k.radius * 2);
			g.setColor(k.background);
			g.fill(box);
			if (warn && k.warnBackground)
			{
				g.setColor(alpha(k.warnColor, (int) (110 * pulse)));
				g.fill(box);
			}

			drawIcon(g, b, size, k);

			double done = b.timed() && b.total > 0 ? Math.max(0, Math.min(1, (double) b.left / b.total)) : -1;
			if (done >= 0)
			{
				drawProgress(g, box, size, k, k.progressFills ? 1 - done : done);
			}

			if (k.borderWidth > 0)
			{
				double in = k.borderWidth / 2.0;
				Shape line = new RoundRectangle2D.Double(in, in, size - k.borderWidth, size - k.borderWidth, k.radius * 2, k.radius * 2);
				g.setStroke(new BasicStroke(k.borderWidth));
				g.setColor(warn && k.warnBorder ? mix(k.border, k.warnColor, pulse) : k.border);
				g.draw(line);
				if (done >= 0 && k.progress == Progress.BORDER)
				{
					g.setColor(k.progressColor);
					g.draw(clipPath(line, k.progressFills ? 1 - done : done));
				}
			}

			drawText(g, b, size, k, warn && k.warnText ? k.warnColor : k.ownTextColor || b.textColor == null ? k.textColor : b.textColor);
		}
		finally
		{
			g.dispose();
		}
	}

	private void drawIcon(Graphics2D g, Buff b, int size, Look k)
	{
		if (b.image == null)
		{
			return;
		}
		int want = Math.max(1, size * iconScale(b, k) / 100);
		Scaled s = scaled.get(b.image);
		if (s == null || s.size != want)
		{
			s = new Scaled();
			s.size = want;
			s.image = scale(b.image, want);
			scaled.put(b.image, s);
		}
		Composite old = g.getComposite();
		if (k.iconOpacity < 100)
		{
			g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, k.iconOpacity / 100f));
		}
		g.drawImage(s.image, (size - s.image.getWidth()) / 2, (size - s.image.getHeight()) / 2, null);
		g.setComposite(old);
	}

	/** For an image that has changed since it was last drawn. */
	void forget(BufferedImage im)
	{
		scaled.remove(im);
	}

	private static int iconScale(Buff b, Look k)
	{
		if (b.name.equals(KnownBuff.PRAYER))
		{
			return k.prayerIconScale;
		}
		if (b.name.equals(KnownBuff.NEXT_CHANGE) || b.name.startsWith(KnownBuff.BOOST))
		{
			return k.statIconScale;
		}
		// The game draws every item on a picture of this size
		boolean item = b.image.getWidth() == 36 && b.image.getHeight() == 32;
		return item ? k.iconScale : k.otherIconScale;
	}

	/** Fits the icon in want x want. Enlarges in whole pixels first and smooths only the rest, so pixel art stays crisp. */
	static BufferedImage scale(BufferedImage in, int want)
	{
		double f = Math.min((double) want / in.getWidth(), (double) want / in.getHeight());
		if (f > 1)
		{
			int whole = (int) Math.ceil(f);
			in = resize(in, in.getWidth() * whole, in.getHeight() * whole, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
			f /= whole;
		}
		return resize(in, Math.max(1, (int) Math.round(in.getWidth() * f)), Math.max(1, (int) Math.round(in.getHeight() * f)),
			RenderingHints.VALUE_INTERPOLATION_BILINEAR);
	}

	private static BufferedImage resize(BufferedImage in, int w, int h, Object how)
	{
		BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = out.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, how);
		g.drawImage(in, 0, 0, w, h, null);
		g.dispose();
		return out;
	}

	private void drawProgress(Graphics2D g, Shape box, int size, Look k, double part)
	{
		int thick = Math.max(2, size / 12);
		int in = k.borderWidth;
		int span = size - 2 * in;
		g.setColor(k.progressColor);
		switch (k.progress)
		{
			case SWEEP:
				// A shade that grows clockwise over the used-up part, as cooldowns do in other games
				Shape old = g.getClip();
				g.clip(box);
				g.fill(new Arc2D.Double(-size, -size, size * 3, size * 3, 90, -360 * (1 - part), Arc2D.PIE));
				g.setClip(old);
				break;
			case BAR_BOTTOM:
				g.fillRect(in, size - in - thick, (int) Math.round(span * part), thick);
				break;
			case BAR_LEFT:
				int h = (int) Math.round(span * part);
				g.fillRect(in, size - in - h, thick, h);
				break;
			default:
		}
	}

	/** The first part (0 to 1) of an outline, starting where the shape does. */
	private static Shape clipPath(Shape s, double part)
	{
		double total = 0;
		double[] c = new double[6];
		double px = 0;
		double py = 0;
		for (PathIterator it = s.getPathIterator(null, .2); !it.isDone(); it.next())
		{
			int t = it.currentSegment(c);
			if (t == PathIterator.SEG_LINETO)
			{
				total += Math.hypot(c[0] - px, c[1] - py);
			}
			if (t != PathIterator.SEG_CLOSE)
			{
				px = c[0];
				py = c[1];
			}
		}
		double left = total * part;
		Path2D out = new Path2D.Double();
		for (PathIterator it = s.getPathIterator(null, .2); !it.isDone(); it.next())
		{
			int t = it.currentSegment(c);
			if (t == PathIterator.SEG_MOVETO)
			{
				out.moveTo(c[0], c[1]);
			}
			else if (t == PathIterator.SEG_LINETO)
			{
				double d = Math.hypot(c[0] - px, c[1] - py);
				if (d >= left)
				{
					if (d > 0)
					{
						out.lineTo(px + (c[0] - px) * left / d, py + (c[1] - py) * left / d);
					}
					return out;
				}
				out.lineTo(c[0], c[1]);
				left -= d;
			}
			else
			{
				continue;
			}
			px = c[0];
			py = c[1];
		}
		return out;
	}

	private void drawText(Graphics2D g, Buff b, int size, Look k, Color color)
	{
		String text = b.timed() ? Times.format(b.left, k.timeFormat, k.tenths, b.text) : b.text;
		if (text == null || text.isEmpty() || k.textPlace == TextPlace.HIDDEN)
		{
			return;
		}
		// RuneScape's fonts are bitmaps: smoothing would blur them
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
		g.setFont(k.font);
		FontMetrics fm = g.getFontMetrics();
		int w = fm.stringWidth(text);
		int pad = k.borderWidth + 1;
		String place = k.textPlace.name();
		int x = place.endsWith("LEFT") ? pad : place.endsWith("RIGHT") ? size - pad - w : (size - w) / 2;
		int y = place.startsWith("TOP") ? pad + fm.getAscent()
			: place.startsWith("BOTTOM") ? size - pad
			: (size - fm.getHeight()) / 2 + fm.getAscent();
		g.setColor(Color.BLACK);
		if (k.outline)
		{
			for (int dx = -1; dx <= 1; dx++)
			{
				for (int dy = -1; dy <= 1; dy++)
				{
					if (dx != 0 || dy != 0)
					{
						g.drawString(text, x + dx, y + dy);
					}
				}
			}
		}
		else
		{
			g.drawString(text, x + 1, y + 1);
		}
		g.setColor(color);
		g.drawString(text, x, y);
	}

	private static Color alpha(Color c, int a)
	{
		return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, a)));
	}

	private static Color mix(Color a, Color b, double t)
	{
		return new Color(
			(int) (a.getRed() + (b.getRed() - a.getRed()) * t),
			(int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
			(int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t),
			(int) (a.getAlpha() + (b.getAlpha() - a.getAlpha()) * t));
	}
}
