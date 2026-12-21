package com.bosshighscore;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.SwingUtilities;

/** Builds what the panel shows from the saved data and config, and hands it to the panel on the Swing thread. */
@Singleton
class PanelPresenter
{
	private final PlayerStore store;
	private final BossHighscoreConfig config;
	private BossHighscorePanel panel;

	@Inject
	PanelPresenter(PlayerStore store, BossHighscoreConfig config)
	{
		this.store = store;
		this.config = config;
	}

	void attach(BossHighscorePanel panel)
	{
		this.panel = panel;
	}

	void render()
	{
		Set<BossCategory> categories = countedCategories();
		List<PlayerTotals> friends = store.friends();
		PanelState state = new PanelState(
			Leaderboard.top(friends, categories, Integer.MAX_VALUE),
			Leaderboard.top(store.history(), categories, Integer.MAX_VALUE),
			store.gains(),
			config.topBossCount(),
			categories,
			store.self(),
			Leaderboard.withoutKills(friends, categories));
		SwingUtilities.invokeLater(() -> panel.render(state));
	}

	/** What came of the last search. */
	void setStatus(String text)
	{
		SwingUtilities.invokeLater(() -> panel.setStatus(text));
	}

	/** How far the friends refresh is; has its own line, so it doesn't replace search messages. */
	void setProgress(String text)
	{
		SwingUtilities.invokeLater(() -> panel.setProgress(text));
	}

	void showSelf()
	{
		SwingUtilities.invokeLater(() -> panel.showSelf());
	}

	void select(String name, boolean friend)
	{
		SwingUtilities.invokeLater(() -> panel.select(name, friend));
	}

	/** A lookup from another world's hiscores: shown on the card only. */
	void showUnsaved(PlayerTotals totals)
	{
		SwingUtilities.invokeLater(() -> panel.showUnsaved(totals));
	}

	void showWithoutKills(String name)
	{
		SwingUtilities.invokeLater(() -> panel.showWithoutKills(name));
	}

	private Set<BossCategory> countedCategories()
	{
		Set<BossCategory> categories = EnumSet.noneOf(BossCategory.class);
		if (config.includePvm())
		{
			categories.add(BossCategory.PVM);
		}
		if (config.includeSkilling())
		{
			categories.add(BossCategory.SKILLING);
		}
		if (config.includeRaids())
		{
			categories.add(BossCategory.RAIDS);
		}
		return categories;
	}
}
