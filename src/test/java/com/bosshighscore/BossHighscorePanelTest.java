package com.bosshighscore;

import static org.junit.Assert.assertEquals;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.DynamicGridLayout;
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
	public void rowFillsTheListWidthAtFixedHeight() throws Exception
	{
		PlayerTotals player = new PlayerTotals("6hit", Collections.singletonList(new BossKills("Kraken", 982)), 0);
		PanelState state = new PanelState(Collections.singletonList(player), Collections.emptyList(),
			Collections.emptyMap(), 5, ALL, null, Collections.emptyList());
		SwingUtilities.invokeAndWait(() ->
		{
			PanelTheme theme = PanelTheme.MODERN;
			PanelLabels labels = new PanelLabels(theme, new BossIcons((id, callback) -> { }));
			JPanel row = new PlayerRow(theme, labels, new NoActions())
				.create(player, "1", theme.panel, false, state, null, () -> { });

			// The same layout as the panel's lists
			JPanel list = new JPanel(new DynamicGridLayout(0, 1, 0, 0));
			list.add(row);
			list.setSize(225, 400);
			list.doLayout();
			row.doLayout();

			assertEquals(225, row.getWidth());
			assertEquals(35, row.getComponent(0).getHeight());
		});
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
