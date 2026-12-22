package com.bosshighscore;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.Test;

public class PlayerStoreTest
{
	private static final Set<BossCategory> ALL = EnumSet.allOf(BossCategory.class);

	private final FakeConfig config = new FakeConfig();
	private final PlayerStore store = config.newStore();

	@Test
	public void everythingSavedIsBackAfterARestart()
	{
		store.setSelf(42, "Furor Ferri");
		store.setFriends(Arrays.asList("Furor Ferri", "Jern Henrik"));
		store.put(player("Jern Henrik", 23434, System.currentTimeMillis()));
		store.addToHistory("Jern Henrik");

		PlayerStore restarted = config.newStore();

		assertEquals("Furor Ferri", restarted.self());
		assertEquals(Arrays.asList("Furor Ferri", "Jern Henrik"), restarted.friendNames());
		assertEquals(Collections.singletonList("Jern Henrik"), names(restarted.history()));
		assertEquals(store.gains(), restarted.gains());

		// The account's old name is still known, so its next name change carries over
		restarted.put(player("Furor Ferri", 5, System.currentTimeMillis()));
		restarted.setSelf(42, "New Name");
		assertEquals("New Name", restarted.get("New Name").getName());
	}

	@Test
	public void ignoresLateLookupsAfterClose()
	{
		store.close();
		store.put(player("6hit", 2972, System.currentTimeMillis()));
		store.addToHistory("6hit");

		assertTrue(config.changedKeys.isEmpty());
	}

	@Test
	public void oldNameLookedUpAfterTheNewOneIsSomeoneElse()
	{
		store.put(player("Bob", 1_000, 1_000));
		store.put(player("Alice", 30_000, 2_000));

		assertFalse(store.rename("Alice", "Bob"));
		assertEquals(30_000, store.get("Alice").totalKills(ALL));
		assertEquals(1_000, store.gains().get("bob").getLatest().total(ALL));
	}

	@Test
	public void renameMovesKillsGainsHistoryAndFriends()
	{
		store.put(player("tjeerocka", 2926, 1_000));
		store.addToHistory("tjeerocka");
		store.setFriends(Arrays.asList("tjeerocka", "Jern Henrik"));

		assertTrue(store.rename("tjeerocka", "6hit"));

		assertNull(store.get("tjeerocka"));
		assertEquals("6hit", store.get("6hit").getName());
		assertNotNull(store.gains().get("6hit"));
		assertEquals(Collections.singletonList("6hit"), names(store.history()));
		assertEquals(Arrays.asList("6hit", "Jern Henrik"), store.friendNames());
	}

	@Test
	public void renameKeepsOldGainsWhenTheNewNameWasAlreadyLookedUp()
	{
		store.put(player("tjeerocka", 2926, 1_000));
		store.put(player("6hit", 2972, 2_000));

		store.rename("tjeerocka", "6hit");

		PlayerGains gains = store.gains().get("6hit");
		assertEquals(2926, gains.getBaselines().get(GainPeriod.YEAR).total(ALL));
		assertEquals(2972, gains.getLatest().total(ALL));
		assertEquals(2972, store.get("6hit").totalKills(ALL));
	}

	@Test
	public void renameWithNothingSavedChangesNothing()
	{
		store.put(player("6hit", 2972, 2_000));

		assertFalse(store.rename("tjeerocka", "6hit"));
		assertEquals(2972, store.get("6hit").totalKills(ALL));
	}

	@Test
	public void sameAccountWithANewNameCarriesOver()
	{
		store.put(player("tjeerocka", 2926, 1_000));
		store.setSelf(42, "tjeerocka");

		store.setSelf(42, "6hit");

		assertEquals("6hit", store.self());
		assertEquals("6hit", store.get("6hit").getName());
	}

	@Test
	public void otherAccountDoesNotCarryOver()
	{
		store.put(player("tjeerocka", 2926, 1_000));
		store.setSelf(42, "tjeerocka");

		store.setSelf(7, "My Alt");

		assertNotNull(store.get("tjeerocka"));
		assertNull(store.get("My Alt"));
	}

	private static PlayerTotals player(String name, int krakenKills, long updatedMillis)
	{
		return new PlayerTotals(name, Collections.singletonList(new BossKills("Kraken", krakenKills)), updatedMillis);
	}

	private static List<String> names(List<PlayerTotals> players)
	{
		return players.stream().map(PlayerTotals::getName).collect(Collectors.toList());
	}
}
