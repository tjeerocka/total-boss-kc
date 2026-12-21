package com.bosshighscore;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** How numbers and times read in the panel. */
final class PanelFormat
{
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM");

	private PanelFormat()
	{
	}

	/** Comma thousands like the game's hiscores, whatever the computer's language. */
	static String kills(int kills)
	{
		return String.format(Locale.US, "%,d", kills);
	}

	static String gain(int gain)
	{
		return "+" + kills(gain);
	}

	/** The time for today's lookups, the date for older ones. */
	static String updated(long millis, ZoneId zone)
	{
		ZonedDateTime updated = Instant.ofEpochMilli(millis).atZone(zone);
		boolean today = updated.toLocalDate().equals(LocalDate.now(zone));
		return "updated " + (today ? TIME : DATE).format(updated);
	}
}
