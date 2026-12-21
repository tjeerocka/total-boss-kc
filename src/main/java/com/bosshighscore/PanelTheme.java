package com.bosshighscore;

import java.awt.Color;
import java.awt.Cursor;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.border.BevelBorder;
import javax.swing.border.Border;
import net.runelite.client.ui.ColorScheme;

/**
 * The panel's colours, fonts and edges: RuneLite's flat grey look, the Old School RuneScape stone look, the flat
 * Modern look with gold accent lines, or the flat Futuristic look with cyan lines and corner brackets.
 */
final class PanelTheme
{
	static final PanelTheme RUNELITE = new PanelTheme(
		ColorScheme.DARK_GRAY_COLOR, ColorScheme.DARKER_GRAY_COLOR, ColorScheme.DARK_GRAY_HOVER_COLOR,
		ColorScheme.DARK_GRAY_COLOR, ColorScheme.LIGHT_GRAY_COLOR, ColorScheme.BRAND_ORANGE,
		ColorScheme.PROGRESS_COMPLETE_COLOR, ColorScheme.LIGHT_GRAY_COLOR, ColorScheme.LIGHT_GRAY_COLOR,
		null, null, ColorScheme.DARKER_GRAY_COLOR, ColorScheme.LIGHT_GRAY_COLOR,
		ColorScheme.DARK_GRAY_HOVER_COLOR, Color.WHITE, null, PanelFonts.RUNESCAPE, false);

	static final PanelTheme OSRS = new PanelTheme(
		new Color(0x3b3226), new Color(0x2b241a), new Color(0x332b20),
		new Color(0x1f1912), new Color(0xff981f), new Color(0xffff00),
		new Color(0x0dc10d), new Color(0xb8a787), new Color(0xd9cfb8),
		new Color(0x5c5040), new Color(0x14100b), new Color(0x4a3f30), new Color(0xff981f),
		new Color(0x5e2a1a), new Color(0xffff00), new Color(0x8a4a32), PanelFonts.RUNESCAPE, false);

	// Cool neutral greys so it doesn't read as a second Old School; every text colour is at least 6.6:1 on every fill
	static final PanelTheme MODERN = new PanelTheme(
		new Color(0x1a1b1e), new Color(0x222327), new Color(0x27292d),
		new Color(0x151619), new Color(0xffca62), new Color(0xffe1a0),
		new Color(0x86e879), new Color(0xbabdc4), new Color(0xf1f2f5),
		null, null, new Color(0x32343a), new Color(0xe6e8ec),
		new Color(0x35322a), new Color(0xffd478), new Color(0xffbd46), PanelFonts.SANS, false);

	// Deep navy with cyan lines; every text colour is at least 6.1:1 on every fill
	static final PanelTheme FUTURISTIC = new PanelTheme(
		new Color(0x0a0e16), new Color(0x0f1520), new Color(0x121a27),
		new Color(0x070a10), new Color(0x4fe3ff), new Color(0xe9f7ff),
		new Color(0x5cffb0), new Color(0x8fa3bf), new Color(0xdce7f5),
		null, null, new Color(0x182233), new Color(0xcfe3f7),
		new Color(0x0e2433), new Color(0x8ef0ff), new Color(0x4fe3ff), PanelFonts.SANS_WITH_MONO_NUMBERS, true);

	private static final int TAB_LINE = 2;
	private static final int CARD_LINE = 1;
	private static final int DETAIL_LINE = 2;

	final Color background;
	final Color panel;
	final Color rowAlt;
	final Color inset;
	/** Titles, rank numbers, period labels. */
	final Color accent;
	/** Kill counts. */
	final Color count;
	final Color gain;
	final Color muted;
	final Color pale;
	final PanelFonts fonts;
	// Corner brackets on the player card instead of a full outline
	private final boolean bracketCard;

