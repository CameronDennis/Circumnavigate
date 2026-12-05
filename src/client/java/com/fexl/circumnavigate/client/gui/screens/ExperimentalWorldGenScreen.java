/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.client.gui.screens;

import com.fexl.circumnavigate.client.gui.components.ValueSlider;
import com.fexl.circumnavigate.options.experimental.ExperimentalSettings;
import com.fexl.circumnavigate.options.experimental.ExperimentalSettings.*;
import com.fexl.circumnavigate.options.experimental.SettingsEnum;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.tabs.GridLayoutTab;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Settings for the experimental world generation features, opened from the world wrapping settings screen.
 * One tab per feature group; each tab starts with the group's master toggle, and the group's other options are
 * greyed out while it is off.
 */
public class ExperimentalWorldGenScreen extends Screen {
	private static final int WIDGET_WIDTH = 150;
	private static final int WIDGET_HEIGHT = 20;

	private final Screen parent;
	private final Consumer<ExperimentalSettings> onDone;

	private HeaderAndFooterLayout layout;
	private final TabManager tabManager = new TabManager(widget -> this.addRenderableWidget(widget), widget -> this.removeWidget(widget));
	private TabNavigationBar tabNavigationBar;
	private CycleButton<Preset> presetButton;
	private int selectedTab = 0;

	//Editable state, turned into an ExperimentalSettings when Done is pressed.
	private ExperimentalSettings.Noise noise;
	private ExperimentalSettings.Stitching stitching;
	private ExperimentalSettings.Debug debug;
	private Preset preset = Preset.CUSTOM;

	public ExperimentalWorldGenScreen(Screen parent, ExperimentalSettings current, Consumer<ExperimentalSettings> onDone) {
		super(Component.literal("Experimental World Gen"));
		this.parent = parent;
		this.onDone = onDone;
		this.noise = current.noise();
		this.stitching = current.stitching();
		this.debug = current.debug();
		this.preset = Preset.match(current);
	}

	private ExperimentalSettings settings() {
		return new ExperimentalSettings(noise, stitching, debug);
	}

	@Override
	protected void init() {
		//Recreated on every (re)build so footer widgets are not added twice.
		this.layout = new HeaderAndFooterLayout(this);

		List<Tab> tabs = List.of(new NoiseTab(), new StitchingTab(), new DebugTab());
		this.tabNavigationBar = TabNavigationBar.builder(this.tabManager, this.width).addTabs(tabs.toArray(new Tab[0])).build();
		this.addRenderableWidget(this.tabNavigationBar);

		LinearLayout footer = this.layout.addToFooter(LinearLayout.horizontal().spacing(8));
		this.presetButton = footer.addChild(CycleButton.<Preset>builder(p -> Component.literal(p.label))
			.withValues(Preset.values())
			.withInitialValue(this.preset)
			.withTooltip(p -> Tooltip.create(Component.literal(p.description)))
			.create(0, 0, WIDGET_WIDTH, WIDGET_HEIGHT, Component.literal("Preset"), (button, value) -> applyPreset(value)));
		footer.addChild(Button.builder(CommonComponents.GUI_DONE, button -> {
			this.onDone.accept(settings());
			this.onClose();
		}).width(100).build());
		footer.addChild(Button.builder(CommonComponents.GUI_CANCEL, button -> this.onClose()).width(100).build());
		this.layout.visitWidgets(this::addRenderableWidget);

		this.tabNavigationBar.selectTab(Math.min(this.selectedTab, tabs.size() - 1), false);
		this.repositionElements();
	}

	@Override
	protected void repositionElements() {
		if(this.tabNavigationBar == null) return;
		this.tabNavigationBar.setWidth(this.width);
		this.tabNavigationBar.arrangeElements();
		int top = this.tabNavigationBar.getRectangle().bottom();
		this.tabManager.setTabArea(new ScreenRectangle(0, top, this.width, this.height - this.layout.getFooterHeight() - top));
		this.layout.setHeaderHeight(top);
		this.layout.arrangeElements();
	}

	@Override
	public void onClose() {
		this.minecraft.setScreen(this.parent);
	}

	private void applyPreset(Preset preset) {
		this.preset = preset;
		if(preset == Preset.CUSTOM) return;
		ExperimentalSettings settings = preset.settings;
		this.noise = settings.noise();
		this.stitching = settings.stitching();
		this.debug = settings.debug();
		rememberTab();
		this.rebuildWidgets();
	}

