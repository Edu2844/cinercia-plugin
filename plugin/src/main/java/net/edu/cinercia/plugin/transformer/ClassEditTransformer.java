/*
 * Derived from Architectury Transformer:
 * dev.architectury.transformer.transformers.base.ClassEditTransformer
 *
 * Copyright (c) 2020, 2021, 2022 architectury
 * https://github.com/architectury/architectury-transformer
 *
 * Licensed under the MIT License.
 *
 */
package net.edu.cinercia.plugin.transformer;

import org.objectweb.asm.tree.ClassNode;

import java.util.Map;
import java.util.Set;

// Annotations this transformer looks for
public interface ClassEditTransformer {

    Set<String> annotations();

    default void supplyProperties(Map<String, String> properties) {}

    ClassNode doEdit(String name, ClassNode node);
}