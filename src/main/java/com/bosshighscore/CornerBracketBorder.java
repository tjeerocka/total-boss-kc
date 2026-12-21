package com.bosshighscore;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Insets;
import javax.swing.border.AbstractBorder;

/** Two L-shaped corner marks, top left and bottom right, around otherwise open padding. */
final class CornerBracketBorder extends AbstractBorder
{
	private static final int ARM = 10;
	private static final int STROKE = 2;

	private final Color color;
	private final int padding;

	CornerBracketBorder(Color color, int padding)
	{
		this.color = color;
		this.padding = padding;
	}

	@Override
	public void paintBorder(Component c, Graphics g, int x, int y, int width, int height)
	{
		g.setColor(color);
		g.fillRect(x, y, ARM, STROKE);
		g.fillRect(x, y, STROKE, ARM);
		g.fillRect(x + width - ARM, y + height - STROKE, ARM, STROKE);
		g.fillRect(x + width - STROKE, y + height - ARM, STROKE, ARM);
	}

	// The marks sit in the corners, inside the padding, so the content keeps the same distance as other themes
	@Override
	public Insets getBorderInsets(Component c, Insets insets)
	{
		insets.set(padding, padding, padding, padding);
		return insets;
	}
}
