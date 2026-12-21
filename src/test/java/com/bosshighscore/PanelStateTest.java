package com.bosshighscore;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.Test;

public class PanelStateTest
{
	private static final Set<BossCategory> ALL = EnumSet.allOf(BossCategory.class);

	@Test
	public void findsAnyFriendOrSearchedPlayer()
	{
		List<PlayerTotals> friends = new ArrayList<>();
		for (int rank = 1; rank <= 25; rank++)
		{
			friends.add(player("Friend " + rank, 100 - rank));
		}
		PanelState state = new PanelState(friends, Collections.singletonList(player("b0aty", 75328)),
			Collections.emptyMap(), 5, ALL, null, Collections.emptyList());

		assertEquals(75, state.findPlayer("friend 25").totalKills(ALL));
		assertEquals(75328, state.findPlayer("B0aty").totalKills(ALL));
		assertNull(state.findPlayer("Zezima"));
	}

	@Test
	public void ranksFriendsAndLeavesOthersUnranked()
	{
		PanelState state = new PanelState(Arrays.asList(player("Zezima", 90), player("6hit", 50)),
			Collections.singletonList(player("b0aty", 75328)), Collections.emptyMap(), 5, ALL, "6hit", Collections.emptyList());

		assertEquals(2, state.friendRank("6HIT"));
		assertEquals(0, state.friendRank("b0aty"));
		assertTrue(state.isSelf("6Hit"));
		assertFalse(state.isSelf("Zezima"));
	}

	@Test
	public void gainTodayComesFromSavedGainsAndIsZeroWithoutThem()
	{
		ZoneId zone = ZoneOffset.UTC;
		long morning = LocalDate.of(2026, 12, 21).atTime(8, 0).toInstant(ZoneOffset.UTC).toEpochMilli();
		PlayerGains gains = PlayerGains.first(player("6hit", 50, morning).snapshot())
			.record(player("6hit", 96, morning + 3_600_000).snapshot(), zone);
		PanelState state = new PanelState(Collections.singletonList(player("6hit", 96)), Collections.emptyList(),
			Collections.singletonMap("6hit", gains), 5, ALL, null, Collections.emptyList());

		LocalDate today = LocalDate.of(2026, 12, 21);
		assertEquals(46, state.gain("6Hit", GainPeriod.TODAY, today, zone));
		assertEquals(0, state.gain("Zezima", GainPeriod.TODAY, today, zone));
	}

	private static PlayerTotals player(String name, int kills, long updatedMillis)
	{
		return new PlayerTotals(name, Collections.singletonList(new BossKills("Kraken", kills)), updatedMillis);
	}

	private static PlayerTotals player(String name, int kills)
	{
		return new PlayerTotals(name, Collections.singletonList(new BossKills("Kraken", kills)), 0);
	}
}
