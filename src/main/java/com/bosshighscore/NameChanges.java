package com.bosshighscore;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.Friend;
import net.runelite.api.NameableContainer;
import net.runelite.api.Player;
import net.runelite.client.util.Text;

/** Moves saved kills and gains to the new name of anyone who changed names: you (by account) and your friends. */
@Singleton
class NameChanges
{
	private final Client client;
	private final PlayerStore store;

	@Inject
	NameChanges(Client client, PlayerStore store)
	{
		this.client = client;
		this.store = store;
	}

	/**
	 * Runs on the client thread.
	 *
	 * @param currentNames you and your friends as they're called now
	 */
	void carryOver(List<String> currentNames)
	{
		Player localPlayer = client.getLocalPlayer();
		long accountHash = client.getAccountHash();
		if (localPlayer != null && localPlayer.getName() != null && accountHash != -1)
		{
			store.setSelf(accountHash, Text.toJagexName(localPlayer.getName()));
		}

		NameableContainer<Friend> container = client.getFriendContainer();
		if (container == null)
		{
			return;
		}
		Set<String> inUse = currentNames.stream().map(PlayerStore::key).collect(Collectors.toSet());
		for (Friend friend : container.getMembers())
		{
			String previousName = friend.getPrevName();
			// The game keeps reporting an old name, even once another friend has taken it
			if (previousName != null && !previousName.isEmpty()
				&& !inUse.contains(PlayerStore.key(Text.toJagexName(previousName))))
			{
				store.rename(Text.toJagexName(previousName), Text.toJagexName(friend.getName()));
			}
		}
	}
}
