/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.client.gui.components;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.function.DoubleConsumer;

/**
 * A labelled slider over [min, max] that snaps to {@code step}.
 */
public class ValueSlider extends AbstractSliderButton {
	private final String label;
	private final double min;
	private final double max;
	private final double step;
	private final DoubleConsumer onChange;

	public ValueSlider(int width, int height, String label, double min, double max, double step, double initial, DoubleConsumer onChange) {
		super(0, 0, width, height, Component.empty(), 0.0);
		this.label = label;
		this.min = min;
		this.max = max;
		this.step = step;
		this.onChange = onChange;
		this.value = toSlider(initial);
		this.updateMessage();
	}

	private double toSlider(double actual) {
		return Mth.clamp((actual - min) / (max - min), 0.0, 1.0);
	}

	public double getActualValue() {
		double actual = min + value * (max - min);
		if(step > 0) actual = Math.round(actual / step) * step;
		return Mth.clamp(actual, min, max);
	}

	public void setActualValue(double actual) {
		this.value = toSlider(actual);
		this.updateMessage();
	}

	@Override
	protected void updateMessage() {
		double actual = getActualValue();
		String shown = step >= 1 ? String.valueOf((long) Math.round(actual)) : String.format("%.2f", actual);
		this.setMessage(Component.literal(label + ": " + shown));
	}

	@Override
	protected void applyValue() {
		onChange.accept(getActualValue());
	}
}
