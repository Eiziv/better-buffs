package betterbuffs;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

/** Starts RuneLite with the plugin: ./gradlew run */
public class BetterBuffsPluginTest
{
	@SuppressWarnings("unchecked")
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(BetterBuffsPlugin.class);
		RuneLite.main(args);
	}
}
