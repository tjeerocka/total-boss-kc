package com.bosshighscore;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.runelite.client.ui.DynamicGridLayout;

/** What opens under a player's row: gains with one tab per period, then their top bosses. */
final class PlayerDetails
{
	private final PanelTheme theme;
	private final PanelLabels labels;

	PlayerDetails(PanelTheme theme, PanelLabels labels)
	{
		this.theme = theme;
		this.labels = labels;
	}

	/**
	 * @param gains null when the player has no saved gains yet
	 * @param choosePeriod called with the period tab that was clicked
	 */
	JPanel create(PlayerTotals player, PlayerGains gains, GainPeriod period, PanelState state,
		Consumer<GainPeriod> choosePeriod)
	{
		JPanel details = new JPanel(new DynamicGridLayout(0, 1, 0, 3));
		details.setBackground(theme.inset);
		details.setOpaque(true);
		details.setBorder(theme.details(6, 12, 8, 8));

		List<BossKills> topBosses = player.topBosses(state.getTopBossCount(), state.getCategories());
		if (topBosses.isEmpty())
		{
			details.add(labels.small("No boss on the hiscores yet. Bosses show from 5 kills.", theme.muted));
			return details;
		}

		// Gains first: what changed is usually why you open a player
		if (gains != null)
		{
			details.add(labels.heading("Gains"));
			details.add(periodTabs(gains, period, state, choosePeriod));
			addBreakdown(details, gains, period, state);
		}

		details.add(labels.heading("Top bosses"));
		for (BossKills boss : topBosses)
		{
			details.add(line(labels.boss(boss.getBoss(), BossNames.shortName(boss.getBoss()), theme.pale),
				labels.count(PanelFormat.kills(boss.getKills()))));
		}
		return details;
	}

	private JPanel periodTabs(PlayerGains gains, GainPeriod selected, PanelState state,
		Consumer<GainPeriod> choosePeriod)
	{
		JPanel tabs = new JPanel(new GridLayout(1, GainPeriod.values().length, 2, 0));
		tabs.setOpaque(false);
		for (GainPeriod period : GainPeriod.values())
		{
			int gain = gains.gain(period, state.getCategories(), LocalDate.now(), ZoneId.systemDefault());
			JButton tab = theme.button(periodText(period, gain));
			tab.setFont(theme.fonts.small);
			tab.setToolTipText("Kills per boss for " + period.getLabel().toLowerCase());
			theme.styleTab(tab, period == selected);
			tab.addActionListener(e -> choosePeriod.accept(period));
			tabs.add(tab);
		}
		return tabs;
	}

	// Two lines in one button: Swing's HTML text, with the gain in the theme's gain colour
	private String periodText(GainPeriod period, int gain)
	{
		String color = String.format("#%06x", (gain > 0 ? theme.gain : theme.muted).getRGB() & 0xffffff);
		return "<html><center>" + period.getLabel() + "<br><font color='" + color + "'>" + PanelFormat.gain(gain)
			+ "</font></center></html>";
	}

	private void addBreakdown(JPanel details, PlayerGains gains, GainPeriod period, PanelState state)
	{
		GainBreakdown breakdown = gains.breakdown(period, state.getCategories(), LocalDate.now(),
			ZoneId.systemDefault());
		if (breakdown == null)
		{
			details.add(labels.small("Per boss from the next lookups on", theme.muted));
			return;
		}
		if (breakdown.getBosses().isEmpty() && breakdown.getUnknownKills() <= 0)
		{
			details.add(labels.small("No kills in this period", theme.muted));
			return;
		}
		for (BossKills boss : breakdown.getBosses())
		{
			details.add(line(labels.boss(boss.getBoss(), BossNames.shortName(boss.getBoss()), theme.pale),
				labels.gain(boss.getKills())));
		}
		if (breakdown.getUnknownKills() > 0)
		{
			details.add(line(labels.boss(null, "Earlier, boss unknown", theme.pale),
				labels.gain(breakdown.getUnknownKills())));
		}
	}

	private static JPanel line(JLabel name, JComponent value)
	{
		JPanel line = new JPanel(new BorderLayout(6, 0));
		line.setOpaque(false);
		line.add(name, BorderLayout.CENTER);
		line.add(value, BorderLayout.EAST);
		return line;
	}
}
