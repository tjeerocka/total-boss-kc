package com.bosshighscore;

import static org.junit.Assert.assertEquals;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.JButton;
import javax.swing.SwingUtilities;
import org.junit.Test;

public class ClickTwiceTest
{
	@Test
	public void firstClickAsksSecondClickRuns() throws Exception
	{
		AtomicInteger runs = new AtomicInteger();
		JButton button = new JButton("Clear history");
		SwingUtilities.invokeAndWait(() ->
		{
			ClickTwice.install(button, "Click again to clear", runs::incrementAndGet);

			button.doClick();
			assertEquals("Click again to clear", button.getText());
			assertEquals(0, runs.get());

			button.doClick();
			assertEquals("Clear history", button.getText());
			assertEquals(1, runs.get());
		});
	}
}
