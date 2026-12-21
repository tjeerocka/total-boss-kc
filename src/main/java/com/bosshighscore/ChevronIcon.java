package com.bosshighscore;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.Icon;

/** The small arrow at the end of a row: down when closed, up when open. Drawn, so no font needs the glyph. */
final class ChevronIcon implements Icon
{
	private static final int SIZE = 10;

	private final Color color;
	private final boolean up;

	ChevronIcon(Color color, boolean up)
	{
		this.color = color;
		this.up = up;
	}

	@Override
	public void paintIcon(Component c, Graphics g, int x, int y)
	{
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setColor(color);
		g2.setStroke(new BasicStroke(1.6f));
		int top = y + (up ? 6 : 3);
		int bottom = y + (up ? 3 : 6);
		g2.drawPolyline(new int[]{x + 1, x + 5, x + 9}, new int[]{top, bottom, top}, 3);
		g2.dispose();
	}

	@Override
	public int getIconWidth()
	{
		return SIZE;
	}

	@Override
	public int getIconHeight()
	{
		return SIZE;
	}
}
