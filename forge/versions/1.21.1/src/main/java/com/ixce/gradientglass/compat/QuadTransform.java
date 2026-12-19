package com.ixce.gradientglass.compat;

@FunctionalInterface
public interface QuadTransform {
    boolean transform(MutableQuadView quad);
}
