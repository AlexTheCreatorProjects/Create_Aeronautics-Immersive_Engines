package net.alexthecreator.create_aeronautics_immersive_engines.network;

import net.alexthecreator.create_aeronautics_immersive_engines.client.MultiblockProblemHighlights;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Custom packets. Client handlers are referenced only inside lambdas, which run on the client alone. */
public final class IENetwork {
    private static final String VERSION = "1";

    private IENetwork() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(IENetwork::registerPayloads);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(VERSION);
        registrar.playToClient(MultiblockProblemsPayload.TYPE, MultiblockProblemsPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> MultiblockProblemHighlights.show(payload)));
    }
}
