package com.bosshighscore;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import java.util.Arrays;
import java.util.Collections;
import net.runelite.api.Client;
import net.runelite.api.Friend;
import net.runelite.api.FriendContainer;
import org.junit.Before;
import org.junit.Test;

public class NameChangesTest
{
	private final Client client = mock(Client.class);
	private final PlayerStore store = new FakeConfig().newStore();

	@Before
	public void bobWasCalledAlice()
	{
		Friend bob = mock(Friend.class);
		when(bob.getName()).thenReturn("Bob");
		when(bob.getPrevName()).thenReturn("Alice");
		FriendContainer friends = mock(FriendContainer.class);
		when(friends.getMembers()).thenReturn(new Friend[]{bob});
		when(client.getFriendContainer()).thenReturn(friends);
		when(client.getAccountHash()).thenReturn(-1L);
	}

	@Test
	public void friendsSavedKillsMoveToTheirNewName()
	{
		store.put(player("Alice", 1_000));

		new NameChanges(client, store).carryOver(Collections.singletonList("Bob"));

		assertNotNull(store.get("Bob"));
		assertNull(store.get("Alice"));
	}

	@Test
	public void oldNameTakenByAnotherFriendStaysTheirs()
	{
		store.put(player("Alice", 30_000));
		store.put(player("Bob", 1_000));

		new NameChanges(client, store).carryOver(Arrays.asList("Bob", "Alice"));

		assertEquals("Alice", store.get("Alice").getName());
		assertEquals(1_000, store.gains().get("bob").getLatest().kills("Kraken"));
	}

	private static PlayerTotals player(String name, int krakenKills)
	{
		return new PlayerTotals(name, Collections.singletonList(new BossKills("Kraken", krakenKills)),
			System.currentTimeMillis());
	}
}
