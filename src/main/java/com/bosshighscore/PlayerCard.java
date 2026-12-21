package com.bosshighscore;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** The card under the search box: you by default, or the player you searched or opened, with a way back to you. */
final class PlayerCard extends JPanel
{
	private static final int CREST_SIZE = 36;

	private final PanelLabels labels;
	private final JLabel crest = new JLabel();
	private final JLabel nameLabel;
	private final JLabel totalLabel;
	private final JLabel infoLabel;
	private final JButton homeButton;

	PlayerCard(PanelTheme theme, PanelLabels labels, Runnable home)
	{
		super(new BorderLayout(8, 0));
		this.labels = labels;
		setBackground(theme.panel);
		setBorder(theme.card(6));

		crest.setHorizontalAlignment(SwingConstants.CENTER);
		crest.setOpaque(true);
		crest.setBackground(theme.inset);
		crest.setPreferredSize(new Dimension(CREST_SIZE, CREST_SIZE));

		nameLabel = labels.regular(" ", theme.pale);
		totalLabel = labels.regular(" ", theme.count);
		totalLabel.setFont(theme.fonts.cardTotal);
		infoLabel = labels.small(" ", theme.accent);

		JPanel text = new JPanel(new GridLayout(3, 1));
		text.setOpaque(false);
		text.add(nameLabel);
		text.add(totalLabel);
		text.add(infoLabel);

		homeButton = theme.button("Me");
		homeButton.setToolTipText("Back to your own profile");
		homeButton.addActionListener(e -> home.run());

		JPanel crestBox = new JPanel(new BorderLayout());
		crestBox.setOpaque(false);
		crestBox.add(crest, BorderLayout.NORTH);

		JPanel homeBox = new JPanel(new BorderLayout());
		homeBox.setOpaque(false);
		homeBox.add(homeButton, BorderLayout.NORTH);

		add(crestBox, BorderLayout.WEST);
		add(text, BorderLayout.CENTER);
		add(homeBox, BorderLayout.EAST);
	}

	/**
	 * @param topBoss the player's most-killed boss, or null for the placeholder sprite
	 * @param canGoHome whether the "Me" button shows: while the card shows anything but your own profile
	 */
	void show(String name, String total, String info, String topBoss, boolean canGoHome)
	{
		nameLabel.setText(name);
		totalLabel.setText(total);
		infoLabel.setText(info);
		crest.setToolTipText(topBoss);
		labels.icon(crest, topBoss);
		homeButton.setVisible(canGoHome);
	}
}
