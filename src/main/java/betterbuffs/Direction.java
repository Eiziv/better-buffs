package betterbuffs;

public enum Direction
{
	UP(0, -1), DOWN(0, 1), LEFT(-1, 0), RIGHT(1, 0);

	final int dx, dy;

	Direction(int dx, int dy)
	{
		this.dx = dx;
		this.dy = dy;
	}

	boolean sameAxis(Direction o)
	{
		return (dx == 0) == (o.dx == 0);
	}
}
