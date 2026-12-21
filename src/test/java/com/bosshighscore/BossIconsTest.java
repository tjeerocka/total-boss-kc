package com.bosshighscore;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import net.runelite.client.hiscore.HiscoreSkill;
import net.runelite.client.hiscore.HiscoreSkillType;
import org.junit.Test;

public class BossIconsTest
{
	@Test
	public void requestsTheHiscoreSpriteForEveryBoss() throws Exception
	{
		List<Integer> requested = new ArrayList<>();
		BossIcons icons = new BossIcons((id, callback) -> requested.add(id));
		SwingUtilities.invokeAndWait(() ->
		{
			for (HiscoreSkill skill : HiscoreSkill.values())
			{
				if (skill.getType() == HiscoreSkillType.BOSS)
				{
					icons.addTo(new JLabel(), skill.getName());
					assertTrue(skill.getName(), skill.getSpriteId() >= 0);
					assertEquals(skill.getName(), Integer.valueOf(skill.getSpriteId()), requested.remove(0));
				}
			}
		});
	}

	@Test
	public void reusesLoadedIconAndLeavesUnknownBossAsText() throws Exception
	{
		List<Integer> requested = new ArrayList<>();
		BossIcons icons = new BossIcons((id, callback) ->
		{
			requested.add(id);
			callback.accept(new BufferedImage(25, 25, BufferedImage.TYPE_INT_ARGB));
		});
		SwingUtilities.invokeAndWait(() -> icons.addTo(new JLabel(), "Kraken"));
		SwingUtilities.invokeAndWait(() ->
		{
			JLabel label = new JLabel();
			icons.addTo(label, "Kraken");
			assertNotNull(label.getIcon());
			JLabel unknown = new JLabel();
			icons.addTo(unknown, "Unknown boss");
			assertNull(unknown.getIcon());
			assertEquals(1, requested.size());
		});
	}
}
