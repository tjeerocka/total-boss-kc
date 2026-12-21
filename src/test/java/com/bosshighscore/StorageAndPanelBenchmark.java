package com.bosshighscore;

import com.google.gson.Gson;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Random;
import java.util.Set;
import java.util.function.Supplier;
import javax.swing.SwingUtilities;
import net.runelite.client.hiscore.HiscoreSkill;
import net.runelite.client.hiscore.HiscoreSkillType;
import net.runelite.client.ui.PluginPanel;

/**
 * Standalone benchmark, not a unit test: run its main method by hand (IntelliJ: right-click, Run). It measures what one
 * friend lookup costs today with 50, 200 and 400 friends: turning the saved maps into JSON, writing them out the way a
 * profile file is written (a proxy: RuneLite's own ConfigManager can't run outside the client), building the panel
 * state, and rebuilding the panel on the Swing thread. Data is random but realistic and the same on every run.
 */
public class StorageAndPanelBenchmark
{
	private static final int[] FRIEND_COUNTS = {50, 200, 400};
	private static final int HISTORY_SIZE = 50;
	private static final int WARMUP = 15;
	private static final int RUNS = 60;
	private static final Set<BossCategory> ALL = EnumSet.allOf(BossCategory.class);

	private static final List<String> BOSS_NAMES = bossNames();
	private final Random random = new Random(42);
	private final Gson gson = new Gson();

	public static void main(String[] args) throws Exception
	{
		StorageAndPanelBenchmark benchmark = new StorageAndPanelBenchmark();
		System.out.printf("Bosses on the hiscores: %d. Warm-up %d runs, measured %d runs. Times in ms.%n",
			BOSS_NAMES.size(), WARMUP, RUNS);
		for (int friends : FRIEND_COUNTS)
		{
			benchmark.run(friends);
		}
	}

	private void run(int friendCount) throws Exception
	{
		Map<String, PlayerTotals> players = new HashMap<>();
		Map<String, PlayerGains> gains = new HashMap<>();
		List<PlayerTotals> friends = new ArrayList<>();
		List<PlayerTotals> history = new ArrayList<>();
		for (int i = 0; i < friendCount + HISTORY_SIZE; i++)
		{
			PlayerTotals player = randomPlayer("Player " + i);
			players.put(PlayerStore.key(player.getName()), player);
			gains.put(PlayerStore.key(player.getName()), gainsFor(player));
			(i < friendCount ? friends : history).add(player);
		}

		String playersJson = gson.toJson(players);
		String gainsJson = gson.toJson(gains);
		System.out.printf("%n=== %d friends + %d history ===%n", friendCount, HISTORY_SIZE);
		System.out.printf("Data size: players %s, gains %s, total %s%n",
			kb(playersJson), kb(gainsJson), kb(playersJson + gainsJson));

		PlayerTotals first = friends.get(0);
		SavedPlayer saved = new SavedPlayer(first, gains.get(PlayerStore.key(first.getName())));
		report("JSON: one player (per lookup)", time(() -> gson.toJson(saved).length()));
		// RuneLite does this every few minutes, not per lookup
		report("Profile file write (proxy)", time(() -> writeProfile(playersJson, gainsJson)));
		report("Build panel state (sort + copy gains)", time(() -> buildState(friends, history, gains)));
		report("Panel update + layout on Swing thread", timeUpdates(friends, history, gains));
	}

	private PanelState buildState(List<PlayerTotals> friends, List<PlayerTotals> history, Map<String, PlayerGains> gains)
	{
		return new PanelState(
			Leaderboard.top(friends, ALL, Integer.MAX_VALUE),
			Leaderboard.top(history, ALL, Integer.MAX_VALUE),
			new HashMap<>(gains), 5, ALL, null, Collections.emptyList());
	}

	/** Same steps as during a friends refresh: one friend's lookup came in, with another friend's dropdown open. */
	private List<Long> timeUpdates(List<PlayerTotals> friends, List<PlayerTotals> history,
		Map<String, PlayerGains> gains) throws Exception
	{
		PanelState state = buildState(friends, history, gains);
		BossHighscorePanel[] panel = new BossHighscorePanel[1];
		SwingUtilities.invokeAndWait(() ->
		{
			panel[0] = new BossHighscorePanel(new NoActions(), PanelTheme.OSRS, new BossIcons((id, callback) -> { }));
			panel[0].render(state);
			panel[0].select(friends.get(0).getName(), true);
		});

		List<Long> times = new ArrayList<>();
		for (int i = 0; i < WARMUP + RUNS; i++)
		{
			long[] elapsed = new long[1];
			List<PlayerTotals> updated = new ArrayList<>(friends);
			int lookedUp = 1 + i % (friends.size() - 1);
			PlayerTotals before = friends.get(lookedUp);
			updated.set(lookedUp, new PlayerTotals(before.getName(), before.getBosses(), before.getUpdatedMillis() + 1));
			PanelState next = buildState(updated, history, gains);
			SwingUtilities.invokeAndWait(() ->
			{
				long start = System.nanoTime();
				panel[0].render(next);
				panel[0].setSize(PluginPanel.PANEL_WIDTH, 20_000);
				panel[0].validate();
				elapsed[0] = System.nanoTime() - start;
			});
			if (i >= WARMUP)
			{
				times.add(elapsed[0]);
			}
		}
		return times;
	}

