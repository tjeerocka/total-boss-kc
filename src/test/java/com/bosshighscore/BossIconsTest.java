package com.bosshighscore;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import net.runelite.client.hiscore.HiscoreSkill;
import net.runelite.client.hiscore.HiscoreSkillType;
import org.junit.Test;

public class BossIconsTest
{
	@Test
	public void requestsEachBossSpriteOnce() throws Exception
	{
		List<Integer> requested = new ArrayList<>();
		BossIcons icons = new BossIcons((id, callback) -> requested.add(id));
		Set<Integer> expected = new LinkedHashSet<>();
		SwingUtilities.invokeAndWait(() ->
		{
			for (HiscoreSkill skill : HiscoreSkill.values())
			{
				if (skill.getType() == HiscoreSkillType.BOSS)
				{
					assertTrue(skill.getName(), skill.getSpriteId() >= 0);
					expected.add(skill.getSpriteId());
					icons.addTo(new JLabel(), skill.getName());
					icons.addTo(new JLabel(), skill.getName());
				}
			}
		});
		assertEquals(new ArrayList<>(expected), requested);
	}

	@Test
	public void givesEveryWaitingLabelTheIconFromOneLoad() throws Exception
	{
		List<Consumer<BufferedImage>> callbacks = new ArrayList<>();
		BossIcons icons = new BossIcons((id, callback) -> callbacks.add(callback));
		JLabel first = new JLabel();
		JLabel second = new JLabel();
		SwingUtilities.invokeAndWait(() ->
		{
			icons.addTo(first, "Kraken");
			icons.addTo(second, "Kraken");
		});
		assertEquals(1, callbacks.size());

		callbacks.get(0).accept(new BufferedImage(25, 25, BufferedImage.TYPE_INT_ARGB));
		SwingUtilities.invokeAndWait(() ->
		{
			assertNotNull(first.getIcon());
			assertSame(first.getIcon(), second.getIcon());
		});
	}

	@Test
	public void missingSpriteKeepsPlaceholderAndIsRequestedAgain() throws Exception
	{
		List<Integer> requested = new ArrayList<>();
		BossIcons icons = new BossIcons((id, callback) ->
		{
			requested.add(id);
			callback.accept(null);
		});
		JLabel label = new JLabel();
		SwingUtilities.invokeAndWait(() -> icons.addTo(label, "Kraken"));
		SwingUtilities.invokeAndWait(() ->
		{
			assertNotNull(label.getIcon());
			icons.addTo(new JLabel(), "Kraken");
			assertEquals(2, requested.size());
		});
	}

	@Test
	public void reusesLoadedIconAndGivesUnknownBossThePlaceholder() throws Exception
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
			assertNotNull(unknown.getIcon());
			assertNotSame(label.getIcon(), unknown.getIcon());
			assertEquals(1, requested.size());
		});
	}
}
