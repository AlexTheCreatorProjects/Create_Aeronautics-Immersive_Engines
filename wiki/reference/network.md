# `net.alexthecreator.immersive_engines.network`

## IENetwork

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/network/IENetwork.java)

Custom packets. Client handlers are referenced only inside lambdas, which run on the client alone.

<details><summary>Public members (1)</summary>

- `register(modEventBus)` *(static)*

</details>

## MultiblockProblemsPayload

*record* `(BlockPos controller, List<BlockPos> missing, List<BlockPos> wrong) implements CustomPacketPayload` · [source](../../src/main/java/net/alexthecreator/immersive_engines/network/MultiblockProblemsPayload.java)

Server → client: highlight the blocks that keep a multiblock from forming (missing = green, wrong = red). Positions
are level positions (inside a ship's plot when the multiblock is on a ship; the client maps them into the world).
Empty lists clear the highlight of that controller.

<details><summary>Public members (3)</summary>

- `TYPE` *(static)* — Type<MultiblockProblemsPayload>
- `STREAM_CODEC` *(static)* — StreamCodec<RegistryFriendlyByteBuf, MultiblockProblemsPayload>
- `type()`

</details>

