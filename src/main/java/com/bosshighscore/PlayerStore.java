package com.bosshighscore;

import com.google.common.collect.ImmutableSet;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.time.Duration;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import javax.inject.Inject;
import javax.inject.Singleton;

/** Looked-up totals and gains, the search history and the last seen friends list. Every change is saved at once. */
@Singleton
class PlayerStore
{
	private static final String HISTORY_KEY = "history";
	private static final String FRIENDS_KEY = "friends";
	private static final String ACCOUNTS_KEY = "accounts";
	private static final String SELF_KEY = "self";
	private static final Set<String> KEYS = ImmutableSet.of(HISTORY_KEY, FRIENDS_KEY, ACCOUNTS_KEY, SELF_KEY);
	private static final int HISTORY_LIMIT = 50;
	private static final Duration KEEP_UNUSED = Duration.ofDays(60);
	private static final Type ACCOUNTS_TYPE = new TypeToken<Map<String, String>>()
	{
	}.getType();
	private static final Type NAMES_TYPE = new TypeToken<List<String>>()
	{
	}.getType();

	private final ConfigJson config;
	private final SavedPlayers savedPlayers;

	private Map<String, SavedPlayer> players = new HashMap<>();
	private List<String> history = new ArrayList<>();
	private List<String> friends = new ArrayList<>();
	// Account hash -> the name it was last logged in with, to notice your own name changes
	private Map<String, String> accounts = new HashMap<>();
	// The name you're logged in with (or were, last time)
	private String self;

	@Inject
	PlayerStore(ConfigJson config, SavedPlayers savedPlayers)
	{
		this.config = config;
		this.savedPlayers = savedPlayers;
	}

	/** Whether a key in the plugin's config group is saved data rather than a setting. */
	static boolean isSavedData(String configKey)
	{
		return KEYS.contains(configKey) || SavedPlayers.isKey(configKey);
	}

	/** Replaces everything in memory with what the active RuneLite profile has saved. */
	synchronized void load()
	{
		config.open();
		players = savedPlayers.load();
		history = orElse(config.read(HISTORY_KEY, NAMES_TYPE), new ArrayList<>());
		friends = orElse(config.read(FRIENDS_KEY, NAMES_TYPE), new ArrayList<>());
		accounts = orElse(config.read(ACCOUNTS_KEY, ACCOUNTS_TYPE), new HashMap<>());
		self = config.readText(SELF_KEY);
		pruneUnused();
	}

	/** Stops all saving, for when the plugin shuts down. {@link #load()} opens it again. */
	synchronized void close()
	{
		config.close();
	}

	synchronized PlayerTotals get(String name)
	{
		SavedPlayer player = players.get(key(name));
		return player == null ? null : player.getTotals();
	}

	/** Saves the lookup and moves the player's gain baselines along with it. */
	synchronized void put(PlayerTotals totals)
	{
		PlayerGains previous = gainsOf(totals.getName());
		KillSnapshot snapshot = totals.snapshot();
		save(totals, previous == null
			? PlayerGains.first(snapshot)
			: previous.record(snapshot, ZoneId.systemDefault()));
	}

	/** For the midnight lookup: it becomes the starting point of the day (and week, month, year) that just began. */
	synchronized void putAtMidnight(PlayerTotals totals)
	{
		PlayerGains previous = gainsOf(totals.getName());
		KillSnapshot snapshot = totals.snapshot();
		save(totals, previous == null
			? PlayerGains.first(snapshot)
			: previous.recordPeriodStart(snapshot, ZoneId.systemDefault()));
	}

	private void save(PlayerTotals totals, PlayerGains gains)
	{
		save(key(totals.getName()), new SavedPlayer(totals, gains));
	}

	private void save(String key, SavedPlayer player)
	{
		players.put(key, player);
		savedPlayers.save(key, player);
	}

	/**
	 * True when the player's last lookup was saved before gains per boss existed. Looking them up once more gives
	 * their gains a per-boss starting point straight away instead of waiting out the refresh time.
	 */
	synchronized boolean lacksBossDetail(String name)
	{
		PlayerGains gains = gainsOf(name);
		return gains != null && !gains.getLatest().hasBossDetail();
	}

	/** By {@link #key(String)}. */
	synchronized Map<String, PlayerGains> gains()
	{
		Map<String, PlayerGains> gains = new HashMap<>();
		players.forEach((key, player) ->
		{
			if (player.getGains() != null)
			{
				gains.put(key, player.getGains());
			}
		});
		return gains;
	}

	private PlayerGains gainsOf(String name)
	{
		SavedPlayer player = players.get(key(name));
		return player == null ? null : player.getGains();
	}

	synchronized void addToHistory(String name)
	{
		history.removeIf(name::equalsIgnoreCase);
		history.add(0, name);
		if (history.size() > HISTORY_LIMIT)
		{
			history = new ArrayList<>(history.subList(0, HISTORY_LIMIT));
		}
		config.write(HISTORY_KEY, history);
	}

