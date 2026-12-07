package com.tobnewestprio;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class TobNewestPrioPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(TobNewestPrioPlugin.class);
		RuneLite.main(args);
	}
}
