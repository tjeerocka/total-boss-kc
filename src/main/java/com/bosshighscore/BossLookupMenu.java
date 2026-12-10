package com.bosshighscore;

import com.google.common.collect.ImmutableSet;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.client.util.Text;

/** Adds "Boss lookup" to the right-click menu of player names. */
@Singleton
class BossLookupMenu
{
	private static final String LOOKUP_OPTION = "Boss lookup";
	// Options that only show up on player names: chat, friends list, clan/friends chat and players in the world.
	// Not only "Trade with": accounts that can't trade yet (new accounts) don't get that option on other players.
	private static final Set<String> PLAYER_NAME_OPTIONS = ImmutableSet.of("Message", "Add ignore", "Remove friend",
		"Trade with", "Follow", "Report");

	private final Client client;
	private final PlayerSearch search;
	private final BossHighscoreConfig config;

	@Inject
	BossLookupMenu(Client client, PlayerSearch search, BossHighscoreConfig config)
	{
		this.client = client;
		this.search = search;
		this.config = config;
	}

	/** @param openPanel shows the side panel; called on the client thread */
	void onMenuEntryAdded(MenuEntryAdded event, Runnable openPanel)
	{
		if (!config.bossLookupMenu() || !PLAYER_NAME_OPTIONS.contains(Text.removeTags(event.getOption())))
		{
			return;
		}

		String name = MenuTargets.playerName(event.getTarget());
		if (name.isEmpty() || alreadyAdded(event.getTarget()))
		{
			return;
		}

		client.createMenuEntry(belowPlayersOptions(event.getTarget()))
			.setOption(LOOKUP_OPTION)
			.setTarget(event.getTarget())
			.setType(MenuAction.RUNELITE)
			.onClick(entry ->
			{
				openPanel.run();
				search.search(name);
			});
	}

	/** Some menus (chat, friends list) have several of the options above for the same player. */
	private boolean alreadyAdded(String target)
	{
		for (MenuEntry entry : client.getMenuEntries())
		{
			if (LOOKUP_OPTION.equals(entry.getOption()) && target.equals(entry.getTarget()))
			{
				return true;
			}
		}
		return false;
	}

	/**
	 * Where to insert so the option shows as that player's last option (under their Report), not at the very bottom.
	 * Entries are stored bottom first: index 0 is Cancel.
	 */
	private int belowPlayersOptions(String target)
	{
		MenuEntry[] entries = client.getMenuEntries();
		for (int i = 1; i < entries.length; i++)
		{
			if (target.equals(entries[i].getTarget()))
			{
				return i;
			}
		}
		return 1;
	}
}
