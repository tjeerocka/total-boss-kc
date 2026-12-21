package com.bosshighscore;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import java.util.ArrayList;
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
			Collections.emptyMap(), 5, ALL, null);

		assertEquals(75, state.findPlayer("friend 25").totalKills(ALL));
		assertEquals(75328, state.findPlayer("B0aty").totalKills(ALL));
		assertNull(state.findPlayer("Zezima"));
	}

	private static PlayerTotals player(String name, int kills)
	{
		return new PlayerTotals(name, Collections.singletonList(new BossKills("Kraken", kills)), 0);
	}
}