	// Bevel edges; null for a flat look
	private final Color edgeLight;
	private final Color edgeDark;
	private final Color button;
	private final Color buttonText;
	/** Background of the selected tab and the open row. */
	final Color selected;
	private final Color selectedText;
	// Bevel highlight of the selected tab, or in a flat look the accent line on tabs, card and details; null for none
	private final Color selectedEdge;

	private PanelTheme(Color background, Color panel, Color rowAlt, Color inset, Color accent, Color count, Color gain,
		Color muted, Color pale, Color edgeLight, Color edgeDark, Color button, Color buttonText, Color selected,
		Color selectedText, Color selectedEdge, PanelFonts fonts, boolean bracketCard)
	{
		this.background = background;
		this.panel = panel;
		this.rowAlt = rowAlt;
		this.inset = inset;
		this.accent = accent;
		this.count = count;
		this.gain = gain;
		this.muted = muted;
		this.pale = pale;
		this.edgeLight = edgeLight;
		this.edgeDark = edgeDark;
		this.button = button;
		this.buttonText = buttonText;
		this.selected = selected;
		this.selectedText = selectedText;
		this.selectedEdge = selectedEdge;
		this.fonts = fonts;
		this.bracketCard = bracketCard;
	}

	Border raised(int padding)
	{
		return edge(BevelBorder.RAISED, edgeLight, padding);
	}

	Border sunken(int padding)
	{
		return edge(BevelBorder.LOWERED, edgeLight, padding);
	}

	/** The player card: sunken, or outlined in the accent line in a flat look. */
	Border card(int padding)
	{
		if (!hasAccentLines())
		{
			return sunken(padding);
		}
		if (bracketCard)
		{
			return new CornerBracketBorder(selectedEdge, padding);
		}
		int inside = padding - CARD_LINE;
		return BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(selectedEdge, CARD_LINE),
			BorderFactory.createEmptyBorder(inside, inside, inside, inside));
	}

	/** Space around an expanded player's details, with the accent line on the left in a flat look. */
	Border details(int top, int left, int bottom, int right)
	{
		if (!hasAccentLines())
		{
			return BorderFactory.createEmptyBorder(top, left, bottom, right);
		}
		return BorderFactory.createCompoundBorder(
			BorderFactory.createMatteBorder(0, DETAIL_LINE, 0, 0, selectedEdge),
			BorderFactory.createEmptyBorder(top, left - DETAIL_LINE, bottom, right));
	}

	JButton button(String text)
	{
		JButton result = new JButton(text);
		result.setFont(fonts.regular);
		result.setForeground(buttonText);
		result.setBackground(button);
		result.setBorder(edge(BevelBorder.RAISED, edgeLight, 4));
		result.setContentAreaFilled(false);
		result.setOpaque(true);
		result.setFocusPainted(false);
		result.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		return result;
	}

	void styleTab(JButton tab, boolean isSelected)
	{
		tab.setBackground(isSelected ? selected : button);
		tab.setForeground(isSelected ? selectedText : buttonText);
		tab.setBorder(isSelected && hasAccentLines() ? underlined() : tabEdge(isSelected));
	}

	private Border tabEdge(boolean isSelected)
	{
		return edge(BevelBorder.RAISED, isSelected && selectedEdge != null ? selectedEdge : edgeLight, 4);
	}

	// Same outer size as the unselected tab's padding, so selecting doesn't shift the text
	private Border underlined()
	{
		return BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, TAB_LINE, 0, selectedEdge),
			BorderFactory.createEmptyBorder(4, 4, 4 - TAB_LINE, 4));
	}

	private boolean hasAccentLines()
	{
		return edgeLight == null && selectedEdge != null;
	}

	private Border edge(int type, Color light, int padding)
	{
		Border space = BorderFactory.createEmptyBorder(padding, padding, padding, padding);
		if (light == null)
		{
			return space;
		}
		return BorderFactory.createCompoundBorder(BorderFactory.createBevelBorder(type, light, edgeDark), space);
	}
}
