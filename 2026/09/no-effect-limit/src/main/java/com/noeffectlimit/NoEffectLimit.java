package com.noeffectlimit;

import net.fabricmc.api.ModInitializer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NoEffectLimit implements ModInitializer {
	public static final String MOD_ID = "noeffectlimit";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// Everything happens in the mixins.
		LOGGER.info("Potion effect level limit removed");
	}
}
