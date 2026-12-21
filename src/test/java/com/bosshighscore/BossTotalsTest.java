package com.bosshighscore;

import static org.junit.Assert.assertEquals;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import net.runelite.client.hiscore.HiscoreResult;
import net.runelite.client.hiscore.HiscoreSkill;
import net.runelite.client.hiscore.HiscoreSkillType;
import net.runelite.client.hiscore.Skill;
import org.junit.Test;

public class BossTotalsTest
{
	private static final Skill UNRANKED = new Skill(-1, -1, -1);

	@Test
	public void keepsRankedBossesMostKillsFirst()
	{
		Map<HiscoreSkill, Skill> skills = everySkill(UNRANKED);
		skills.put(HiscoreSkill.ZULRAH, new Skill(1, 129, -1));
		skills.put(HiscoreSkill.WINTERTODT, new Skill(1, 515, -1));

		PlayerTotals totals = BossTotals.from("tjeerocka", new HiscoreResult("tjeerocka", skills), 42);

		assertEquals(Arrays.asList(
			new BossKills(HiscoreSkill.WINTERTODT.getName(), 515),
			new BossKills(HiscoreSkill.ZULRAH.getName(), 129)
		), totals.getBosses());
		assertEquals(42, totals.getUpdatedMillis());
	}

	@Test
	public void ignoresSkillsAndActivities()
	{
		HiscoreResult result = new HiscoreResult("x", everySkill(new Skill(1, 99, 13_034_431)));

		PlayerTotals totals = BossTotals.from("x", result, 0);

		long bossCount = Arrays.stream(HiscoreSkill.values())
			.filter(skill -> skill.getType() == HiscoreSkillType.BOSS)
			.count();
		assertEquals(bossCount * 99, totals.totalKills(EnumSet.allOf(BossCategory.class)));
	}

	private static Map<HiscoreSkill, Skill> everySkill(Skill entry)
	{
		Map<HiscoreSkill, Skill> skills = new EnumMap<>(HiscoreSkill.class);
		for (HiscoreSkill skill : HiscoreSkill.values())
		{
			skills.put(skill, entry);
		}
		return skills;
	}
}
