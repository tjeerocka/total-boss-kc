package com.bosshighscore;

import java.awt.Component;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import javax.swing.JLabel;
import javax.swing.JPanel;
import lombok.Value;
import net.runelite.client.ui.DynamicGridLayout;

/**
 * A list of player rows that keeps a row's component for as long as it shows the same thing. A friend's lookup changes
 * one row, and replacing all of them would swallow a click that is under way.
 */
final class RowList extends JPanel
{
	/** What a row shows, and how to build it when that changed. */
	@Value
	static class Row
	{
		String player;
		Object content;
		Supplier<JPanel> create;
	}

	@Value
	private static class Shown
	{
		Object content;
		JPanel component;
	}

	private Map<String, Shown> shown = new HashMap<>();

	RowList()
	{
		super(new DynamicGridLayout(0, 1, 0, 0));
		setOpaque(false);
	}

	void showRows(List<Row> rows)
	{
		Map<String, Shown> next = new HashMap<>();
		List<Component> components = new ArrayList<>();
		for (Row row : rows)
		{
			Shown current = shown.get(row.getPlayer());
			if (current == null || !current.getContent().equals(row.getContent()))
			{
				current = new Shown(row.getContent(), row.getCreate().get());
			}
			next.put(row.getPlayer(), current);
			components.add(current.getComponent());
		}
		shown = next;

		if (!components.equals(Arrays.asList(getComponents())))
		{
			removeAll();
			components.forEach(this::add);
		}
	}

	void showHint(JLabel hint)
	{
		shown = new HashMap<>();
		removeAll();
		add(hint);
	}
}
