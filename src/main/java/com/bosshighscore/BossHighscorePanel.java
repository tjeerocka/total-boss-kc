package com.bosshighscore;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.IconTextField;
import net.runelite.client.util.ImageUtil;

/**
 * Search box, selected player card and the Friends / History lists, in the look of a {@link PanelTheme}. Only touch
 * it on the Swing thread.
 */
class BossHighscorePanel extends PluginPanel
{
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM");

	private final IconTextField searchField = new IconTextField();
	private final JLabel selectedNameLabel = new JLabel();
	private final JLabel selectedTotalLabel = new JLabel();
	private final JLabel statusLabel = new JLabel(" ");
	// Rank among friends and kills today of the player on the card
	private JLabel cardInfoLabel;
	private final JPanel friendsList = createListPanel();
	private final JPanel historyList = createListPanel();

	private static final String FRIENDS = "Friends";
	private static final String HISTORY = "History";

	private final PanelTheme theme;
	private final BossIcons icons;
	private final JButton friendsTab;
	private final JButton historyTab;
	private final CardLayout tabCards = new CardLayout();
	private final JPanel tabContent = new JPanel(tabCards);

	private final PanelActions actions;

	private PanelState state = PanelState.EMPTY;
	private String selectedName;
	// A lookup from another world's hiscores, shown on the card but not in the lists; null otherwise
	private PlayerTotals unsaved;
	private String expandedName;
	// The gains period whose per-boss list is open under the expanded player, or null
	private GainPeriod openPeriod;

	BossHighscorePanel(PanelActions actions, PanelTheme theme, BossIcons icons)
	{
		this.actions = actions;
		this.theme = theme;
		this.icons = icons;
		this.friendsTab = theme.button(FRIENDS);
		this.historyTab = theme.button(HISTORY);
		setLayout(new BorderLayout(0, 8));
		setBorder(new EmptyBorder(10, 10, 10, 10));
		setBackground(theme.background);

		add(createHeader(), BorderLayout.NORTH);
		add(createTabs(), BorderLayout.CENTER);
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
		showTab(friend ? FRIENDS : HISTORY);
		rebuild();
	}

	/** For a searched player without boss kills: shown on the card, not added to a list. */
	void showUnsaved(PlayerTotals totals)
	{
		unsaved = totals;
		rebuild();
	}

	void showWithoutKills(String name)
	{
		unsaved = null;
		selectedName = name;
		expandedName = null;
		rebuild();
	}

	void setStatus(String text)
	{
		statusLabel.setText(text.isEmpty() ? " " : text);
	}

