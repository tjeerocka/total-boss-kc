package com.bosshighscore;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.util.List;
import java.util.stream.Collectors;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.config.ConfigManager;

/** Reads and writes the plugin's saved data in the RuneLite config, which goes with the active RuneLite profile. */
@Slf4j
@Singleton
class ConfigJson
{
	private final ConfigManager configManager;
	private final Gson gson;
	// Set while the plugin is off: a lookup still under way then must not write anything
	private volatile boolean closed;

	@Inject
	ConfigJson(ConfigManager configManager, Gson gson)
	{
		this.configManager = configManager;
		this.gson = gson;
	}

	void open()
	{
		closed = false;
	}

	void close()
	{
		closed = true;
	}

	/** @return null when nothing is saved under the key, or when it's damaged */
	<T> T read(String key, TypeToken<T> type)
	{
		String json = readText(key);
		if (json == null)
		{
			return null;
		}
		try
		{
			return gson.fromJson(json, type.getType());
		}
		catch (RuntimeException e)
		{
			// A damaged save must not stop the plugin from starting
			log.warn("Could not read saved {}, starting without it", key, e);
			return null;
		}
	}

	String readText(String key)
	{
		return configManager.getConfiguration(BossHighscoreConfig.GROUP, key);
	}

	void write(String key, Object value)
	{
		writeText(key, gson.toJson(value));
	}

	void writeText(String key, String text)
	{
		if (!closed)
		{
			configManager.setConfiguration(BossHighscoreConfig.GROUP, key, text);
		}
	}

	void delete(String key)
	{
		if (!closed)
		{
			configManager.unsetConfiguration(BossHighscoreConfig.GROUP, key);
		}
	}

	List<String> keysStartingWith(String prefix)
	{
		String group = BossHighscoreConfig.GROUP + ".";
		return configManager.getConfigurationKeys(group + prefix).stream()
			.map(key -> key.substring(group.length()))
			.collect(Collectors.toList());
	}
}
