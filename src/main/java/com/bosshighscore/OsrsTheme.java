package com.bosshighscore;

import java.awt.Color;
import java.awt.Cursor;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.border.BevelBorder;
import javax.swing.border.Border;
import net.runelite.client.ui.FontManager;

/** Old School RuneScape interface look: brown stone with bevelled edges, orange titles, yellow counts. */
final class OsrsTheme
{
	static final Color STONE = new Color(0x3b3226);
	static final Color STONE_DARK = new Color(0x2b241a);
	static final Color STONE_ALT = new Color(0x332b20);
	static final Color INSET = new Color(0x1f1912);
	static final Color ORANGE = new Color(0xff981f);
	static final Color YELLOW = new Color(0xffff00);
	static final Color GREEN = new Color(0x0dc10d);
	static final Color MUTED = new Color(0xb8a787);
	static final Color PALE = new Color(0xd9cfb8);

	private static final Color EDGE_LIGHT = new Color(0x5c5040);
	private static final Color EDGE_DARK = new Color(0x14100b);
	private static final Color BUTTON = new Color(0x4a3f30);
	private static final Color BUTTON_EDGE = new Color(0x6b5d48);
	private static final Color SELECTED = new Color(0x5e2a1a);
	private static final Color SELECTED_EDGE = new Color(0x8a4a32);

	private OsrsTheme()
	{
	}

	static Border raised(int padding)
	{
		return bevel(BevelBorder.RAISED, EDGE_LIGHT, padding);
	}

	static Border sunken(int padding)
	{
		return bevel(BevelBorder.LOWERED, EDGE_LIGHT, padding);
	}

	static JButton button(String text)
	{
		JButton button = new JButton(text);
		button.setFont(FontManager.getRunescapeFont());
		button.setForeground(ORANGE);
		button.setBackground(BUTTON);
		button.setBorder(bevel(BevelBorder.RAISED, BUTTON_EDGE, 4));
		button.setContentAreaFilled(false);
		button.setOpaque(true);
		button.setFocusPainted(false);
		button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		return button;
	}

	/** A tab is a stone button; the selected one gets the game's reddish highlight and yellow text. */
	static void styleTab(JButton tab, boolean selected)
	{
		tab.setBackground(selected ? SELECTED : BUTTON);
		tab.setForeground(selected ? YELLOW : ORANGE);
		tab.setBorder(bevel(BevelBorder.RAISED, selected ? SELECTED_EDGE : BUTTON_EDGE, 4));
	}

	private static Border bevel(int type, Color light, int padding)
	{
		return BorderFactory.createCompoundBorder(
			BorderFactory.createBevelBorder(type, light, EDGE_DARK),
			BorderFactory.createEmptyBorder(padding, padding, padding, padding));
	}
}
