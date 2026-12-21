package com.bosshighscore;

import static org.junit.Assert.assertEquals;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import javax.swing.SwingUtilities;
import org.junit.Test;

public class BossHighscorePanelTest
{
	private static final Set<BossCategory> ALL = EnumSet.allOf(BossCategory.class);

	@Test
	public void buildsEveryStyleWithAnOpenPlayer() throws Exception
	{
		PlayerTotals me = new PlayerTotals("6hit", Arrays.asList(new BossKills("Kraken", 982),
			new BossKills("Wintertodt", 515)), System.currentTimeMillis());
		PlayerTotals unknownBoss = new PlayerTotals("Ironfoot",
			Collections.singletonList(new BossKills("Not a hiscore boss", 12)), 0);
		PlayerTotals noKills = new PlayerTotals("Moss Gnome", Collections.emptyList(), 0);
		PanelState state = new PanelState(Arrays.asList(me, unknownBoss), Collections.emptyList(),
			Collections.singletonMap("6hit", PlayerGains.first(me.snapshot())), 5, ALL, "6hit",
			Collections.singletonList(noKills));

		for (PanelStyle style : PanelStyle.values())
		{
			SwingUtilities.invokeAndWait(() ->
			{
				BossHighscorePanel panel = new BossHighscorePanel(new NoActions(), style.getTheme(),
					new BossIcons((id, callback) -> { }));
				panel.render(state);
				panel.select("6hit", true);
				panel.setStatus("Refreshing friends 1 of 2");
				panel.setStatus("");
				panel.showWithoutKills("Moss Gnome");
				panel.doLayout();
			});
		}
	}

	@Test
	public void formatsCountsAndGains()
	{
		assertEquals("23,434", PanelFormat.kills(23434));
		assertEquals("+46", PanelFormat.gain(46));
	}

	private static final class NoActions implements PanelActions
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
