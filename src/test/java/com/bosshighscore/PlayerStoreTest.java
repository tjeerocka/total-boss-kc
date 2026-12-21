package com.bosshighscore;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import com.google.gson.Gson;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.runelite.client.config.ConfigManager;
import org.junit.Before;
import org.junit.Test;

public class PlayerStoreTest
{
	private static final Set<BossCategory> ALL = EnumSet.allOf(BossCategory.class);

	private PlayerStore store;

	@Before
	public void setUp()
	{
		store = new PlayerStore(mock(ConfigManager.class), new Gson());
		store.load();
	}

	@Test
	public void batchedLookupsWaitForSaveBatch()
	{
		ConfigManager config = mock(ConfigManager.class);
		PlayerStore batched = new PlayerStore(config, new Gson());
		batched.load();

		batched.putBatched(player("6hit", 2972, 1_000), false);
		batched.putBatched(player("Jern Henrik", 23434, 1_000), false);
		assertEquals(2972, batched.get("6hit").totalKills(ALL));
		verify(config, never()).setConfiguration(anyString(), eq("players"), anyString());

		batched.saveBatch();
		batched.saveBatch();
		verify(config, times(1)).setConfiguration(anyString(), eq("players"), anyString());
		verify(config, times(1)).setConfiguration(anyString(), eq("gains"), anyString());
	}

	@Test
	public void closeSavesWhatIsLeftThenIgnoresLateLookups()
	{
		ConfigManager config = mock(ConfigManager.class);
		PlayerStore closing = new PlayerStore(config, new Gson());
		closing.load();
		closing.putBatched(player("6hit", 2972, 1_000), false);

		closing.close();
		closing.put(player("Jern Henrik", 23434, 2_000));
		closing.addToHistory("Jern Henrik");

		verify(config, times(1)).setConfiguration(anyString(), eq("players"), anyString());
		verify(config, never()).setConfiguration(anyString(), eq("history"), anyString());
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
