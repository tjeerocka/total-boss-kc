package com.bosshighscore;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.LayoutManager;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.ZoneId;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/**
 * One player in a list: rank, top-boss sprite, name and update time, total and kills today, and an arrow. Left-click
 * opens it, right-click offers refresh (and remove, in History).
 */
final class PlayerRow
{
	private static final int HEIGHT = 35;
	private static final int RANK_WIDTH = 18;
	private static final int MARK_WIDTH = 2;

	private final PanelTheme theme;
	private final PanelLabels labels;
	private final PanelActions actions;

	PlayerRow(PanelTheme theme, PanelLabels labels, PanelActions actions)
	{
		this.theme = theme;
		this.labels = labels;
		this.actions = actions;
	}

	/**
	 * @param rank empty for players without a rank
	 * @param details what opens under the row, or null while it's closed
	 */
	JPanel create(PlayerTotals player, String rank, Color background, boolean removable, PanelState state,
		JPanel details, Runnable toggle)
	{
		boolean open = details != null;
		boolean self = state.isSelf(player.getName());

		JPanel header = new FixedHeightPanel(new BorderLayout(5, 0), HEIGHT);
		header.setOpaque(true);
		header.setBackground(open ? theme.selected : background);
		// A coloured edge marks the open row (accent) and your own row (gain); the others keep the space free
		Color mark = open ? theme.accent : self ? theme.gain : background;
		header.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createMatteBorder(0, MARK_WIDTH, 0, 0, mark),
			BorderFactory.createEmptyBorder(0, 0, 0, 5)));
		header.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		// Only on the header: a tooltip on a part inside it makes that part swallow the clicks
		header.setToolTipText(player.getName() + ": click for gains and top bosses, right-click to refresh");
		header.add(rankAndIcon(player, rank, state), BorderLayout.WEST);
		header.add(nameAndAge(player, self), BorderLayout.CENTER);
		header.add(totalAndArrow(player, state, open), BorderLayout.EAST);
		header.addMouseListener(clicks(player.getName(), removable, toggle));

		JPanel row = new JPanel(new BorderLayout());
		row.setOpaque(false);
		row.add(header, BorderLayout.NORTH);
		if (open)
		{
			row.add(details, BorderLayout.CENTER);
		}
		return row;
	}

	private JPanel rankAndIcon(PlayerTotals player, String rank, PanelState state)
	{
		JLabel rankLabel = labels.small(rank, theme.accent);
		rankLabel.setHorizontalAlignment(SwingConstants.CENTER);
		rankLabel.setPreferredSize(new Dimension(RANK_WIDTH, 0));

		JLabel icon = new JLabel();
		labels.icon(icon, topBoss(player, state));

		JPanel panel = new JPanel(new BorderLayout(3, 0));
		panel.setOpaque(false);
		panel.add(rankLabel, BorderLayout.WEST);
		panel.add(icon, BorderLayout.CENTER);
		return panel;
	}

	private JPanel nameAndAge(PlayerTotals player, boolean self)
	{
		String name = self ? player.getName() + " (me)" : player.getName();
		return twoLines(labels.regular(name, self ? theme.gain : theme.pale),
			labels.small(PanelFormat.updated(player.getUpdatedMillis(), ZoneId.systemDefault()), theme.muted));
	}

	private JPanel totalAndArrow(PlayerTotals player, PanelState state, boolean open)
	{
		int today = state.gain(player.getName(), GainPeriod.TODAY, LocalDate.now(), ZoneId.systemDefault());
		JLabel todayLabel = labels.small(today > 0 ? PanelFormat.gain(today) + " today" : " ", theme.gain);
		todayLabel.setHorizontalAlignment(SwingConstants.RIGHT);

		JLabel arrow = new JLabel(new ChevronIcon(open ? theme.accent : theme.muted, open));

		JPanel panel = new JPanel(new BorderLayout(4, 0));
		panel.setOpaque(false);
		panel.add(twoLines(labels.count(PanelFormat.kills(player.totalKills(state.getCategories()))), todayLabel),
			BorderLayout.CENTER);
		panel.add(arrow, BorderLayout.EAST);
		return panel;
	}

	private static String topBoss(PlayerTotals player, PanelState state)
	{
		return player.topBosses(1, state.getCategories()).stream()
			.map(BossKills::getBoss)
			.findFirst()
			.orElse(null);
	}

	/**
	 * Fixes only the height. RuneLite's DynamicGridLayout scales each row by its preferred width, so a preferred width
	 * of 0 would lay the row out 0 px wide.
	 */
	private static final class FixedHeightPanel extends JPanel
	{
		private final int height;

		FixedHeightPanel(LayoutManager layout, int height)
		{
			super(layout);
			this.height = height;
		}

		@Override
		public Dimension getPreferredSize()
		{
			return new Dimension(super.getPreferredSize().width, height);
		}
	}

	private static JPanel twoLines(JLabel top, JLabel bottom)
	{
		JPanel panel = new JPanel(new GridLayout(2, 1));
		panel.setOpaque(false);
		panel.add(top);
		panel.add(bottom);
		return panel;
	}

	private MouseAdapter clicks(String name, boolean removable, Runnable toggle)
	{
		return new MouseAdapter()
		{
			@Override
			public void mouseClicked(MouseEvent e)
			{
				if (SwingUtilities.isLeftMouseButton(e))
				{
					toggle.run();
				}
				else if (SwingUtilities.isRightMouseButton(e))
				{
					menu(name, removable).show(e.getComponent(), e.getX(), e.getY());
				}
			}
		};
	}

	private JPopupMenu menu(String name, boolean removable)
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
}