	/** Any manual edit turns the preset selector to "Custom". */
	private void edited() {
		this.preset = Preset.CUSTOM;
		if(this.presetButton != null) this.presetButton.setValue(Preset.CUSTOM);
	}

	private void rememberTab() {
		Tab current = this.tabManager.getCurrentTab();
		if(current instanceof GroupTab tab) this.selectedTab = tab.index;
	}

	//---- Widget helpers ----

	private static CycleButton<Boolean> toggle(String label, boolean value, String tooltip, Consumer<Boolean> onChange) {
		return CycleButton.onOffBuilder(value)
			.withTooltip(v -> Tooltip.create(Component.literal(tooltip)))
			.create(0, 0, WIDGET_WIDTH, WIDGET_HEIGHT, Component.literal(label), (button, v) -> onChange.accept(v));
	}

	private static <E extends Enum<E> & SettingsEnum> CycleButton<E> choice(String label, E[] values, E value, String tooltip, Consumer<E> onChange) {
		return CycleButton.<E>builder(e -> Component.literal(e.label()))
			.withValues(values)
			.withInitialValue(value)
			.withTooltip(v -> Tooltip.create(Component.literal(tooltip)))
			.create(0, 0, WIDGET_WIDTH, WIDGET_HEIGHT, Component.literal(label), (button, v) -> onChange.accept(v));
	}

	private static ValueSlider slider(String label, double min, double max, double step, double value, String tooltip, Consumer<Double> onChange) {
		ValueSlider slider = new ValueSlider(WIDGET_WIDTH, WIDGET_HEIGHT, label, min, max, step, value, onChange::accept);
		slider.setTooltip(Tooltip.create(Component.literal(tooltip)));
		return slider;
	}

	/**
	 * A tab whose first row is the group's master toggle; the remaining widgets are only active while it is on.
	 */
	private abstract class GroupTab extends GridLayoutTab {
		final int index;
		private final List<AbstractWidget> options = new ArrayList<>();
		protected final GridLayout.RowHelper rows;

		GroupTab(String title, int index) {
			super(Component.literal(title));
			this.index = index;
			this.layout.rowSpacing(6).columnSpacing(10);
			this.rows = this.layout.createRowHelper(2);
		}

		protected void master(String label, boolean value, String tooltip, Consumer<Boolean> onChange) {
			this.rows.addChild(toggle(label, value, tooltip, v -> {
				onChange.accept(v);
				edited();
				setOptionsActive(v);
			}), 2);
		}

		protected void note(String text) {
			this.rows.addChild(new MultiLineTextWidget(Component.literal(text), ExperimentalWorldGenScreen.this.font).setMaxWidth(WIDGET_WIDTH * 2 + 10), 2);
		}

		protected <T extends AbstractWidget> T option(T widget) {
			this.options.add(widget);
			return this.rows.addChild(widget);
		}

		protected void setOptionsActive(boolean active) {
			for(AbstractWidget widget : this.options) widget.active = active;
		}
	}

