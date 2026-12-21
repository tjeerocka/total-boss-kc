package com.bosshighscore;

import java.awt.Color;
import java.awt.Font;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

/** The labels every part of the panel is built from, in one theme's fonts and colours. */
final class PanelLabels
{
	private final PanelTheme theme;
	private final BossIcons icons;

	PanelLabels(PanelTheme theme, BossIcons icons)
	{
		this.theme = theme;
		this.icons = icons;
	}

	JLabel small(String text, Color color)
	{
		return label(text, theme.fonts.small, color);
	}

	JLabel regular(String text, Color color)
	{
		return label(text, theme.fonts.regular, color);
	}

	JLabel count(String text)
	{
		JLabel label = label(text, theme.fonts.count, theme.count);
		label.setHorizontalAlignment(SwingConstants.RIGHT);
		return label;
	}

	/** Green when something was gained, muted for nothing. */
	JLabel gain(int gain)
	{
		JLabel label = small(PanelFormat.gain(gain), gain > 0 ? theme.gain : theme.muted);
		label.setHorizontalAlignment(SwingConstants.RIGHT);
		return label;
	}

	/** Short boss name with its sprite; null for "no boss", which still gets the placeholder sprite. */
	JLabel boss(String boss, String text, Color color)
	{
		JLabel label = small(text, color);
		label.setIconTextGap(6);
		label.setToolTipText(boss);
		icon(label, boss);
		return label;
	}

	/** Puts the boss sprite, or the placeholder for null, on a label. */
	void icon(JLabel label, String boss)
	{
		icons.addTo(label, boss);
	}

	JLabel heading(String text)
	{
		return small(text, theme.accent);
	}

	private static JLabel label(String text, Font font, Color color)
	{
		JLabel label = new JLabel(text);
		label.setFont(font);
		label.setForeground(color);
		return label;
	}
}
