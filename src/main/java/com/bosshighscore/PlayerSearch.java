package com.bosshighscore;

import java.time.Duration;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.client.hiscore.HiscoreEndpoint;
import net.runelite.client.util.Text;

/**
 * Searching a player (search box, Boss lookup, right-click Refresh) and the search history. On a world with its own
 * hiscores (Leagues, Deadman, ...) it looks there instead, and shows the result without saving it, so those kills
 * never mix with the normal hiscores' History and gains.
 */
@Singleton
class PlayerSearch
{
	// A player searched again within this time is shown from the saved lookup instead of asking the hiscores again
	private static final Duration SEARCH_COOLDOWN = Duration.ofMinutes(1);

	private final PlayerStore store;
	private final BossLookupService lookups;
	private final SearchCountdown searchCountdown;
	private final PanelPresenter presenter;
	private final Client client;

	@Inject
	PlayerSearch(PlayerStore store, BossLookupService lookups, SearchCountdown searchCountdown, PanelPresenter presenter,
		Client client)
	{
		this.client = client;
		this.store = store;
		this.lookups = lookups;
		this.searchCountdown = searchCountdown;
		this.presenter = presenter;
	}

	void search(String typedName)
	{
		String name = Text.toJagexName(typedName.trim());
		if (name.isEmpty())
		{
			return;
		}
		HiscoreEndpoint hiscores = currentHiscores();
		if (hiscores != HiscoreEndpoint.NORMAL)
		{
			lookUpWithoutSaving(name, hiscores);
			return;
		}

		// Searched before: show the saved kills straight away, the lookup below refreshes them
		PlayerTotals saved = store.get(name);
		if (saved != null && saved.hasBossKills())
		{
			showSearched(saved);
		}
		if (saved != null && !saved.isStale(System.currentTimeMillis(), SEARCH_COOLDOWN))
		{
			if (saved.hasBossKills())
			{
				presenter.setStatus("");
			}
			else
			{
				showWithoutKills(name);
			}
			return;
		}

		refresh(name);
	}

	/**
	 * Asks the normal hiscores now, skipping the saved result; waits out the cooldown first if needed. Used for the
	 * panel's right-click Refresh too, which is about saved players, so always the normal hiscores.
	 */
	void refresh(String name)
	{
		// Set before starting, so a fast result can't be overwritten by it
		presenter.setStatus("Looking up " + name + "...");
		boolean started = lookups.lookupSearch(name, HiscoreEndpoint.NORMAL, totals ->
		{
			store.put(totals);
			if (totals.hasBossKills())
			{
				showSearched(totals);
				presenter.setStatus("");
			}
			else
			{
				showWithoutKills(name);
			}
		}, missing -> presenter.setStatus("No hiscores found for " + missing));

		if (!started)
		{
			searchCountdown.searchAfterCooldown(name, presenter::setStatus, this::refresh);
		}
	}

	private void lookUpWithoutSaving(String name, HiscoreEndpoint hiscores)
	{
		String label = hiscores.getName() + " hiscores";
		presenter.setStatus("Looking up " + name + " on the " + label + "...");
		boolean started = lookups.lookupSearch(name, hiscores, totals ->
		{
			presenter.setStatus(label + ", not saved");
			presenter.showUnsaved(totals);
		}, missing -> presenter.setStatus("No " + label + " found for " + missing));

		if (!started)
		{
			searchCountdown.searchAfterCooldown(name, presenter::setStatus, waited -> lookUpWithoutSaving(waited, hiscores));
		}
	}

	/** The hiscores of the world you're on: Leagues on a Leagues world, normal on a normal world or when logged out. */
	private HiscoreEndpoint currentHiscores()
	{
		return HiscoreEndpoint.fromWorldTypes(client.getWorldType());
	}

	void removeFromHistory(String name)
	{
		store.removeFromHistory(name);
		presenter.render();
	}

	void clearHistory()
	{
		store.clearHistory();
		presenter.render();
	}

	void stop()
	{
		searchCountdown.stop();
	}

	private void showSearched(PlayerTotals totals)
	{
		String name = totals.getName();
		boolean friend = store.isFriend(name);
		if (!friend)
		{
			store.addToHistory(name);
		}
		presenter.render();
		presenter.select(name, friend);
	}

	private void showWithoutKills(String name)
	{
		presenter.setStatus(name + " has no boss kills on the hiscores");
		presenter.showWithoutKills(name);
	}
}
