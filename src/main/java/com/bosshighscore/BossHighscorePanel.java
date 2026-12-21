package com.bosshighscore;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.image.BufferedImage;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.IconTextField;
import net.runelite.client.util.ImageUtil;

/**
 * Lays out the title, search box, player card and the Friends / History tabs, and keeps track of what is selected
 * and open. Rows, details and the card build themselves. Only touch it on the Swing thread.
 */
class BossHighscorePanel extends PluginPanel
{
	private static final String FRIENDS = "Friends";
	private static final String HISTORY = "History";

	private final PanelTheme theme;
	private final PanelActions actions;
	private final PanelLabels labels;
	private final PlayerCard card;
	private final PlayerRow rows;
	private final PlayerDetails details;

	private final IconTextField searchField = new IconTextField();
	private final JLabel statusLabel;
	private final JLabel progressLabel;
	private final JPanel messages = new JPanel(new BorderLayout(0, 2));
	private final RowList friendsList = new RowList();
	private final RowList historyList = new RowList();
	private final JLabel friendsCount;
	private final JLabel historyCount;
	private final JButton friendsTab;
	private final JButton historyTab;
	private final CardLayout tabCards = new CardLayout();
	private final JPanel tabContent = new JPanel(tabCards);

	private PanelState state = PanelState.EMPTY;
	// Who the card shows; null for yourself
	private String selectedName;
	// A lookup from another world's hiscores, shown on the card but not in the lists; null otherwise
	private PlayerTotals unsaved;
	private String expandedName;
	private GainPeriod period = GainPeriod.TODAY;
	private boolean includeWithoutKills;

	BossHighscorePanel(PanelActions actions, PanelTheme theme, BossIcons icons)
	{
		this.actions = actions;
		this.theme = theme;
		this.labels = new PanelLabels(theme, icons);
		this.card = new PlayerCard(theme, labels, this::showSelf);
		this.rows = new PlayerRow(theme, labels, actions);
		this.details = new PlayerDetails(theme, labels);
		this.statusLabel = labels.small("", theme.accent);
		this.progressLabel = labels.small("", theme.muted);
		this.friendsCount = labels.small(" ", theme.muted);
		this.historyCount = labels.small(" ", theme.muted);
		this.friendsTab = theme.button(FRIENDS);
		this.historyTab = theme.button(HISTORY);

		setLayout(new BorderLayout(0, 8));
		setBorder(new EmptyBorder(10, 10, 10, 10));
		setBackground(theme.background);
		add(createHeader(), BorderLayout.NORTH);
		add(createTabs(), BorderLayout.CENTER);
		showMessages();
		rebuild();
	}

	void render(PanelState state)
	{
		this.state = state;
		rebuild();
	}

	/** Shows the player in the tab they belong to: Friends for friends, History for everyone else. */
	void select(String name, boolean friend)
	{
		unsaved = null;
		selectedName = name;
		expandedName = name;
		period = GainPeriod.TODAY;
		showTab(friend ? FRIENDS : HISTORY);
		rebuild();
	}

	/** For a lookup from another world's hiscores: shown on the card, not added to a list. */
	void showUnsaved(PlayerTotals totals)
	{
		unsaved = totals;
		rebuild();
	}

	/** For a searched player without boss kills: shown on the card only. */
	void showWithoutKills(String name)
	{
		unsaved = null;
		selectedName = name;
		expandedName = null;
		rebuild();
	}

	/** What came of the last search; empty for nothing to say. */
	void setStatus(String text)
	{
		statusLabel.setText(text);
		showMessages();
	}

	/** How far the friends refresh is; empty when none is running. */
	void setProgress(String text)
	{
		progressLabel.setText(text);
		showMessages();
	}

	// BorderLayout leaves hidden lines out entirely
	private void showMessages()
	{
		statusLabel.setVisible(!statusLabel.getText().isEmpty());
		progressLabel.setVisible(!progressLabel.getText().isEmpty());
		messages.setVisible(statusLabel.isVisible() || progressLabel.isVisible());
		revalidate();
	}

