package com.reactivemobs;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(ReactiveMobs.MODID)
public class ReactiveMobs {
    public static final String MODID = "reactive_mobs";
    public ReactiveMobs(IEventBus modEventBus) {
        ModParticles.PARTICLE_TYPES.register(modEventBus);
        ModSounds.SOUNDS.register(modEventBus);
    }
}
