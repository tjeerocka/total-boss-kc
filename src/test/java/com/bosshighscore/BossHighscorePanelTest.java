package com.bosshighscore;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import javax.swing.JLabel;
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

	/** Swing gives a click to the innermost part that listens to the mouse, which a tooltip makes it do. */
	@Test
	public void nothingInsideARowSwallowsItsClicks() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			JPanel row = closedRow(PanelTheme.MODERN, player("6hit", 982));
			Container header = (Container) row.getComponent(0);
			assertTrue(header.getMouseListeners().length > 0);
			for (Component part : descendants(header))
			{
				assertEquals(part.toString(), 0, part.getMouseListeners().length);
			}
		});
	}

	@Test
	public void aLookupReplacesOnlyThatPlayersRow() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			BossHighscorePanel panel = new BossHighscorePanel(new NoActions(), PanelTheme.MODERN,
				new BossIcons((id, callback) -> { }));
			panel.render(friends(player("Zezima", 500), player("6hit", 100)));
			Component[] before = rows(panel);

			panel.render(friends(player("Zezima", 500), player("6hit", 101)));
			Component[] after = rows(panel);

			assertSame(before[0], after[0]);
			assertNotSame(before[1], after[1]);
		});
	}

	@Test
	public void otherHiscoresTotalShowsWithoutYourNormalRank() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			BossHighscorePanel panel = new BossHighscorePanel(new NoActions(), PanelTheme.MODERN,
				new BossIcons((id, callback) -> { }));
			panel.render(friends(player("Zezima", 500), player("6hit", 100)));
			assertTrue(texts(panel).contains("#2 of 2 friends"));

			panel.showUnsaved(player("6hit", 12));
			assertFalse(texts(panel).contains("#2 of 2 friends"));

			panel.showSelf();
			assertTrue(texts(panel).contains("#2 of 2 friends"));
		});
	}

	@Test
	public void refreshProgressLeavesTheSearchMessage() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			BossHighscorePanel panel = new BossHighscorePanel(new NoActions(), PanelTheme.MODERN,
				new BossIcons((id, callback) -> { }));
			panel.setStatus("No hiscores found for Zezmia");
			panel.setProgress("Refreshing friends 3 of 17");

			assertTrue(texts(panel).containsAll(
				Arrays.asList("No hiscores found for Zezmia", "Refreshing friends 3 of 17")));
		});
	}

	@Test
	public void rowFillsTheListWidthAtFixedHeight() throws Exception
	{
		PlayerTotals player = new PlayerTotals("6hit", Collections.singletonList(new BossKills("Kraken", 982)), 0);
		SwingUtilities.invokeAndWait(() ->
		{
			JPanel row = closedRow(PanelTheme.MODERN, player);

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

	private static JPanel closedRow(PanelTheme theme, PlayerTotals player)
	{
		PanelLabels labels = new PanelLabels(theme, new BossIcons((id, callback) -> { }));
		return new PlayerRow(theme, labels, new NoActions())
			.create(player, "1", theme.panel, false, friends(player), null, () -> { });
	}

	private static PanelState friends(PlayerTotals... ranked)
	{
		return new PanelState(Arrays.asList(ranked), Collections.emptyList(), Collections.emptyMap(), 5, ALL, "6hit",
			Collections.emptyList());
	}

	private static PlayerTotals player(String name, int kills)
	{
		return new PlayerTotals(name, Collections.singletonList(new BossKills("Kraken", kills)), 0);
	}

	/** The rows of the Friends list, which comes first. */
	private static Component[] rows(BossHighscorePanel panel)
	{
		return descendants(panel).stream()
			.filter(RowList.class::isInstance)
			.map(list -> ((Container) list).getComponents())
			.findFirst()
			.orElseThrow(AssertionError::new);
	}

	private static List<String> texts(Container container)
	{
		return descendants(container).stream()
			.filter(JLabel.class::isInstance)
			.map(label -> ((JLabel) label).getText())
			.collect(Collectors.toList());
	}

	private static List<Component> descendants(Container container)
	{
		List<Component> found = new ArrayList<>();
		for (Component child : container.getComponents())
		{
			found.add(child);
			if (child instanceof Container)
			{
				found.addAll(descendants((Container) child));
			}
		}
		return found;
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
