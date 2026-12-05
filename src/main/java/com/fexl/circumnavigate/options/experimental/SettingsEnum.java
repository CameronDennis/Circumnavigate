/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.options.experimental;

import com.mojang.serialization.Codec;

/**
 * An enum shown in the settings screen and saved by name.
 */
public interface SettingsEnum {
	String label();

	/**
	 * Saves by constant name. Unknown names (e.g. from a newer version) decode to {@code fallback} instead of failing.
	 */
	static <E extends Enum<E>> Codec<E> codec(Class<E> type, E fallback) {
		return Codec.STRING.xmap(name -> {
			try {
				return Enum.valueOf(type, name);
			} catch (IllegalArgumentException e) {
				return fallback;
			}
		}, Enum::name);
	}
}
