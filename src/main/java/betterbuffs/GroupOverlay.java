package betterbuffs;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import net.runelite.api.MenuAction;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * One group. RuneLite places an overlay by its top left corner, so a group that
 * reported its full size could only grow down and right. This one always reports
 * a single box, the anchor, and draws the others outward from it.
 */
class GroupOverlay extends Overlay
{
	private final BetterBuffsPlugin plugin;
	private final int number;
	private volatile List<Rectangle> areas = new ArrayList<>();
	private volatile List<Buff> shown = new ArrayList<>();

	GroupOverlay(BetterBuffsPlugin plugin, int number)
	{
		super(plugin);
		this.plugin = plugin;
		this.number = number;
		setPosition(OverlayPosition.TOP_LEFT);
		setPriority(PRIORITY_LOW);
		setSnappable(false);
		addMenuEntry(MenuAction.RUNELITE_OVERLAY_CONFIG, "Configure", "Better Buffs");
	}

	@Override
	public String getName()
	{
		return "BetterBuffsGroup" + number;
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		GroupSettings s = plugin.group(number);
		if (!s.enabled)
		{
			areas = new ArrayList<>();
			shown = new ArrayList<>();
			return null;
		}
		List<Buff> buffs = plugin.buffs(number);
		List<Rectangle> at = new ArrayList<>(buffs.size());
		long now = System.currentTimeMillis();
		for (int i = 0; i < buffs.size(); i++)
		{
			Point p = Layout.place(i, buffs.size(), s);
			plugin.painter.paint(g, p.x, p.y, s.size, buffs.get(i), plugin.look(), now);
			at.add(new Rectangle(getBounds().x + p.x, getBounds().y + p.y, s.size, s.size));
		}
		areas = at;
		shown = buffs;
		return new Dimension(s.size, s.size);
	}

	/** The buff drawn at this point of the canvas, or null. */
	Buff at(int x, int y)
	{
		List<Rectangle> a = areas;
		List<Buff> b = shown;
		for (int i = Math.min(a.size(), b.size()) - 1; i >= 0; i--)
		{
			if (a.get(i).contains(x, y))
			{
				return b.get(i);
			}
		}
		return null;
	}
}
