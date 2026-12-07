package com.tobnewestprio;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(TobNewestPrioConfig.GROUP)
public interface TobNewestPrioConfig extends Config
{
	String GROUP = "tobnewestprio";

	@ConfigItem(
		keyName = "maidenCrabs",
		name = "Maiden: crabs",
		description = "In the Maiden room, left-click attacks the most recently spawned Nylocas Matomenos in a stack",
		position = 1
	)
	default boolean maidenCrabs()
	{
		return true;
	}

	@ConfigItem(
		keyName = "nyloRoom",
		name = "Nylocas: nylos",
		description = "In the Nylocas room, left-click attacks the most recently spawned nylo in a stack",
		position = 2
	)
	default boolean nyloRoom()
	{
		return true;
	}
}
