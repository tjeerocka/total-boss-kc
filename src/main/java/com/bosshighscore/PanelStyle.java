package com.bosshighscore;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum PanelStyle
{
	OLD_SCHOOL("Old School", PanelTheme.OSRS),
	RUNELITE("RuneLite", PanelTheme.RUNELITE),
	MODERN("Modern", PanelTheme.MODERN),
	FUTURISTIC("Futuristic", PanelTheme.FUTURISTIC);

	private final String label;
	private final PanelTheme theme;

	/** Shown in the config dropdown. */
	@Override
	public String toString()
	{
		return label;
	}
}
