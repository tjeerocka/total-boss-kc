package com.bosshighscore;

import com.google.gson.reflect.TypeToken;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * Saves every player under a key of their own. RuneLite only writes changed keys and merges them with what other open
 * clients wrote, so two clients on one profile keep each other's lookups, and a damaged entry costs one player only.
 */
@Singleton
class SavedPlayers
{
	private static final String PREFIX = "player_";
	// Older versions kept all players together under these two keys
	private static final String OLD_TOTALS_KEY = "players";
	private static final String OLD_GAINS_KEY = "gains";
	private static final TypeToken<SavedPlayer> PLAYER_TYPE = TypeToken.get(SavedPlayer.class);
	private static final TypeToken<Map<String, PlayerTotals>> OLD_TOTALS_TYPE =
		new TypeToken<Map<String, PlayerTotals>>()
		{
		};
	private static final TypeToken<Map<String, PlayerGains>> OLD_GAINS_TYPE =
		new TypeToken<Map<String, PlayerGains>>()
		{
		};

	private final ConfigJson config;

	@Inject
	SavedPlayers(ConfigJson config)
	{
		this.config = config;
	}

	static boolean isKey(String configKey)
	{
		return configKey.startsWith(PREFIX) || OLD_TOTALS_KEY.equals(configKey) || OLD_GAINS_KEY.equals(configKey);
	}

	/** Every saved player by {@link PlayerStore#key(String)}. */
	Map<String, SavedPlayer> load()
	{
		Map<String, SavedPlayer> players = new HashMap<>();
		for (String configKey : config.keysStartingWith(PREFIX))
		{
			SavedPlayer player = config.read(configKey, PLAYER_TYPE);
			if (player != null && (player.getTotals() != null || player.getGains() != null))
			{
				players.put(configKey.substring(PREFIX.length()), player);
			}
		}
		moveOldFormat(players);
		return players;
	}

	void save(String key, SavedPlayer player)
	{
		config.write(PREFIX + key, player);
	}

	void delete(String key)
	{
		config.delete(PREFIX + key);
	}

	private void moveOldFormat(Map<String, SavedPlayer> players)
	{
		Map<String, PlayerTotals> oldTotals = config.read(OLD_TOTALS_KEY, OLD_TOTALS_TYPE);
		Map<String, PlayerGains> oldGains = config.read(OLD_GAINS_KEY, OLD_GAINS_TYPE);
		Map<String, PlayerTotals> totals = oldTotals == null ? Collections.emptyMap() : oldTotals;
		Map<String, PlayerGains> gains = oldGains == null ? Collections.emptyMap() : oldGains;

		Set<String> keys = new HashSet<>(totals.keySet());
		keys.addAll(gains.keySet());
		for (String key : keys)
		{
			SavedPlayer player = new SavedPlayer(withBosses(totals.get(key)), gains.get(key));
			boolean empty = player.getTotals() == null && player.getGains() == null;
			if (!empty && players.putIfAbsent(key, player) == null)
			{
				save(key, player);
			}
		}

		// A damaged one reads as null and stays where it is
		if (oldTotals != null)
		{
			config.delete(OLD_TOTALS_KEY);
		}
		if (oldGains != null)
		{
			config.delete(OLD_GAINS_KEY);
		}
	}

	/** The first versions saved no boss list: those players are looked up again instead. */
	private static PlayerTotals withBosses(PlayerTotals totals)
	{
		return totals == null || totals.getBosses() == null ? null : totals;
	}
}
