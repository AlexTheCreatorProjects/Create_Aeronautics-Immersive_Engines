package net.alexthecreator.create_aeronautics_immersive_engines.multiblock;

/**
 * Marker for member blocks that carry {@link MultiblockFormation#SLOT}: which of the structure's positions for this
 * block type they fill, so their formed look can be "their cell" of one whole-structure model (split model). Only
 * blocks that need it implement this (ports and gearbox casings do not), to keep block-state counts small.
 */
public interface SlottedMultiblockPart {
}
