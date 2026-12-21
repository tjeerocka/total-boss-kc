package com.bosshighscore;

import static org.junit.Assert.assertEquals;
import java.awt.Insets;
import javax.swing.JButton;
import javax.swing.JPanel;
import org.junit.Test;

public class PanelThemeTest
{
	private static final PanelTheme[] THEMES = {PanelTheme.OSRS, PanelTheme.RUNELITE, PanelTheme.MODERN,
		PanelTheme.FUTURISTIC};

	@Test
	public void selectingATabKeepsItsSize()
	{
		for (PanelTheme theme : THEMES)
		{
			JButton tab = new JButton("Friends");
			theme.styleTab(tab, false);
			Insets unselected = tab.getBorder().getBorderInsets(tab);
			theme.styleTab(tab, true);
			assertEquals(unselected, tab.getBorder().getBorderInsets(tab));
		}
	}

	@Test
	public void modernAccentLinesTakeTheirWidthFromThePadding()
	{
		JPanel component = new JPanel();
		assertEquals(new Insets(6, 6, 6, 6), PanelTheme.MODERN.card(6).getBorderInsets(component));
		assertEquals(new Insets(0, 28, 6, 6), PanelTheme.MODERN.details(0, 28, 6, 6).getBorderInsets(component));
	}

	@Test
	public void everyThemeKeepsTheCardPadding()
	{
		JPanel component = new JPanel();
		for (PanelTheme theme : THEMES)
		{
			Insets insets = theme.card(6).getBorderInsets(component);
			// Bevelled themes add their 2 px bevel outside the padding
			int expected = theme == PanelTheme.OSRS ? 8 : 6;
			assertEquals(new Insets(expected, expected, expected, expected), insets);
		}
	}
}
