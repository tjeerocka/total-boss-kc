package com.bosshighscore;

import java.awt.Color;
import java.awt.Cursor;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.border.BevelBorder;
import javax.swing.border.Border;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

/** The panel's colours and edges: RuneLite's own flat grey look, or the Old School RuneScape stone look. */
final class PanelTheme
{
	static final PanelTheme RUNELITE = new PanelTheme(
		ColorScheme.DARK_GRAY_COLOR, ColorScheme.DARKER_GRAY_COLOR, ColorScheme.DARK_GRAY_HOVER_COLOR,
		ColorScheme.DARK_GRAY_COLOR, ColorScheme.LIGHT_GRAY_COLOR, ColorScheme.BRAND_ORANGE,
		ColorScheme.PROGRESS_COMPLETE_COLOR, ColorScheme.LIGHT_GRAY_COLOR, ColorScheme.LIGHT_GRAY_COLOR,
		null, null, ColorScheme.DARKER_GRAY_COLOR, ColorScheme.LIGHT_GRAY_COLOR,
		ColorScheme.DARK_GRAY_HOVER_COLOR, Color.WHITE, null);

	static final PanelTheme OSRS = new PanelTheme(
		new Color(0x3b3226), new Color(0x2b241a), new Color(0x332b20),
		new Color(0x1f1912), new Color(0xff981f), new Color(0xffff00),
		new Color(0x0dc10d), new Color(0xb8a787), new Color(0xd9cfb8),
		new Color(0x5c5040), new Color(0x14100b), new Color(0x4a3f30), new Color(0xff981f),
		new Color(0x5e2a1a), new Color(0xffff00), new Color(0x8a4a32));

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

	// Bevel edges; null for the flat RuneLite look
	private final Color edgeLight;
	private final Color edgeDark;
	private final Color button;
	private final Color buttonText;
	private final Color selected;
	private final Color selectedText;
	private final Color selectedEdge;

	private PanelTheme(Color background, Color panel, Color rowAlt, Color inset, Color accent, Color count, Color gain,
		Color muted, Color pale, Color edgeLight, Color edgeDark, Color button, Color buttonText, Color selected,
		Color selectedText, Color selectedEdge)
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
	}

	Border raised(int padding)
	{
		return edge(BevelBorder.RAISED, edgeLight, padding);
	}

	Border sunken(int padding)
	{
		return edge(BevelBorder.LOWERED, edgeLight, padding);
	}

	JButton button(String text)
	{
		JButton result = new JButton(text);
		result.setFont(FontManager.getRunescapeFont());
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
		tab.setBorder(edge(BevelBorder.RAISED, isSelected && selectedEdge != null ? selectedEdge : edgeLight, 4));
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