	private static Object writeProfile(String playersJson, String gainsJson)
	{
		Properties profile = new Properties();
		// Other plugins' settings in a typical profile
		for (int i = 0; i < 1500; i++)
		{
			profile.setProperty("someplugin.setting" + i, "value " + i);
		}
		profile.setProperty("bosshighscore.players", playersJson);
		profile.setProperty("bosshighscore.gains", gainsJson);
		try
		{
			File file = File.createTempFile("profile", ".properties");
			try (OutputStream out = new FileOutputStream(file))
			{
				profile.store(out, null);
			}
			long size = file.length();
			file.delete();
			return size;
		}
		catch (IOException e)
		{
			throw new IllegalStateException(e);
		}
	}

	private PlayerTotals randomPlayer(String name)
	{
		List<String> shuffled = new ArrayList<>(BOSS_NAMES);
		Collections.shuffle(shuffled, random);
		int bossCount = 15 + random.nextInt(46);
		List<BossKills> bosses = new ArrayList<>();
		for (String boss : shuffled.subList(0, Math.min(bossCount, shuffled.size())))
		{
			// Mostly tens to hundreds, a few in the thousands, like real accounts
			bosses.add(new BossKills(boss, 5 + (int) Math.exp(random.nextDouble() * 8)));
		}
		bosses.sort((a, b) -> b.getKills() - a.getKills());
		return new PlayerTotals(name, bosses, System.currentTimeMillis());
	}

	/** Latest lookup plus four distinct starting points, each further back with fewer kills. */
	private PlayerGains gainsFor(PlayerTotals player)
	{
		KillSnapshot latest = player.snapshot();
		Map<GainPeriod, KillSnapshot> baselines = new EnumMap<>(GainPeriod.class);
		Map<String, Integer> kills = new HashMap<>(latest.getBosses());
		long millis = latest.getMillis();
		for (GainPeriod period : GainPeriod.values())
		{
			kills.replaceAll((boss, count) -> Math.max(5, count - random.nextInt(1 + count / 20)));
			millis -= 86_400_000L * (period.ordinal() + 1);
			baselines.put(period, KillSnapshot.of(millis, new HashMap<>(kills)));
		}
		return new PlayerGains(latest, baselines, null);
	}

	private static List<Long> time(Supplier<Object> work)
	{
		List<Long> times = new ArrayList<>();
		Object sink = null;
		for (int i = 0; i < WARMUP + RUNS; i++)
		{
			long start = System.nanoTime();
			sink = work.get();
			long elapsed = System.nanoTime() - start;
			if (i >= WARMUP)
			{
				times.add(elapsed);
			}
		}
		// Keeps the JIT from dropping the work
		if (sink == null)
		{
			System.out.print("");
		}
		return times;
	}

	private static void report(String what, List<Long> nanos)
	{
		List<Long> sorted = new ArrayList<>(nanos);
		Collections.sort(sorted);
		double average = sorted.stream().mapToLong(Long::longValue).average().orElse(0);
		System.out.printf("%-42s avg %7.2f   median %7.2f   p95 %7.2f%n", what,
			ms(average), ms(sorted.get(sorted.size() / 2)), ms(sorted.get((int) Math.ceil(sorted.size() * 0.95) - 1)));
	}

	private static double ms(double nanos)
	{
		return nanos / 1_000_000.0;
	}

	private static String kb(String json)
	{
		return String.format("%.0f KB", json.getBytes(StandardCharsets.UTF_8).length / 1024.0);
	}

	private static List<String> bossNames()
	{
		List<String> names = new ArrayList<>();
		for (HiscoreSkill skill : HiscoreSkill.values())
		{
			if (skill.getType() == HiscoreSkillType.BOSS)
			{
				names.add(skill.getName());
			}
		}
		return names;
	}

	private static class NoActions implements PanelActions
	{
		@Override
		public void search(String name)
		{
		}

		@Override
		public void refreshFriends()
		{
		}

		@Override
		public void refreshPlayer(String name)
		{
		}

		@Override
		public void removeFromHistory(String name)
		{
		}

		@Override
		public void clearHistory()
		{
		}
	}
}
