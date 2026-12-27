/**
 * The Immersive Engines API: the only packages addons should use (everything outside {@code api} is internal and may
 * change in any release). {@link net.alexthecreator.immersive_engines.api.ImmersiveEnginesApi#VERSION} is raised on incompatible changes.
 *
 * <h2>Packages</h2>
 * <ul>
 *   <li>{@link net.alexthecreator.immersive_engines.api.ImmersiveEnginesApi}: world queries (engine at a position, drivetrain speed) and the
 *       calls a drivetrain block must make.</li>
 *   <li>{@code api.engine}: register your own engine ({@link net.alexthecreator.immersive_engines.api.engine.EngineTypes},
 *       {@link net.alexthecreator.immersive_engines.api.engine.EngineType}), its tuning ({@link net.alexthecreator.immersive_engines.api.engine.EngineDefinition}), runtime
 *       ({@link net.alexthecreator.immersive_engines.api.engine.EngineRuntimes}) and sound ({@link net.alexthecreator.immersive_engines.api.engine.EngineVoice}); read or control
 *       an engine through {@link net.alexthecreator.immersive_engines.api.engine.EngineInfo}.</li>
 *   <li>{@code api.drivetrain}: take part in the high-speed (RPM) drivetrain, which is separate from Create's kinetic
 *       network: shafts and other passive parts implement {@link net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainBlock}; parts
 *       with inertia or torque (consumers, generators) also own a {@link net.alexthecreator.immersive_engines.api.drivetrain.RotatingMember}
 *       through {@link net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainMemberHost}.</li>
 *   <li>{@code api.multiblock}: port slots of an engine structure.</li>
 * </ul>
 *
 * <h2>Registering an engine</h2>
 * From your mod constructor (before the registries fire):
 * <pre>{@code
 * MultiblockDefinition structure = MultiblockDefinition.builder(id, MY_CONTROLLER).build(); // data/<ns>/structure/multiblock/<id>.nbt
 * EngineTypes.register(EngineType.builder(id, MY_CONTROLLER)
 *         .structure(structure, List.of(new PortSlot(new Vec3i(1, 0, 1), RelativeFacing.RIGHT)))
 *         .engine(myDefinition, EngineRuntimes.SPARK_IGNITION)
 *         .fuel(IETags.Fluids.GASOLINE)
 *         .sound(EngineVoice.GASOLINE)
 *         .build());
 * }</pre>
 * The controller block must be an {@code EngineControllerBlock}. {@code MultiblockDefinition} (package
 * {@code multiblock}) and the fuel tags in {@code util.IETags} are the two non-API types this needs; their builder and
 * tag names are kept stable.
 *
 * <h2>Units</h2>
 * Speeds in RPM, torque in N·m, power in W, inertia in kg·m², temperatures in °C, fluids in mB, energy in FE
 * ({@link net.alexthecreator.immersive_engines.api.engine.EngineUnits} converts).
 */
package net.alexthecreator.immersive_engines.api;