	private JPanel createHeader()
	{
		searchField.setIcon(IconTextField.Icon.SEARCH);
		searchField.setPreferredSize(new Dimension(PluginPanel.PANEL_WIDTH - 20, 30));
		// Panel colour, not the inset one: in the RuneLite look the inset matches the background and the box would vanish
		searchField.setBackground(theme.panel);
		searchField.setHoverBackgroundColor(theme.rowAlt);
		searchField.setBorder(theme.sunken(0));
		searchField.setToolTipText("Look up any player, then press Enter");
		searchField.addActionListener(e ->
		{
			actions.search(searchField.getText());
			searchField.setText("");
		});

		JPanel stack = new JPanel(new DynamicGridLayout(0, 1, 0, 6));
		stack.setOpaque(false);
		stack.add(createTitle());
		stack.add(searchField);
		stack.add(card);

		messages.setOpaque(false);
		messages.add(statusLabel, BorderLayout.NORTH);
		messages.add(progressLabel, BorderLayout.SOUTH);

		JPanel header = new JPanel(new BorderLayout(0, 6));
		header.setOpaque(false);
		header.add(stack, BorderLayout.NORTH);
		header.add(messages, BorderLayout.SOUTH);
		return header;
	}

	private JLabel createTitle()
	{
		BufferedImage icon = ImageUtil.loadImageResource(BossHighscorePanel.class, "icon.png");
		JLabel title = new JLabel("Total Boss KC", new ImageIcon(icon), SwingConstants.CENTER);
		title.setFont(theme.fonts.title);
		title.setForeground(theme.accent);
		title.setOpaque(true);
		title.setBackground(theme.panel);
		title.setBorder(theme.raised(4));
		return title;
	}

	private JPanel createTabs()
	{
		JButton refreshButton = theme.button("Refresh");
		refreshButton.setToolTipText("Look up all your friends again");
		refreshButton.addActionListener(e -> actions.refreshFriends());
		JButton clearButton = theme.button("Clear history");
		ClickTwice.install(clearButton, "Click again to clear", actions::clearHistory);

		JCheckBox withoutKills = new JCheckBox("Show friends without kills");
		withoutKills.setOpaque(false);
		withoutKills.setFont(theme.fonts.small);
		withoutKills.setForeground(theme.pale);
		withoutKills.addActionListener(e ->
		{
			includeWithoutKills = withoutKills.isSelected();
			rebuild();
		});

		tabContent.setOpaque(false);
		tabContent.add(tab(bar(friendsCount, refreshButton), friendsList, withoutKills), FRIENDS);
		tabContent.add(tab(bar(historyCount, clearButton), historyList, null), HISTORY);

		friendsTab.addActionListener(e -> showTab(FRIENDS));
		historyTab.addActionListener(e -> showTab(HISTORY));
		JPanel tabButtons = new JPanel(new GridLayout(1, 2, 3, 0));
		tabButtons.setOpaque(false);
		tabButtons.add(friendsTab);
		tabButtons.add(historyTab);
		showTab(FRIENDS);

		JPanel tabs = new JPanel(new BorderLayout(0, 6));
		tabs.setOpaque(false);
		tabs.add(tabButtons, BorderLayout.NORTH);
		tabs.add(tabContent, BorderLayout.CENTER);
		return tabs;
	}

	private static JPanel bar(JLabel count, JButton action)
	{
		JPanel bar = new JPanel(new BorderLayout(6, 0));
		bar.setOpaque(false);
		bar.add(count, BorderLayout.CENTER);
		bar.add(action, BorderLayout.EAST);
		return bar;
	}

	/** @param footer shown under the list, or null */
	private JPanel tab(JPanel bar, JPanel list, JCheckBox footer)
	{
		JPanel inset = new JPanel(new BorderLayout());
		inset.setBackground(theme.inset);
		inset.setBorder(theme.sunken(0));
		inset.add(list, BorderLayout.NORTH);

		JPanel content = new JPanel(new BorderLayout(0, 6));
		content.setOpaque(false);
		content.add(bar, BorderLayout.NORTH);
		content.add(inset, BorderLayout.CENTER);
		if (footer != null)
		{
			content.add(footer, BorderLayout.SOUTH);
		}
		return content;
	}

