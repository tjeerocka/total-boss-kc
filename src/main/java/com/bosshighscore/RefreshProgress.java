package com.bosshighscore;

import java.util.concurrent.atomic.AtomicInteger;

/** Counts the lookups of one friends refresh for the status line. Lookups finish on other threads, so it is atomic. */
final class RefreshProgress
{
	private final int total;
	private final AtomicInteger finished = new AtomicInteger();

	RefreshProgress(int total)
	{
		this.total = total;
	}

	String status()
	{
		return status(finished.get());
	}

	/** Counts a lookup that finished, failed or was already queued. @return the new status; empty once all are done */
	String finishOne()
	{
		return status(finished.incrementAndGet());
	}

	private String status(int count)
	{
		return count >= total ? "" : "Refreshing friends " + count + " of " + total;
	}
}
