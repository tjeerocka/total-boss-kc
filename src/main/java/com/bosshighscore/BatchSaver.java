package com.bosshighscore;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * When a friends refresh saves: at most every 30 seconds while it runs, and right away when it ends or you log out.
 * A crash loses at most 30 seconds of lookups, while a 400 friend refresh saves about 15 times instead of 400.
 */
@Singleton
class BatchSaver
{
	private static final long INTERVAL_SECONDS = 30;

	private final ScheduledExecutorService executor;
	private final PlayerStore store;
	private ScheduledFuture<?> pending;

	@Inject
	BatchSaver(ScheduledExecutorService executor, PlayerStore store)
	{
		this.executor = executor;
		this.store = store;
	}

	/** After a batched lookup: saves within 30 seconds, together with any others that come in meanwhile. */
	synchronized void saveSoon()
	{
		if (pending == null || pending.isDone())
		{
			pending = executor.schedule(this::saveNow, INTERVAL_SECONDS, TimeUnit.SECONDS);
		}
	}

	synchronized void saveNow()
	{
		if (pending != null)
		{
			pending.cancel(false);
			pending = null;
		}
		store.saveBatch();
	}
}
