package com.bosshighscore;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class RefreshProgressTest
{
	@Test
	public void countsUpAndClearsWhenDone()
	{
		RefreshProgress progress = new RefreshProgress(3);

		assertEquals("Refreshing friends 0 of 3", progress.status());
		assertEquals("Refreshing friends 1 of 3", progress.finishOne());
		assertEquals("Refreshing friends 2 of 3", progress.finishOne());
		assertEquals("", progress.finishOne());
	}

	@Test
	public void nothingToLookUpShowsNoStatus()
	{
		assertEquals("", new RefreshProgress(0).status());
	}
}
