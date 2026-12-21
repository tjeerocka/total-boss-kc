package com.bosshighscore;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.Friend;
import net.runelite.api.NameableContainer;
import net.runelite.api.Player;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.util.Text;

/** Keeps friends' kills up to date: once the friends list has loaded after login, on request, and at midnight. */
@Singleton
class FriendsRefresher
{
	// Friends without any boss on the hiscores rarely change, so they're looked up less often to save requests
	private static final Duration NO_KILLS_REFRESH = Duration.ofDays(2);

	private final Client client;
	private final ClientThread clientThread;
	private final ScheduledExecutorService executor;
	private final PlayerStore store;
	private final BossLookupService lookups;
	private final BossHighscoreConfig config;
	private final PanelPresenter presenter;
	private final NameChanges nameChanges;

	private final RefreshProgress progress = new RefreshProgress();

	// Set while waiting for the friends list to finish loading after login, null otherwise
	private FriendListLoad friendListLoad;
	private boolean refreshedThisLogin;
	private ScheduledFuture<?> midnightRefresh;

	@Inject
	FriendsRefresher(Client client, ClientThread clientThread, ScheduledExecutorService executor, PlayerStore store,
		BossLookupService lookups, BossHighscoreConfig config, PanelPresenter presenter, NameChanges nameChanges)
	{
		this.client = client;
		this.clientThread = clientThread;
		this.executor = executor;
		this.store = store;
		this.lookups = lookups;
		this.config = config;
		this.presenter = presenter;
		this.nameChanges = nameChanges;
	}

	/** Waits for the next game ticks to refresh, so it also works when you're already logged in. */
	void start()
	{
		scheduleMidnightRefresh();
		clientThread.invokeLater(() -> friendListLoad = new FriendListLoad());
	}

	void stop()
	{
		if (midnightRefresh != null)
		{
			midnightRefresh.cancel(false);
		}
		refreshedThisLogin = false;
		friendListLoad = null;
		lookups.cancelBatches();
		progress.reset();
		presenter.setProgress("");
	}

	void onLoginScreen()
	{
		refreshedThisLogin = false;
	}

	/** LOGGED_IN also fires after every loading screen, so this only starts waiting once per login. */
	void onLoggedIn()
	{
		if (!refreshedThisLogin)
		{
			refreshedThisLogin = true;
			friendListLoad = new FriendListLoad();
		}
	}

	void onGameTick()
	{
		if (friendListLoad == null)
		{
			return;
		}

		NameableContainer<Friend> container = client.getFriendContainer();
		if (friendListLoad.tick(container == null ? -1 : container.getCount()))
		{
			friendListLoad = null;
			refresh(false);
		}
	}

	void refreshNow()
	{
		clientThread.invokeLater(() -> refresh(true));
	}

	/** Runs on the client thread. Without force, only friends whose kills are due for a lookup are looked up. */
	private void refresh(boolean force)
	{
		List<String> names = readFriendNames();
		if (names.isEmpty())
		{
			presenter.setProgress("Log in to refresh your friends");
			return;
		}
		nameChanges.carryOver(names);
		store.setFriends(names);

		long now = System.currentTimeMillis();
		Duration maxAge = Duration.ofHours(config.refreshHours());
		List<String> due = names.stream()
			.filter(name -> force || isDue(store.get(name), now, maxAge) || store.lacksBossDetail(name))
			.collect(Collectors.toList());
		lookUpAll(due, store::put);
		presenter.render();
	}

	/** Looks the players up one per second, saves each with {@code save}, and shows how far along it is. */
	private void lookUpAll(List<String> names, Consumer<PlayerTotals> save)
	{
		progress.add(names.size());
		for (String name : names)
		{
			boolean queued = lookups.lookupBatch(name, totals ->
			{
				save.accept(totals);
				presenter.render();
				finishedOne();
			}, missing -> finishedOne());
			if (!queued)
			{
				progress.removeOne();
			}
		}
		presenter.setProgress(progress.status());
	}

	private void finishedOne()
	{
		progress.finishOne();
		presenter.setProgress(progress.status());
	}

	private void scheduleMidnightRefresh()
	{
		long delayMillis = MidnightTiming.untilNextMidnight(ZonedDateTime.now()).toMillis();
		midnightRefresh = executor.schedule(this::refreshAtMidnight, delayMillis, TimeUnit.MILLISECONDS);
	}

	/**
	 * Starts the new day for every friend: each lookup becomes their starting point for today. Uses the saved friends
	 * list, so it also works while logged out, as long as RuneLite is open.
	 */
	private void refreshAtMidnight()
	{
		long now = System.currentTimeMillis();
		List<String> due = store.friendNames().stream()
			.filter(name -> isDue(store.get(name), now, Duration.ZERO))
			.collect(Collectors.toList());
		lookUpAll(due, store::putAtMidnight);
		scheduleMidnightRefresh();
	}

	/** Friends without boss kills wait {@link #NO_KILLS_REFRESH}; everyone else waits {@code maxAge}. */
	private static boolean isDue(PlayerTotals known, long now, Duration maxAge)
	{
		if (known == null)
		{
			return true;
		}
		return known.isStale(now, known.hasBossKills() ? maxAge : NO_KILLS_REFRESH);
	}

	/** You plus your friends list, or empty while it hasn't loaded. */
	private List<String> readFriendNames()
	{
		List<String> names = new ArrayList<>();
		NameableContainer<Friend> container = client.getFriendContainer();
		if (container == null)
		{
			return names;
		}

		Player localPlayer = client.getLocalPlayer();
		if (localPlayer != null && localPlayer.getName() != null)
		{
			names.add(Text.toJagexName(localPlayer.getName()));
		}
		for (Friend friend : container.getMembers())
		{
			names.add(Text.toJagexName(friend.getName()));
		}
		return names;
	}
}
