package com.reactivemobs;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, ReactiveMobs.MODID);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SWEAT =
            PARTICLE_TYPES.register("sweat", () -> new SimpleParticleType(false));

    private ModParticles() {}
}
