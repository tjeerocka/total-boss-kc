package com.bosshighscore;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import lombok.Value;

/** Everything the panel shows, built by the plugin. Gains are keyed by lower case player name. */
@Value
class PanelState
{
	private static final int FRIENDS_SHOWN = 20;

	static final PanelState EMPTY = new PanelState(
		Collections.emptyList(), Collections.emptyList(), Collections.emptyMap(), 5, Collections.emptySet(), null);

	List<PlayerTotals> friends;
	List<PlayerTotals> history;
	Map<String, PlayerGains> gains;
	int topBossCount;
	Set<BossCategory> categories;
	/** The name you're logged in with, or null. */
	String self;

	// Only the Friends tab is capped. The card can show any searched friend.
	List<PlayerTotals> visibleFriends()
	{
		return friends.subList(0, Math.min(FRIENDS_SHOWN, friends.size()));
	}

	PlayerTotals findPlayer(String name)
	{
		return Stream.concat(friends.stream(), history.stream())
			.filter(player -> player.getName().equalsIgnoreCase(name))
			.findFirst()
			.orElse(null);
	}
}
