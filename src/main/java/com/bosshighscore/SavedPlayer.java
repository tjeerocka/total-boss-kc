package com.bosshighscore;

import lombok.Value;

/** One player as saved: their last lookup and their gains. Either can be missing in saves of older versions. */
@Value
class SavedPlayer
{
	PlayerTotals totals;
	PlayerGains gains;

	long lastLookupMillis()
	{
		return totals != null ? totals.getUpdatedMillis() : gains.getLatest().getMillis();
	}
}