	synchronized void removeFromHistory(String name)
	{
		history.removeIf(name::equalsIgnoreCase);
		config.write(HISTORY_KEY, history);
	}

	synchronized void clearHistory()
	{
		history.clear();
		config.write(HISTORY_KEY, history);
	}

	/**
	 * Remembers which name an account is logged in with. When the account had another name before, everything saved
	 * under the old name moves to the new one.
	 */
	synchronized void setSelf(long accountHash, String name)
	{
		String previous = accounts.put(Long.toString(accountHash), name);
		if (previous != null)
		{
			rename(previous, name);
		}
		self = name;
		config.write(ACCOUNTS_KEY, accounts);
		config.writeText(SELF_KEY, name);
	}

	synchronized String self()
	{
		return self;
	}

	/**
	 * Moves everything saved under a player's old name to their new name, so their gains carry on. When the new name was
	 * already looked up, its latest kills are recorded on top of the old name's gains.
	 *
	 * @return false when there was nothing to move: nothing saved, or the old name is someone else's now
	 */
	synchronized boolean rename(String oldName, String newName)
	{
		String oldKey = key(oldName);
		String newKey = key(newName);
		SavedPlayer old = players.get(oldKey);
		SavedPlayer current = players.get(newKey);
		if (oldKey.equals(newKey) || old == null || isSomeoneElse(old, current))
		{
			return false;
		}

		players.remove(oldKey);
		savedPlayers.delete(oldKey);
		save(newKey, current == null || current.getTotals() == null
			? new SavedPlayer(renamed(old.getTotals(), newName), old.getGains())
			: new SavedPlayer(current.getTotals(), gainsContinued(old, current)));

		history = renamed(history, oldName, newName);
		friends = renamed(friends, oldName, newName);
		config.write(HISTORY_KEY, history);
		config.write(FRIENDS_KEY, friends);
		return true;
	}

	/** The hiscores only still know the old name after the new one was looked up when another player took it. */
	private static boolean isSomeoneElse(SavedPlayer old, SavedPlayer current)
	{
		return current != null && current.getGains() != null
			&& old.lastLookupMillis() > current.getGains().firstLookupMillis();
	}

	private static PlayerGains gainsContinued(SavedPlayer old, SavedPlayer current)
	{
		return old.getGains() == null
			? current.getGains()
			: old.getGains().record(current.getTotals().snapshot(), ZoneId.systemDefault());
	}

	private static PlayerTotals renamed(PlayerTotals totals, String newName)
	{
		return totals == null ? null : new PlayerTotals(newName, totals.getBosses(), totals.getUpdatedMillis());
	}

	/** The list with the old name replaced by the new one, each name once. */
	private static List<String> renamed(List<String> names, String oldName, String newName)
	{
		List<String> result = new ArrayList<>();
		for (String name : names)
		{
			String kept = name.equalsIgnoreCase(oldName) ? newName : name;
			if (result.stream().noneMatch(kept::equalsIgnoreCase))
			{
				result.add(kept);
			}
		}
		return result;
	}

	synchronized void setFriends(List<String> names)
	{
		friends = new ArrayList<>(names);
		config.write(FRIENDS_KEY, friends);
	}

	/**
	 * Drops saved kills and gains of players that are neither a friend nor in the history and haven't been looked up
	 * for {@link #KEEP_UNUSED}, so the save can't grow forever. Not by friends list alone: right after login that list
	 * can still be half loaded, and dropping those friends would reset their gains.
	 */
	private void pruneUnused()
	{
		Set<String> named = new HashSet<>();
		friends.forEach(name -> named.add(key(name)));
		history.forEach(name -> named.add(key(name)));
		long cutoff = System.currentTimeMillis() - KEEP_UNUSED.toMillis();

		List<String> unused = players.entrySet().stream()
			.filter(entry -> !named.contains(entry.getKey()) && entry.getValue().lastLookupMillis() < cutoff)
			.map(Map.Entry::getKey)
			.collect(Collectors.toList());
		for (String key : unused)
		{
			players.remove(key);
			savedPlayers.delete(key);
		}
	}

	synchronized boolean isFriend(String name)
	{
		return friends.stream().anyMatch(name::equalsIgnoreCase);
	}

	synchronized List<String> friendNames()
	{
		return new ArrayList<>(friends);
	}

	/** Searched players with known totals, newest search first. */
	synchronized List<PlayerTotals> history()
	{
		return known(history);
	}

	synchronized List<PlayerTotals> friends()
	{
		return known(friends);
	}

	private List<PlayerTotals> known(List<String> names)
	{
		return names.stream()
			.map(this::get)
			.filter(Objects::nonNull)
			.collect(Collectors.toList());
	}

	private static <T> T orElse(T value, T fallback)
	{
		return value == null ? fallback : value;
	}

	static String key(String name)
	{
		return name.toLowerCase(Locale.ROOT);
	}
}
