package com.bosshighscore;

import java.awt.Font;
import lombok.RequiredArgsConstructor;
import net.runelite.client.ui.FontManager;

/** The panel's type scale: RuneScape fonts for the game-like styles, plain sans for Modern. */
@RequiredArgsConstructor
final class PanelFonts
{
	static final PanelFonts RUNESCAPE = new PanelFonts(FontManager.getRunescapeBoldFont(),
		FontManager.getRunescapeBoldFont(), FontManager.getRunescapeFont(), FontManager.getRunescapeSmallFont());

	// A logical font, not the look and feel's default: RuneLite sets that default to the RuneScape font
	static final PanelFonts SANS = new PanelFonts(sans(Font.BOLD, 15), sans(Font.BOLD, 22), sans(Font.PLAIN, 12),
		sans(Font.PLAIN, 11));

	final Font title;
	/** The big total on the player card. */
	final Font cardTotal;
	/** Names, totals and buttons. */
	final Font regular;
	/** Ages, ranks, period labels and the status line. */
	final Font small;

	private static Font sans(int style, int size)
	{
		return new Font(Font.SANS_SERIF, style, size);
	}
}
