package com.bosshighscore;

import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import net.runelite.client.hiscore.HiscoreSkill;
import net.runelite.client.hiscore.HiscoreSkillType;

/** Uses the same game sprites as RuneLite's Hiscores panel. Access the icon cache on Swing only. */
final class BossIcons
{
	private static final int SIZE = 18;
	private final Map<String, Integer> sprites = new HashMap<>();
	private final Map<Integer, ImageIcon> icons = new HashMap<>();
	// Labels waiting for a sprite that is still loading, so each sprite is requested once
	private final Map<Integer, List<JLabel>> waiting = new HashMap<>();
	private final BiConsumer<Integer, Consumer<BufferedImage>> loadSprite;

	BossIcons(BiConsumer<Integer, Consumer<BufferedImage>> loadSprite)
	{
		this.loadSprite = loadSprite;
		for (HiscoreSkill skill : HiscoreSkill.values())
		{
			if (skill.getType() == HiscoreSkillType.BOSS && skill.getSpriteId() >= 0)
			{
				sprites.put(skill.getName(), skill.getSpriteId());
			}
		}
	}

	void addTo(JLabel label, String boss)
	{
		Integer id = sprites.get(boss);
		if (id == null)
		{
			return;
		}

		ImageIcon cached = icons.get(id);
		if (cached != null)
		{
			label.setIcon(cached);
			return;
		}

		List<JLabel> labels = waiting.get(id);
		if (labels != null)
		{
			labels.add(label);
			return;
		}
		labels = new ArrayList<>();
		labels.add(label);
		waiting.put(id, labels);
		loadSprite.accept(id, image -> SwingUtilities.invokeLater(() -> loaded(id, image)));
	}

	private void loaded(int id, BufferedImage image)
	{
		List<JLabel> labels = waiting.remove(id);
		// Not in the game cache yet (e.g. before login): leave the name as text and try again on the next rebuild
		if (image == null || labels == null)
		{
			return;
		}
		ImageIcon icon = new ImageIcon(image.getScaledInstance(SIZE, SIZE, Image.SCALE_AREA_AVERAGING));
		icons.put(id, icon);
		labels.forEach(label -> label.setIcon(icon));
	}
}
