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
import net.runelite.client.util.ImageUtil;

/**
 * Uses the same game sprites as RuneLite's Hiscores panel. A boss without a sprite, or one still loading, shows the
 * plugin's own icon, so the icon slot is never empty. Access the icon cache on Swing only.
 */
final class BossIcons
{
	static final int SIZE = 18;
	private static final ImageIcon PLACEHOLDER = scaled(ImageUtil.loadImageResource(BossIcons.class, "icon.png"));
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
		Integer id = boss == null ? null : sprites.get(boss);
		ImageIcon cached = id == null ? PLACEHOLDER : icons.get(id);
		if (cached != null)
		{
			label.setIcon(cached);
			return;
		}

		label.setIcon(PLACEHOLDER);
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
		// Not in the game cache yet (e.g. before login): keep the placeholder and try again on the next rebuild
		if (image == null || labels == null)
		{
			return;
		}
		ImageIcon icon = scaled(image);
		icons.put(id, icon);
		labels.forEach(label -> label.setIcon(icon));
	}

	private static ImageIcon scaled(BufferedImage image)
	{
		return new ImageIcon(image.getScaledInstance(SIZE, SIZE, Image.SCALE_AREA_AVERAGING));
	}
}
