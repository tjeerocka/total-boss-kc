package com.bosshighscore;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import com.google.gson.Gson;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.junit.Test;

public class SavedPlayersTest
{
	private static final Set<BossCategory> ALL = EnumSet.allOf(BossCategory.class);
	private static final String OLD_TOTALS = "bosshighscore.players";
	private static final String OLD_GAINS = "bosshighscore.gains";
	private static final long NOW = System.currentTimeMillis();

	private final FakeConfig config = new FakeConfig();

	@Test
	public void twoClientsOnOneProfileKeepEachOthersLookups()
	{
		FakeConfig otherClient = new FakeConfig();
		config.newStore().put(player("Zezima", 100));
		otherClient.newStore().put(player("Jern Henrik", 200));

		// RuneLite writes only the keys a client changed
		Map<String, String> disk = new HashMap<>();
		config.changedKeys.forEach(key -> disk.put(key, config.settings.get(key)));
		otherClient.changedKeys.forEach(key -> disk.put(key, otherClient.settings.get(key)));

		FakeConfig nextStart = new FakeConfig();
		nextStart.settings = disk;
		PlayerStore store = nextStart.newStore();
		assertEquals(100, store.get("Zezima").totalKills(ALL));
		assertEquals(200, store.get("Jern Henrik").totalKills(ALL));
	}

	@Test
	public void switchingProfileLeavesEachProfileItsOwnPlayers()
	{
		PlayerStore store = config.newStore();
		store.put(player("Main Friend", 100));

		Map<String, String> firstProfile = config.settings;
		config.settings = new HashMap<>();
		store.load();
		store.put(player("Alt Friend", 200));

		assertNull(store.get("Main Friend"));
		config.settings = firstProfile;
		store.load();
		assertEquals(100, store.get("Main Friend").totalKills(ALL));
		assertNull(store.get("Alt Friend"));
	}

	@Test
	public void oldFormatMovesToOneKeyPerPlayer()
	{
		PlayerTotals totals = player("6hit", 2972);
		PlayerGains gains = PlayerGains.first(player("6hit", 2926).snapshot());
		saveOldFormat(new Gson().toJson(Collections.singletonMap("6hit", totals)),
			new Gson().toJson(Collections.singletonMap("6hit", gains)));

		PlayerStore store = config.newStore();

		assertEquals(totals, store.get("6hit"));
		assertEquals(gains, store.gains().get("6hit"));
		assertFalse(config.settings.containsKey(OLD_TOTALS));
		assertFalse(config.settings.containsKey(OLD_GAINS));
		assertEquals(totals, config.newStore().get("6hit"));
	}

	@Test
	public void damagedOldTotalsKeepTheGains()
	{
		PlayerGains gains = PlayerGains.first(player("6hit", 2926).snapshot());
		saveOldFormat("{broken", new Gson().toJson(Collections.singletonMap("6hit", gains)));

		PlayerStore store = config.newStore();

		assertNull(store.get("6hit"));
		assertEquals(gains, store.gains().get("6hit"));
		assertTrue(config.settings.containsKey(OLD_TOTALS));
	}

	@Test
	public void damagedPlayerDoesNotAffectTheOthers()
	{
		PlayerStore store = config.newStore();
		store.put(player("Zezima", 100));
		store.put(player("Furor Ferri", 5));
		config.settings.put("bosshighscore.player_zezima", "{broken");

		PlayerStore restarted = config.newStore();

		assertNull(restarted.get("Zezima"));
		assertNotNull(restarted.get("Furor Ferri"));
		assertNotNull(restarted.gains().get("furor ferri"));
	}

	private void saveOldFormat(String totals, String gains)
	{
		config.settings.put(OLD_TOTALS, totals);
		config.settings.put(OLD_GAINS, gains);
	}

	private static PlayerTotals player(String name, int krakenKills)
	{
		return new PlayerTotals(name, Collections.singletonList(new BossKills("Kraken", krakenKills)), NOW);
	}
}
