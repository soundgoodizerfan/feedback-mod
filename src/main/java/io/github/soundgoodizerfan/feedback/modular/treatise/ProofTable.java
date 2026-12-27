// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.treatise;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.soundgoodizerfan.feedback.core.DataTable;

import net.minecraft.resources.ResourceLocation;

/**
 * The proof sets ({@code data/<ns>/proof/<school>_<volume>.json}): per volume, the gated item ids and modular type ids its proof physically
 * needs. Those, and only those, can be built without the volume, as prototypes ({@link Prototypes}).
 */
public final class ProofTable extends DataTable<ProofTable.Proof> {

    /** {@code volume} is a school field naming one volume ({@code "explosives:1"}). */
    public record Proof(String volume, List<ResourceLocation> parts) {

        public static final Codec<Proof> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("volume").forGetter(Proof::volume),
                ResourceLocation.CODEC.listOf().fieldOf("parts").forGetter(Proof::parts)).apply(i, Proof::new));
    }

    private static final ProofTable INSTANCE = new ProofTable();

    private ProofTable() {
        super("proof", Proof.CODEC, Proof.CODEC, "proof sets");
    }

    public static ProofTable get() {
        return INSTANCE;
    }
}
