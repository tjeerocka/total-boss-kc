package com.bosshighscore;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import com.google.gson.Gson;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.runelite.client.config.ConfigManager;

/** A ConfigManager that keeps settings in memory, like RuneLite does between writing them to disk. */
final class FakeConfig
{
	final ConfigManager manager = mock(ConfigManager.class);
	/** Swapped by a test to stand in for another RuneLite profile. */
	Map<String, String> settings = new HashMap<>();
	/** The only keys RuneLite would write to disk. */
	final Set<String> changedKeys = new HashSet<>();

	FakeConfig()
	{
		when(manager.getConfiguration(anyString(), anyString()))
			.thenAnswer(call -> settings.get(call.getArgument(0) + "." + call.getArgument(1)));
		when(manager.getConfigurationKeys(anyString()))
			.thenAnswer(call -> settings.keySet().stream()
				.filter(key -> key.startsWith(call.getArgument(0)))
				.collect(Collectors.toList()));
		doAnswer(call -> set(call.getArgument(0) + "." + call.getArgument(1), call.getArgument(2)))
			.when(manager).setConfiguration(anyString(), anyString(), anyString());
		doAnswer(call -> set(call.getArgument(0) + "." + call.getArgument(1), null))
			.when(manager).unsetConfiguration(anyString(), anyString());
	}

	PlayerStore newStore()
	{
		ConfigJson json = new ConfigJson(manager, new Gson());
		PlayerStore store = new PlayerStore(json, new SavedPlayers(json));
		store.load();
		return store;
	}

	private Object set(String key, String value)
	{
		changedKeys.add(key);
		if (value == null)
		{
			settings.remove(key);
		}
		else
		{
			settings.put(key, value);
		}
		return null;
	}
}