	private class NoiseTab extends GroupTab {
		NoiseTab() {
			super("Noise", 0);
			ExperimentalSettings.Noise n = noise;
			master("Noise", n.enabled(), "Replace 0.7's torus noise. Off: 0.7 noise runs unchanged. Needs Wrapped World Gen.",
				v -> noise = noise.withEnabled(v));
			note("Fixed at world creation. Only applies with Wrapped World Gen on.");
			option(choice("Mode", NoiseMode.values(), n.mode(),
				"Periodic lattice: vanilla 3D noise whose grid repeats at the world width. Torus, scaled: 0.7's torus with vanilla feature sizes.",
				v -> { noise = new ExperimentalSettings.Noise(noise.enabled(), v, noise.terrainScale(), noise.climateScale(), noise.minRepeats(), noise.rounding(), noise.domainWarp(), noise.warpStrength(), noise.verticalBlend()); edited(); }));
			option(choice("Period Rounding", PeriodRounding.values(), n.rounding(),
				"How each octave's frequency is nudged so a whole number of periods fits in the world.",
				v -> { noise = new ExperimentalSettings.Noise(noise.enabled(), noise.mode(), noise.terrainScale(), noise.climateScale(), noise.minRepeats(), v, noise.domainWarp(), noise.warpStrength(), noise.verticalBlend()); edited(); }));
			option(slider("Terrain Scale", 0.25, 4.0, 0.05, n.terrainScale(),
				"Multiplier on the horizontal size of hills and terrain detail.",
				v -> { noise = new ExperimentalSettings.Noise(noise.enabled(), noise.mode(), v, noise.climateScale(), noise.minRepeats(), noise.rounding(), noise.domainWarp(), noise.warpStrength(), noise.verticalBlend()); edited(); }));
			option(slider("Biome Scale", 0.25, 4.0, 0.05, n.climateScale(),
				"Multiplier on the size of biomes and continents (temperature, humidity, continentalness, erosion, weirdness).",
				v -> { noise = new ExperimentalSettings.Noise(noise.enabled(), noise.mode(), noise.terrainScale(), v, noise.minRepeats(), noise.rounding(), noise.domainWarp(), noise.warpStrength(), noise.verticalBlend()); edited(); }));
			option(slider("Min Repeats", 1, 8, 1, n.minRepeats(),
				"Minimum times any noise pattern repeats across the world. 1 allows one continent per world.",
				v -> { noise = new ExperimentalSettings.Noise(noise.enabled(), noise.mode(), noise.terrainScale(), noise.climateScale(), (int) Math.round(v), noise.rounding(), noise.domainWarp(), noise.warpStrength(), noise.verticalBlend()); edited(); }));
			option(toggle("Domain Warp", n.domainWarp(),
				"Keep vanilla's horizontal warping of terrain shapes.",
				v -> { noise = new ExperimentalSettings.Noise(noise.enabled(), noise.mode(), noise.terrainScale(), noise.climateScale(), noise.minRepeats(), noise.rounding(), v, noise.warpStrength(), noise.verticalBlend()); edited(); }));
			option(slider("Warp Strength", 0.0, 2.0, 0.05, n.warpStrength(),
				"Multiplier on the domain warp offset.",
				v -> { noise = new ExperimentalSettings.Noise(noise.enabled(), noise.mode(), noise.terrainScale(), noise.climateScale(), noise.minRepeats(), noise.rounding(), noise.domainWarp(), v, noise.verticalBlend()); edited(); }));
			option(slider("Vertical Blend", 0.0, 1.0, 0.05, n.verticalBlend(),
				"Torus mode only: weight of the vertical noise term. 0.7 uses 0.5.",
				v -> { noise = new ExperimentalSettings.Noise(noise.enabled(), noise.mode(), noise.terrainScale(), noise.climateScale(), noise.minRepeats(), noise.rounding(), noise.domainWarp(), noise.warpStrength(), v); edited(); }));
			setOptionsActive(n.enabled());
		}
	}

	private class StitchingTab extends GroupTab {
		StitchingTab() {
			super("Seam Stitching", 1);
			ExperimentalSettings.Stitching s = stitching;
			master("Seam Stitching", s.enabled(), "Continue features, caves and structures across the wrap seam. Off: 0.7 behaviour.",
				v -> stitching = stitching.withEnabled(v));
			note("Only affects chunks generated while on.");
			option(toggle("Features", s.neighbors(),
				"Trees, ores and other features near the seam continue into chunks on the other side.",
				v -> { stitching = new ExperimentalSettings.Stitching(stitching.enabled(), v, stitching.carvers(), stitching.biomeFuzz(), stitching.aquifers(), stitching.structures(), stitching.seamExclusion(), stitching.gridFit()); edited(); }));
			option(toggle("Caves", s.carvers(),
				"Caves and canyons that start across the seam carve into chunks on this side.",
				v -> { stitching = new ExperimentalSettings.Stitching(stitching.enabled(), stitching.neighbors(), v, stitching.biomeFuzz(), stitching.aquifers(), stitching.structures(), stitching.seamExclusion(), stitching.gridFit()); edited(); }));
			option(toggle("Biome Edges", s.biomeFuzz(),
				"Biome border jitter uses wrapped coordinates, so borders line up at the seam.",
				v -> { stitching = new ExperimentalSettings.Stitching(stitching.enabled(), stitching.neighbors(), stitching.carvers(), v, stitching.aquifers(), stitching.structures(), stitching.seamExclusion(), stitching.gridFit()); edited(); }));
			option(toggle("Aquifers & Veins", s.aquifers(),
				"Aquifer water levels and ore veins use wrapped coordinates.",
				v -> { stitching = new ExperimentalSettings.Stitching(stitching.enabled(), stitching.neighbors(), stitching.carvers(), stitching.biomeFuzz(), v, stitching.structures(), stitching.seamExclusion(), stitching.gridFit()); edited(); }));
			option(choice("Structures", StructureMode.values(), s.structures(),
				"Unchanged: 0.7 behaviour. Keep away from seam: no structure starts near the seam. Wrapped: structures may cross it.",
				v -> { stitching = new ExperimentalSettings.Stitching(stitching.enabled(), stitching.neighbors(), stitching.carvers(), stitching.biomeFuzz(), stitching.aquifers(), v, stitching.seamExclusion(), stitching.gridFit()); edited(); }));
			option(slider("Seam Exclusion", 0, 16, 1, s.seamExclusion(),
				"Keep away from seam: chunks from the seam where structures may not start.",
				v -> { stitching = new ExperimentalSettings.Stitching(stitching.enabled(), stitching.neighbors(), stitching.carvers(), stitching.biomeFuzz(), stitching.aquifers(), stitching.structures(), (int) Math.round(v), stitching.gridFit()); edited(); }));
			option(choice("Grid Fit", GridFit.values(), s.gridFit(),
				"How structure spacing grids are fitted to the world width so structures aren't crowded at the seam.",
				v -> { stitching = new ExperimentalSettings.Stitching(stitching.enabled(), stitching.neighbors(), stitching.carvers(), stitching.biomeFuzz(), stitching.aquifers(), stitching.structures(), stitching.seamExclusion(), v); edited(); }));
			setOptionsActive(s.enabled());
		}
	}

