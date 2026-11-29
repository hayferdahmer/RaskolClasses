// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.ability.passive;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class PassiveListenerTest {

    @Test
    void preCapDispatchIsSafeWhenNoAttackerContextExists() {
        PassiveListener listener = new PassiveListener(null);

        assertEquals(12.5, listener.modifyOutgoingDamageBeforeCaps(null, null, 12.5));
    }
}
