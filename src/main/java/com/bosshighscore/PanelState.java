package com.bosshighscore;

import java.time.LocalDate;
import java.time.ZoneId;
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
	static final PanelState EMPTY = new PanelState(
		Collections.emptyList(), Collections.emptyList(), Collections.emptyMap(), 5, Collections.emptySet(), null,
		Collections.emptyList());

	List<PlayerTotals> friends;
	List<PlayerTotals> history;
	Map<String, PlayerGains> gains;
	int topBossCount;
	Set<BossCategory> categories;
	/** The name you're logged in with, or null. */
	String self;
	/** Friends with no kills in the counted categories, by name; shown only when asked for. */
	List<PlayerTotals> friendsWithoutKills;

	PlayerTotals findPlayer(String name)
	{
		return Stream.of(friends, history, friendsWithoutKills)
			.flatMap(List::stream)
			.filter(player -> player.getName().equalsIgnoreCase(name))
			.findFirst()
			.orElse(null);
	}

	/** 1 for the friend with the most kills; 0 for players who aren't a friend. */
	int friendRank(String name)
	{
		for (int i = 0; i < friends.size(); i++)
		{
			if (friends.get(i).getName().equalsIgnoreCase(name))
			{
				return i + 1;
			}
		}
		return 0;
	}

	boolean isSelf(String name)
	{
		return name.equalsIgnoreCase(self);
	}

	/** 0 for players without saved gains. */
	int gain(String name, GainPeriod period, LocalDate today, ZoneId zone)
	{
		PlayerGains playerGains = gains.get(PlayerStore.key(name));
		return playerGains == null ? 0 : playerGains.gain(period, categories, today, zone);
	}
}
