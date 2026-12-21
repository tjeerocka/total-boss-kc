package com.bosshighscore;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.Test;

public class PanelStateTest
{
	@Test
	public void cardShowsFriendBelowTopTwenty()
	{
		Set<BossCategory> categories = EnumSet.allOf(BossCategory.class);
		List<PlayerTotals> friends = new ArrayList<>();
		for (int rank = 1; rank <= 21; rank++)
		{
			friends.add(new PlayerTotals("Friend " + rank,
				Collections.singletonList(new BossKills("Kraken", 100 - rank)), 0));
		}

		PanelState state = new PanelState(friends, Collections.emptyList(), Collections.emptyMap(),
			5, categories, null);

		assertEquals(20, state.visibleFriends().size());
		assertFalse(state.visibleFriends().contains(friends.get(20)));
		assertEquals(79, state.findPlayer("friend 21").totalKills(categories));
	}
}