	private JPanel createHeader()
	{
		searchField.setIcon(IconTextField.Icon.SEARCH);
		searchField.setPreferredSize(new Dimension(PluginPanel.PANEL_WIDTH - 20, 30));
		// Panel colour, not the inset one: in the RuneLite look the inset matches the background and the box would vanish
		searchField.setBackground(theme.panel);
		searchField.setHoverBackgroundColor(theme.rowAlt);
		searchField.setBorder(theme.sunken(0));
		searchField.addActionListener(e ->
		{
			actions.search(searchField.getText());
			searchField.setText("");
		});

		cardInfoLabel = smallLabel(" ", theme.accent);
		selectedNameLabel.setForeground(Color.WHITE);
		selectedNameLabel.setFont(theme.fonts.regular);
		selectedTotalLabel.setForeground(theme.count);
		selectedTotalLabel.setFont(theme.fonts.cardTotal);

		JPanel card = new JPanel(new BorderLayout(0, 2));
		card.setBackground(theme.panel);
		card.setBorder(theme.card(6));
		card.add(cardInfoLabel, BorderLayout.NORTH);
		card.add(selectedNameLabel, BorderLayout.WEST);
		card.add(selectedTotalLabel, BorderLayout.EAST);

		statusLabel.setFont(theme.fonts.small);
		statusLabel.setForeground(theme.muted);

		JPanel searchAndCard = new JPanel(new BorderLayout(0, 6));
		searchAndCard.setOpaque(false);
		searchAndCard.add(searchField, BorderLayout.NORTH);
		searchAndCard.add(card, BorderLayout.CENTER);
		searchAndCard.add(statusLabel, BorderLayout.SOUTH);

		JPanel header = new JPanel(new BorderLayout(0, 8));
		header.setOpaque(false);
		header.add(createTitle(), BorderLayout.NORTH);
		header.add(searchAndCard, BorderLayout.CENTER);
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
		JButton refreshButton = theme.button("Refresh friends");
		refreshButton.addActionListener(e -> actions.refreshFriends());
		JButton clearButton = theme.button("Clear history");
		ClickTwice.install(clearButton, "Click again to clear", actions::clearHistory);

		tabContent.setOpaque(false);
		tabContent.add(listWithButton(friendsList, refreshButton), FRIENDS);
		tabContent.add(listWithButton(historyList, clearButton), HISTORY);

		friendsTab.addActionListener(e -> showTab(FRIENDS));
		historyTab.addActionListener(e -> showTab(HISTORY));
		JPanel tabButtons = new JPanel(new GridLayout(1, 2, 4, 0));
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

	private JPanel listWithButton(JPanel list, JButton button)
	{
		JPanel inset = new JPanel(new BorderLayout());
		inset.setBackground(theme.inset);
		inset.setBorder(theme.sunken(0));
		inset.add(list, BorderLayout.NORTH);

		JPanel content = new JPanel(new BorderLayout(0, 6));
		content.setOpaque(false);
		content.add(inset, BorderLayout.CENTER);
		content.add(button, BorderLayout.SOUTH);
		return content;
	}

	private void showTab(String tab)
	{
		tabCards.show(tabContent, tab);
		theme.styleTab(friendsTab, FRIENDS.equals(tab));
		theme.styleTab(historyTab, HISTORY.equals(tab));
	}

	private void rebuild()
	{
		fillList(friendsList, state.getFriends(), false, "Log in to load your friends list");
		fillList(historyList, state.getHistory(), true, "Search a name above or use Boss lookup");
		showSelected();
		revalidate();
		repaint();
	}

	private void showSelected()
	{
		cardInfoLabel.setText(cardInfo(unsaved != null ? unsaved.getName() : selectedName));
		if (unsaved != null)
		{
			selectedNameLabel.setText(unsaved.getName());
			selectedTotalLabel.setText(formatKills(unsaved.totalKills(state.getCategories())));
			return;
		}

		PlayerTotals selected = state.findPlayer(selectedName);

		if (selected != null)
		{
			selectedNameLabel.setText(selected.getName());
			selectedTotalLabel.setText(formatKills(selected.totalKills(state.getCategories())));
		}
		else
		{
			// Searched players without boss kills aren't in either list, but the card should still match the search
			selectedNameLabel.setText(selectedName == null ? "Search a player" : selectedName);
			selectedTotalLabel.setText(selectedName == null ? "" : "0");
		}
	}

	private String cardInfo(String name)
	{
		if (name == null)
		{
			return "Total boss kills";
		}
		int rank = state.friendRank(name);
		String place = rank > 0 ? "#" + rank + " of " + state.getFriends().size() + " friends" : "Total boss kills";
		int today = gainToday(name);
		return today > 0 ? place + ", +" + formatKills(today) + " today" : place;
	}

	private int gainToday(String name)
	{
		return state.gain(name, GainPeriod.TODAY, LocalDate.now(), ZoneId.systemDefault());
	}

	private void fillList(JPanel list, List<PlayerTotals> players, boolean removable, String emptyHint)
	{
		list.removeAll();
		if (players.isEmpty())
		{
			JLabel hint = smallLabel(emptyHint, theme.muted);
			hint.setBorder(new EmptyBorder(6, 6, 6, 6));
			list.add(hint);
			return;
		}

		for (int i = 0; i < players.size(); i++)
		{
			// Alternating rows, like the hiscores table
			Color background = i % 2 == 0 ? theme.panel : theme.rowAlt;
			list.add(createRow(String.valueOf(i + 1), players.get(i), removable, background));
		}
	}

	private JPanel createRow(String rankText, PlayerTotals player, boolean removable, Color background)
	{
		JLabel rankLabel = smallLabel(rankText, theme.accent);
		rankLabel.setPreferredSize(new Dimension(16, 0));

		boolean isSelf = state.isSelf(player.getName());
		JLabel nameLabel = new JLabel(isSelf ? player.getName() + " (me)" : player.getName());
		nameLabel.setForeground(isSelf ? theme.gain : Color.WHITE);
		nameLabel.setFont(theme.fonts.regular);

		JPanel nameAndUpdated = new JPanel(new GridLayout(2, 1));
		nameAndUpdated.setOpaque(false);
		nameAndUpdated.add(nameLabel);
		nameAndUpdated.add(smallLabel(formatUpdated(player.getUpdatedMillis()), theme.muted));

		JLabel totalLabel = new JLabel(formatKills(player.totalKills(state.getCategories())), SwingConstants.RIGHT);
		totalLabel.setForeground(theme.count);
		totalLabel.setFont(theme.fonts.regular);

		int today = gainToday(player.getName());
		JLabel todayLabel = smallLabel(today > 0 ? "+" + formatKills(today) + " today" : " ", theme.gain);
		todayLabel.setHorizontalAlignment(SwingConstants.RIGHT);

		JPanel totalAndToday = new JPanel(new GridLayout(2, 1));
		totalAndToday.setOpaque(false);
		totalAndToday.add(totalLabel);
		totalAndToday.add(todayLabel);

		JPanel header = new JPanel(new BorderLayout(6, 0));
		header.setOpaque(false);
		header.setBorder(new EmptyBorder(4, 6, 4, 6));
		header.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		header.setToolTipText("Left-click for top bosses, right-click to refresh");
		header.add(rankLabel, BorderLayout.WEST);
		header.add(nameAndUpdated, BorderLayout.CENTER);
		header.add(totalAndToday, BorderLayout.EAST);
		header.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseClicked(MouseEvent e)
			{
				if (SwingUtilities.isLeftMouseButton(e))
				{
					toggle(player.getName());
				}
				else if (SwingUtilities.isRightMouseButton(e))
				{
					rowMenu(player.getName(), removable).show(e.getComponent(), e.getX(), e.getY());
				}
			}
		});