	private class DebugTab extends GroupTab {
		DebugTab() {
			super("Debug", 2);
			ExperimentalSettings.Debug d = debug;
			master("Debug", d.enabled(), "Diagnostics for testing the seam. Never changes terrain.",
				v -> debug = debug.withEnabled(v));
			note("Can be used with any world. /circumnavigate seamcheck works while on.");
			option(toggle("Seam Markers", d.seamMarkers(),
				"Show a particle line along the seam.",
				v -> { debug = new ExperimentalSettings.Debug(debug.enabled(), v, debug.f3Info(), debug.seamLog()); edited(); }));
			option(toggle("F3 Info", d.f3Info(),
				"Show wrapping and noise details on the F3 screen.",
				v -> { debug = new ExperimentalSettings.Debug(debug.enabled(), debug.seamMarkers(), v, debug.seamLog()); edited(); }));
			option(toggle("Seam Log", d.seamLog(),
				"Log wrapped neighbour lookups and structures placed across the seam.",
				v -> { debug = new ExperimentalSettings.Debug(debug.enabled(), debug.seamMarkers(), debug.f3Info(), v); edited(); }));
			setOptionsActive(d.enabled());
		}
	}

	/**
	 * Starting points for testing. Editing any option switches the selector to "Custom".
	 */
	private enum Preset {
		CUSTOM("Custom", "Your own combination.", null),
		OFF("All off (0.7)", "Every experimental feature off: generation is exactly 0.7's.", ExperimentalSettings.DEFAULT),
		SAFE("Safe", "Periodic noise and seam stitching, with structures kept away from the seam.",
			new ExperimentalSettings(
				ExperimentalSettings.Noise.DEFAULT.withEnabled(true),
				ExperimentalSettings.Stitching.DEFAULT.withEnabled(true),
				ExperimentalSettings.Debug.DEFAULT)),
		SEAMLESS("Seamless", "Periodic noise and full seam stitching, including structures that cross the seam.",
			new ExperimentalSettings(
				ExperimentalSettings.Noise.DEFAULT.withEnabled(true),
				new ExperimentalSettings.Stitching(true, true, true, true, true, StructureMode.WRAPPED, 0, GridFit.CHECK_WRAPPED),
				ExperimentalSettings.Debug.DEFAULT)),
		TESTING("Testing", "Seamless, plus all debug tools.",
			new ExperimentalSettings(
				ExperimentalSettings.Noise.DEFAULT.withEnabled(true),
				new ExperimentalSettings.Stitching(true, true, true, true, true, StructureMode.WRAPPED, 0, GridFit.CHECK_WRAPPED),
				new ExperimentalSettings.Debug(true, true, true, true)));

		final String label;
		final String description;
		final ExperimentalSettings settings;

		Preset(String label, String description, ExperimentalSettings settings) {
			this.label = label;
			this.description = description;
			this.settings = settings;
		}

		static Preset match(ExperimentalSettings settings) {
			for(Preset preset : values()) {
				if(preset.settings != null && preset.settings.equals(settings)) return preset;
			}
			return CUSTOM;
		}
	}
}
