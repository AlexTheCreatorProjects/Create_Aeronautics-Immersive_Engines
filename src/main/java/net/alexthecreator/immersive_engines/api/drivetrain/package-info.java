/**
 * High-speed drivetrain API. A network is all blocks joined through matching {@link net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainPort}s;
 * each rigid group of it turns at one speed (scaled by the gear ratios of the ports). Only
 * {@link net.alexthecreator.immersive_engines.api.drivetrain.RotatingMember}s have inertia and torque; shafts, gearboxes and clutches are massless.
 *
 * <h2>A passive part (shaft-like)</h2>
 * The block implements {@link net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainBlock} and returns
 * {@code new DrivetrainComponent(PortLayouts.axial(axis, 0, 0), DrivetrainComponent.NO_LIMIT, null)}; it calls
 * {@link net.alexthecreator.immersive_engines.api.ImmersiveEnginesApi#drivetrainChanged} from {@code onPlace} and {@code onRemove}.
 *
 * <h2>A member (consumer or producer)</h2>
 * Additionally its block entity implements {@link net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainMemberHost}, the component's
 * {@code memberPos} is the block entity's position, and the server tick calls
 * {@link net.alexthecreator.immersive_engines.api.ImmersiveEnginesApi#touchMember} every tick. Read the speed with
 * {@link net.alexthecreator.immersive_engines.api.drivetrain.RotatingMember#rpm()} of your member, or anywhere with
 * {@link net.alexthecreator.immersive_engines.api.ImmersiveEnginesApi#speedAt}. {@link net.alexthecreator.immersive_engines.api.drivetrain.AnalyzerInfoProvider} adds lines to the
 * Drivetrain Analyzer.
 */
package net.alexthecreator.immersive_engines.api.drivetrain;
