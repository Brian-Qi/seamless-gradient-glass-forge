package com.ixce.gradientglass.compat;

/** A transformation applied to quads before they are emitted. Return false to discard the quad. */
@FunctionalInterface
public interface QuadTransform {
    boolean transform(MutableQuadView quad);
}
