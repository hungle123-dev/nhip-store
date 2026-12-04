/**
 * Shared kernel and cross-cutting infrastructure used by every business module.
 *
 * <p>Keep it small: only types that at least three modules need belong here
 * (docs/engineering/repo-structure.md 2.1). This module must never depend on a business module.
 */
@ApplicationModule(displayName = "Shared", type = ApplicationModule.Type.OPEN)
@NullMarked
package com.fashionshop.shared;

import org.jspecify.annotations.NullMarked;
import org.springframework.modulith.ApplicationModule;
