package com.bosshighscore;

/** What the panel's buttons and menus ask the plugin to do. */
interface PanelActions
{
	void search(String name);

	void refreshFriends();

	/** Looks one player up again now, even if their saved kills are recent. */
	void refreshPlayer(String name);

	/** Moves what was saved under a player's old name to their current name. */
	void carryOverOldName(String oldName, String newName);

	void removeFromHistory(String name);

	void clearHistory();
}
