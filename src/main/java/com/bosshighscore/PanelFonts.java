package com.bosshighscore;

import java.awt.Font;
import lombok.RequiredArgsConstructor;
import net.runelite.client.ui.FontManager;

/** The panel's type scale: RuneScape fonts for the game-like styles, sans for Modern, sans with monospace numbers for Futuristic. */
@RequiredArgsConstructor
final class PanelFonts
{
	static final PanelFonts RUNESCAPE = new PanelFonts(FontManager.getRunescapeBoldFont(),
		FontManager.getRunescapeBoldFont(), FontManager.getRunescapeFont(), FontManager.getRunescapeSmallFont(),
		FontManager.getRunescapeFont());

	// A logical font, not the look and feel's default: RuneLite sets that default to the RuneScape font
	static final PanelFonts SANS = new PanelFonts(sans(Font.BOLD, 15), sans(Font.BOLD, 22), sans(Font.PLAIN, 12),
		sans(Font.PLAIN, 11), sans(Font.BOLD, 12));

	// Fixed-width digits keep the kill counts lined up in a column
	static final PanelFonts SANS_WITH_MONO_NUMBERS = new PanelFonts(sans(Font.BOLD, 14), mono(Font.BOLD, 22),
		sans(Font.PLAIN, 12), sans(Font.PLAIN, 11), mono(Font.BOLD, 12));

	final Font title;
	/** The big total on the player card. */
	final Font cardTotal;
	/** Names, totals and buttons. */
	final Font regular;
	/** Ages, ranks, period labels and the status line. */
	final Font small;
	/** Kill counts in the lists. */
	final Font count;

	private static Font sans(int style, int size)
	{
		return new Font(Font.SANS_SERIF, style, size);
	}

	private static Font mono(int style, int size)
	{
		return new Font(Font.MONOSPACED, style, size);
	}
}
