package betterbuffs;

public enum SortMode
{
	RUNELITE("RuneLite's order"),
	LIST("Order of the buff list"),
	ENDING_FIRST("Ending soonest first"),
	ENDING_LAST("Ending soonest last"),
	NAME("Name");

	private final String label;

	SortMode(String label)
	{
		this.label = label;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
