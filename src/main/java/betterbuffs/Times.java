package betterbuffs;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Times
{
	private static final Pattern CLOCK = Pattern.compile("(?:(\\d+):)?(\\d+):(\\d\\d)");

	private Times()
	{
	}

	/** Reads "1:05" or "1:02:03" as milliseconds. A bare number may be a charge count, so it isn't a time. */
	static long parse(String text)
	{
		if (text == null)
		{
			return -1;
		}
		Matcher m = CLOCK.matcher(text.trim());
		if (!m.matches())
		{
			return -1;
		}
		long h = m.group(1) == null ? 0 : Long.parseLong(m.group(1));
		return ((h * 60 + Long.parseLong(m.group(2))) * 60 + Long.parseLong(m.group(3))) * 1000;
	}

	static String format(long left, TimeFormat f, boolean tenths, String original)
	{
		if (tenths && left < 10_000 && f != TimeFormat.ORIGINAL)
		{
			return String.format("%d.%d", left / 1000, left % 1000 / 100);
		}
		long s = left / 1000;
		switch (f)
		{
			case CLOCK:
				return s >= 3600
					? String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)
					: String.format("%d:%02d", s / 60, s % 60);
			case SHORT:
				return s >= 3600 ? s / 3600 + "h" : s >= 60 ? s / 60 + "m" : String.valueOf(s);
			case SECONDS:
				return String.valueOf(s);
			default:
				return original;
		}
	}
}
