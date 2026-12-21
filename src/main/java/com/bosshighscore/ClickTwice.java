package com.bosshighscore;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.JButton;
import javax.swing.Timer;

/**
 * Confirms by a second click instead of a popup: the first click changes the button text for a few seconds, a second
 * click in that time runs the action. Swing only.
 */
final class ClickTwice implements ActionListener
{
	private static final int ARMED_MILLIS = 3000;

	private final JButton button;
	private final String label;
	private final String confirmLabel;
	private final Runnable action;
	private final Timer disarm;

	private ClickTwice(JButton button, String confirmLabel, Runnable action)
	{
		this.button = button;
		this.label = button.getText();
		this.confirmLabel = confirmLabel;
		this.action = action;
		this.disarm = new Timer(ARMED_MILLIS, e -> reset());
		disarm.setRepeats(false);
	}

	static void install(JButton button, String confirmLabel, Runnable action)
	{
		button.addActionListener(new ClickTwice(button, confirmLabel, action));
	}

	@Override
	public void actionPerformed(ActionEvent e)
	{
		if (disarm.isRunning())
		{
			reset();
			action.run();
			return;
		}
		button.setText(confirmLabel);
		disarm.start();
	}

	private void reset()
	{
		disarm.stop();
		button.setText(label);
	}
}
