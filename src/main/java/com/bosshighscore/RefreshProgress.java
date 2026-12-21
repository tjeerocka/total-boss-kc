package com.bosshighscore;

/**
 * How far the queued friend lookups are, for the progress line. One count for all refreshes: pressing Refresh again
 * only adds what isn't queued yet. Lookups finish on other threads, so it is synchronized.
 */
final class RefreshProgress
{
	private int total;
	private int finished;

	synchronized void add(int lookups)
	{
		total += lookups;
	}

	/** For a lookup that was added but turned out to be queued already. */
	synchronized void removeOne()
	{
		total--;
		resetWhenDone();
	}

	/** Failed lookups count too. */
	synchronized void finishOne()
	{
		finished++;
		resetWhenDone();
	}

	synchronized void reset()
	{
		total = 0;
		finished = 0;
	}

	/** Empty when nothing is running. */
	synchronized String status()
	{
		return total == 0 ? "" : "Refreshing friends " + finished + " of " + total;
	}

	private void resetWhenDone()
	{
		if (finished >= total)
		{
			reset();
		}
	}
}
