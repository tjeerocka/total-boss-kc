package com.bosshighscore;

import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.hiscore.HiscoreClient;
import net.runelite.client.hiscore.HiscoreEndpoint;
import net.runelite.client.hiscore.HiscoreResult;

/**
 * Hiscore lookups off the client thread, so spam clicking can't flood the hiscores or block RuneLite's shared
 * executor: searches during the 2 second cooldown are refused (see {@link SearchCountdown}), and friends are looked up one per second without
 * queueing the same player twice. Searches don't wait behind a friends refresh.
 */
@Slf4j
@Singleton
class BossLookupService
{
	private static final long SEARCH_COOLDOWN_MILLIS = 2000;
	private static final long BATCH_SPACING_MILLIS = 1000;

	private final HiscoreClient hiscoreClient;
	private final ScheduledExecutorService executor;
	private final AtomicLong lastSearchMillis = new AtomicLong();
	private final AtomicLong nextBatchMillis = new AtomicLong();
	// Waiting batch lookups by lower case name, so the same player isn't queued twice and shutdown can cancel them
	private final Map<String, Future<?>> queued = new ConcurrentHashMap<>();

	@Inject
	BossLookupService(HiscoreClient hiscoreClient, ScheduledExecutorService executor)
	{
		this.hiscoreClient = hiscoreClient;
		this.executor = executor;
	}

	/**
	 * For searches and Boss lookup: runs right away, unless the last search was under 2 seconds ago.
	 *
	 * @return false when on cooldown; the search is dropped, not queued
	 */
	boolean lookupSearch(String name, HiscoreEndpoint endpoint, Consumer<PlayerTotals> onFound,
		Consumer<String> onMissing)
	{
		long now = System.currentTimeMillis();
		long previous = lastSearchMillis.get();
		if (now - previous < SEARCH_COOLDOWN_MILLIS || !lastSearchMillis.compareAndSet(previous, now))
		{
			return false;
		}
		executor.execute(() -> lookup(name, endpoint, onFound, onMissing));
		return true;
	}

	long cooldownRemainingMillis()
	{
		return Math.max(0, lastSearchMillis.get() + SEARCH_COOLDOWN_MILLIS - System.currentTimeMillis());
	}

	/**
	 * For batches like the friends list.
	 *
	 * @return false when the player is already queued; neither callback runs for this call then
	 */
	boolean lookupBatch(String name, Consumer<PlayerTotals> onFound, Consumer<String> onMissing)
	{
		return schedule(name, nextBatchMillis, BATCH_SPACING_MILLIS, onFound, onMissing);
	}

	private boolean schedule(String name, AtomicLong nextSlotMillis, long spacingMillis, Consumer<PlayerTotals> onFound,
		Consumer<String> onMissing)
	{
		String key = name.toLowerCase(Locale.ROOT);
		// Claimed with a placeholder first, so two refreshes can't both queue the player
		CompletableFuture<Void> claim = new CompletableFuture<>();
		if (queued.putIfAbsent(key, claim) != null)
		{
			return false;
		}

		long now = System.currentTimeMillis();
		long slot = nextSlotMillis.updateAndGet(previous -> Math.max(previous + spacingMillis, now));
		Future<?> lookup = executor.schedule(() ->
		{
			queued.remove(key);
			lookup(name, HiscoreEndpoint.NORMAL, onFound, onMissing);
		}, slot - now, TimeUnit.MILLISECONDS);
		queued.replace(key, claim, lookup);
		return true;
	}

	/** For shutdown: drops every waiting batch lookup, so none of them saves after the plugin stopped. */
	void cancelBatches()
	{
		queued.values().forEach(lookup -> lookup.cancel(false));
		queued.clear();
		nextBatchMillis.set(0);
	}

	private void lookup(String name, HiscoreEndpoint endpoint, Consumer<PlayerTotals> onFound,
		Consumer<String> onMissing)
	{
		PlayerTotals totals;
		try
		{
			HiscoreResult result = hiscoreClient.lookup(name, endpoint);
			if (result == null)
			{
				onMissing.accept(name);
				return;
			}
			totals = BossTotals.from(name, result, System.currentTimeMillis());
		}
		catch (IOException | RuntimeException e)
		{
			// RuntimeException too: a changed hiscore format must end the lookup, not leave it hanging
			log.warn("Hiscore lookup failed for {}", name, e);
			onMissing.accept(name);
			return;
		}
		onFound.accept(totals);
	}
}