	private void showTab(String tab)
	{
		tabCards.show(tabContent, tab);
		theme.styleTab(friendsTab, FRIENDS.equals(tab));
		theme.styleTab(historyTab, HISTORY.equals(tab));
	}

	void showSelf()
	{
		unsaved = null;
		selectedName = null;
		expandedName = null;
		showTab(FRIENDS);
		rebuild();
	}

	private void rebuild()
	{
		fillList(friendsList, state.getFriends(),
			includeWithoutKills ? state.getFriendsWithoutKills() : Collections.emptyList(), false,
			"Log in to load your friends list");
		fillList(historyList, state.getHistory(), Collections.emptyList(), true,
			"Search a name above or use Boss lookup");
		friendsCount.setText(state.getFriends().size() + " friends, by total KC");
		historyCount.setText(state.getHistory().size() + " searched");
		showCard();
		revalidate();
		repaint();
	}

	private void showCard()
	{
		String name = unsaved != null ? unsaved.getName() : selectedName != null ? selectedName : state.getSelf();
		PlayerTotals player = unsaved != null ? unsaved : name == null ? null : state.findPlayer(name);
		if (name == null)
		{
			card.show("Search a player", " ", "Total boss kills", null, false);
			return;
		}

		// Searched players without boss kills aren't in either list, but the card should still match the search
		int total = player == null ? 0 : player.totalKills(state.getCategories());
		String topBoss = player == null ? null : player.topBosses(1, state.getCategories()).stream()
			.map(BossKills::getBoss)
			.findFirst()
			.orElse(null);
		boolean someoneElse = state.getSelf() != null && !state.isSelf(name);
		// Your rank and gains are from the normal hiscores, so they don't belong next to another hiscores' total
		String info = unsaved != null ? "Total boss kills" : cardInfo(name);
		card.show(state.isSelf(name) ? name + " (me)" : name, PanelFormat.kills(total), info, topBoss,
			someoneElse || unsaved != null);
	}

	private String cardInfo(String name)
	{
		int rank = state.friendRank(name);
		String place = rank > 0 ? "#" + rank + " of " + state.getFriends().size() + " friends" : "Total boss kills";
		int today = state.gain(name, GainPeriod.TODAY, LocalDate.now(), ZoneId.systemDefault());
		return today > 0 ? place + ", " + PanelFormat.gain(today) + " today" : place;
	}

	private void fillList(RowList list, List<PlayerTotals> ranked, List<PlayerTotals> unranked, boolean removable,
		String emptyHint)
	{
		List<RowList.Row> listRows = new ArrayList<>();
		for (PlayerTotals player : ranked)
		{
			int index = listRows.size();
			listRows.add(row(player, String.valueOf(index + 1), index, removable));
		}
		for (PlayerTotals player : unranked)
		{
			listRows.add(row(player, "", listRows.size(), removable));
		}

		if (listRows.isEmpty())
		{
			JLabel hint = labels.small(emptyHint, theme.muted);
			hint.setBorder(new EmptyBorder(8, 8, 8, 8));
			list.showHint(hint);
			return;
		}
		list.showRows(listRows);
	}

	private RowList.Row row(PlayerTotals player, String rank, int index, boolean removable)
	{
		// Alternating rows, like the hiscores table
		Color background = index % 2 == 0 ? theme.panel : theme.rowAlt;
		String name = player.getName();
		PlayerGains gains = state.getGains().get(PlayerStore.key(name));
		boolean open = name.equalsIgnoreCase(expandedName);
		// Everything the row's look depends on: it's only built again when one of these changes
		List<Object> content = Arrays.asList(player, gains, rank, background, state.isSelf(name), state.getCategories(),
			LocalDate.now(), open ? period : null, open ? state.getTopBossCount() : null);
		return new RowList.Row(name, content, () -> rows.create(player, rank, background, removable, state,
			open ? details.create(player, gains, period, state, this::choosePeriod) : null, () -> toggle(name)));
	}

	private void choosePeriod(GainPeriod chosen)
	{
		period = chosen;
		rebuild();
	}

	private void toggle(String name)
	{
		unsaved = null;
		expandedName = name.equalsIgnoreCase(expandedName) ? null : name;
		period = GainPeriod.TODAY;
		selectedName = name;
		rebuild();
	}
}
