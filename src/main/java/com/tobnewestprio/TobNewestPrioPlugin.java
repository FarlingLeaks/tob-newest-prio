package com.tobnewestprio;

import com.google.common.collect.ImmutableSet;
import com.google.inject.Provides;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.NpcSpawned;
import net.runelite.api.events.PostMenuSort;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.util.Text;

@PluginDescriptor(
	name = "ToB Newest Prio",
	description = "Left-click attacks the most recently spawned Maiden crab or nylo in a stack",
	tags = {"tob", "theatre", "maiden", "crab", "nylo", "nylocas", "stack", "target", "menu"}
)
public class TobNewestPrioPlugin extends Plugin
{
	private static final String MAIDEN_CRAB = "nylocas matomenos";
	private static final int MAIDEN_REGION = 12613;
	private static final int NYLOCAS_REGION = 13122;

	private static final Set<String> NYLOS = ImmutableSet.of("nylocas ischyros", "nylocas toxobolos", "nylocas hagios");

	@Inject
	private Client client;

	@Inject
	private TobNewestPrioConfig config;

	/**
	 * Spawn order of tracked NPCs, keyed by NPC index. Higher is newer.
	 */
	private final Map<Integer, Long> spawnOrder = new HashMap<>();
	private long spawnCounter;

	/**
	 * Region the player is in (instance template region), updated every game tick.
	 */
	private int currentRegion = -1;

	@Override
	protected void startUp()
	{
		spawnOrder.clear();
		spawnCounter = 0;
	}

	@Override
	protected void shutDown()
	{
		spawnOrder.clear();
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGIN_SCREEN || event.getGameState() == GameState.HOPPING)
		{
			spawnOrder.clear();
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		final Player player = client.getLocalPlayer();
		currentRegion = player == null ? -1
			: WorldPoint.fromLocalInstance(client, player.getLocalLocation()).getRegionID();
	}

	@Subscribe
	public void onNpcSpawned(NpcSpawned event)
	{
		final NPC npc = event.getNpc();
		if (isTrackedName(name(npc)))
		{
			spawnOrder.put(npc.getIndex(), ++spawnCounter);
		}
	}

	@Subscribe
	public void onNpcDespawned(NpcDespawned event)
	{
		spawnOrder.remove(event.getNpc().getIndex());
	}

	// Runs after other menu swappers (e.g. the Nyloer role swapper at priority -2), so the style they put
	// on top is kept and only the newest NPC of that style is picked.
	@Subscribe(priority = -10)
	public void onPostMenuSort(PostMenuSort event)
	{
		if (client.isMenuOpen() || spawnOrder.isEmpty())
		{
			return;
		}

		final MenuEntry[] entries = client.getMenu().getMenuEntries();
		if (entries.length < 2)
		{
			return;
		}

		final int topIndex = entries.length - 1;
		final MenuEntry top = entries[topIndex];
		final NPC topNpc = top.getNpc();
		if (!isAttack(top) || topNpc == null || !isEnabled(name(topNpc)) || !spawnOrder.containsKey(topNpc.getIndex()))
		{
			return;
		}

		final String topName = name(topNpc);
		int bestIndex = topIndex;
		long bestOrder = spawnOrder.get(topNpc.getIndex());

		for (int i = 0; i < topIndex; i++)
		{
			final MenuEntry entry = entries[i];
			final NPC npc = entry.getNpc();
			if (npc == null || entry.getType() != top.getType() || !entry.getOption().equals(top.getOption()))
			{
				continue;
			}

			final Long order = spawnOrder.get(npc.getIndex());
			if (order == null || order <= bestOrder)
			{
				continue;
			}

			final String npcName = name(npc);
			if (!isEnabled(npcName))
			{
				continue;
			}

			if (NYLOS.contains(topName) && !npcName.equals(topName))
			{
				continue;
			}

			bestIndex = i;
			bestOrder = order;
		}

		if (bestIndex == topIndex)
		{
			return;
		}

		// Move the newest entry to the top of the menu so it becomes the left-click option
		final MenuEntry best = entries[bestIndex];
		System.arraycopy(entries, bestIndex + 1, entries, bestIndex, topIndex - bestIndex);
		entries[topIndex] = best;
		client.getMenu().setMenuEntries(entries);
	}

	private static boolean isAttack(MenuEntry entry)
	{
		final MenuAction type = entry.getType();
		if (type == MenuAction.WIDGET_TARGET_ON_NPC)
		{
			return true;
		}

		switch (type)
		{
			case NPC_FIRST_OPTION:
			case NPC_SECOND_OPTION:
			case NPC_THIRD_OPTION:
			case NPC_FOURTH_OPTION:
			case NPC_FIFTH_OPTION:
				return "Attack".equalsIgnoreCase(Text.removeTags(entry.getOption()));
			default:
				return false;
		}
	}

	private boolean isTrackedName(String name)
	{
		return MAIDEN_CRAB.equals(name) || NYLOS.contains(name);
	}

	private boolean isEnabled(String name)
	{
		final boolean crab = MAIDEN_CRAB.equals(name);
		final boolean nylo = NYLOS.contains(name);
		switch (currentRegion)
		{
			case MAIDEN_REGION:
				return crab && config.maidenCrabs();
			case NYLOCAS_REGION:
				return nylo && config.nyloRoom();
			default:
				return false;
		}
	}

	private static String name(NPC npc)
	{
		final String n = npc.getName();
		return n == null ? "" : Text.removeTags(n).toLowerCase();
	}

	@Provides
	TobNewestPrioConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(TobNewestPrioConfig.class);
	}
}