		JPanel row = new JPanel(new BorderLayout());
		row.setBackground(background);
		row.add(header, BorderLayout.NORTH);
		if (player.getName().equalsIgnoreCase(expandedName))
		{
			row.add(createDetails(player), BorderLayout.CENTER);
		}
		return row;
	}

	private JPanel createDetails(PlayerTotals player)
	{
		JPanel details = new JPanel(new BorderLayout(0, 6));
		details.setOpaque(false);
		details.setBorder(theme.details(0, 28, 6, 6));
		details.add(createBossList(player), BorderLayout.CENTER);

		// Gains first: what changed is usually why you open a player
		PlayerGains gains = state.getGains().get(PlayerStore.key(player.getName()));
		if (gains != null)
		{
			details.add(createGains(gains), BorderLayout.NORTH);
		}
		return details;
	}

	private JPanel createBossList(PlayerTotals player)
	{
		JPanel list = new JPanel(new GridLayout(0, 1, 0, 2));
		list.setOpaque(false);

		List<BossKills> topBosses = player.topBosses(state.getTopBossCount(), state.getCategories());
		for (BossKills boss : topBosses)
		{
			JPanel line = new JPanel(new BorderLayout(6, 0));
			line.setOpaque(false);
			line.add(bossLabel(boss.getBoss(), theme.accent), BorderLayout.CENTER);
			line.add(smallLabel(formatKills(boss.getKills()), Color.WHITE), BorderLayout.EAST);
			list.add(line);
		}
		return list;
	}

	private JPanel createGains(PlayerGains gains)
	{
		JPanel gainsPanel = new JPanel(new BorderLayout(0, 4));
		gainsPanel.setOpaque(false);
		if (openPeriod == null)
		{
			gainsPanel.add(createAllPeriods(gains), BorderLayout.NORTH);
			return gainsPanel;
		}

		// One period open: only its header and per-boss list, so they can't be mixed up with the other periods
		JPanel header = new JPanel(new BorderLayout(6, 0));
		header.setOpaque(false);
		header.add(clickable(smallLabel(openPeriod.getLabel(), theme.count), openPeriod), BorderLayout.WEST);
		header.add(clickable(gainLabel("Total ", gainFor(gains, openPeriod)), openPeriod), BorderLayout.EAST);
		gainsPanel.add(header, BorderLayout.NORTH);
		gainsPanel.add(createBreakdown(gains, openPeriod), BorderLayout.CENTER);
		return gainsPanel;
	}

	private JPanel createAllPeriods(PlayerGains gains)
	{
		JPanel grid = new JPanel(new GridLayout(2, GainPeriod.values().length, 4, 0));
		grid.setOpaque(false);
		for (GainPeriod period : GainPeriod.values())
		{
			grid.add(clickable(smallLabel(period.getLabel(), theme.accent), period));
		}
		for (GainPeriod period : GainPeriod.values())
		{
			grid.add(clickable(gainLabel("", gainFor(gains, period)), period));
		}
		return grid;
	}

	private int gainFor(PlayerGains gains, GainPeriod period)
	{
		return gains.gain(period, state.getCategories(), LocalDate.now(), ZoneId.systemDefault());
	}

	private JLabel gainLabel(String prefix, int gain)
	{
		Color color = gain > 0 ? theme.gain : theme.muted;
		return smallLabel(prefix + "+" + formatKills(gain), color);
	}

	/** Clicking a period opens its per-boss list; clicking it again closes it. */
	private JLabel clickable(JLabel label, GainPeriod period)
	{
		label.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		label.setToolTipText(period == openPeriod ? "Click to show all periods" : "Click for gains per boss");
		label.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseClicked(MouseEvent e)
			{
				openPeriod = period == openPeriod ? null : period;
				rebuild();
			}
		});
		return label;
	}

	private JPanel createBreakdown(PlayerGains gains, GainPeriod period)
	{
		JPanel list = new JPanel(new GridLayout(0, 1, 0, 2));
		list.setOpaque(false);

		GainBreakdown breakdown = gains.breakdown(period, state.getCategories(), LocalDate.now(), ZoneId.systemDefault());
		if (breakdown == null)
		{
			list.add(smallLabel("Per boss from the next lookups on", theme.muted));
			return list;
		}
		if (breakdown.getBosses().isEmpty() && breakdown.getUnknownKills() <= 0)
		{
			list.add(smallLabel("No boss kills in this period", theme.muted));
			return list;
		}
		for (BossKills boss : breakdown.getBosses())
		{
			list.add(breakdownLine(bossLabel(boss.getBoss(), theme.pale), boss.getKills()));
		}
		if (breakdown.getUnknownKills() > 0)
		{
			list.add(breakdownLine(smallLabel("Earlier, boss unknown", theme.pale), breakdown.getUnknownKills()));
		}
		return list;
	}

	private JLabel bossLabel(String name, Color color)
	{
		JLabel label = smallLabel(BossNames.shortName(name), color);
		label.setToolTipText(name);
		icons.addTo(label, name);
		return label;
	}

	private JPanel breakdownLine(JLabel label, int kills)
	{
		JPanel line = new JPanel(new BorderLayout(6, 0));
		line.setOpaque(false);
		line.add(label, BorderLayout.CENTER);
		line.add(gainLabel("", kills), BorderLayout.EAST);
		return line;
	}

	private JPopupMenu rowMenu(String name, boolean removable)
	{
		JPopupMenu menu = new JPopupMenu();
		JMenuItem refresh = new JMenuItem("Refresh");
		refresh.addActionListener(e -> actions.refreshPlayer(name));
		menu.add(refresh);

		if (removable)
		{
			JMenuItem remove = new JMenuItem("Remove from history");
			remove.addActionListener(e -> actions.removeFromHistory(name));
			menu.add(remove);
		}
		return menu;
	}

	private void toggle(String name)
	{
		unsaved = null;
		boolean wasExpanded = name.equalsIgnoreCase(expandedName);
		expandedName = wasExpanded ? null : name;
		openPeriod = null;
		selectedName = name;
		rebuild();
	}

	private static JPanel createListPanel()
	{
		JPanel list = new JPanel(new DynamicGridLayout(0, 1, 0, 0));
		list.setOpaque(false);
		return list;
	}

	private JLabel smallLabel(String text, Color color)
	{
		JLabel label = new JLabel(text);
		label.setFont(theme.fonts.small);
		label.setForeground(color);
		return label;
	}

	private static String formatKills(int kills)
	{
		return String.format("%,d", kills);
	}

	static String formatUpdated(long millis)
	{
		ZonedDateTime updated = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault());
		boolean today = updated.toLocalDate().equals(LocalDate.now());
		return "updated " + (today ? TIME : DATE).format(updated);
	}
}
