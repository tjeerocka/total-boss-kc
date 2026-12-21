package com.bosshighscore;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class RefreshProgressTest
{
	private final RefreshProgress progress = new RefreshProgress();

	@Test
	public void countsUpAndClearsWhenDone()
	{
		progress.add(3);
		assertEquals("Refreshing friends 0 of 3", progress.status());
		progress.finishOne();
		progress.finishOne();
		assertEquals("Refreshing friends 2 of 3", progress.status());
		progress.finishOne();
		assertEquals("", progress.status());
	}

	@Test
	public void refreshingAgainKeepsCountingTheRunningLookups()
	{
		progress.add(17);
		progress.finishOne();

		// The 16 still queued aren't queued twice, the finished one is
		progress.add(17);
		for (int i = 0; i < 16; i++)
		{
			progress.removeOne();
		}

		assertEquals("Refreshing friends 1 of 18", progress.status());
	}

	@Test
	public void nothingToLookUpShowsNoStatus()
	{
		progress.add(0);
		assertEquals("", progress.status());
	}

	@Test
	public void lookupFinishingAfterAResetIsIgnored()
	{
		progress.add(5);
		progress.reset();
		progress.finishOne();
		assertEquals("", progress.status());
	}
}
