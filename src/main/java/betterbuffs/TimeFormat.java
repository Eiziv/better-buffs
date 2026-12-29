package betterbuffs;

public enum TimeFormat
{
	ORIGINAL("As RuneLite shows it"),
	CLOCK("1:05"),
	SHORT("1m, then 59"),
	SECONDS("65");

	private final String label;

	TimeFormat(String label)
	{
		this.label = label;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
