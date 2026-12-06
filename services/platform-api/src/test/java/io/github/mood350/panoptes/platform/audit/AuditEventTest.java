package io.github.mood350.panoptes.platform.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.mood350.panoptes.platform.audit.AuditEvent.ActorType;
import java.util.UUID;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

/** CA-C4 côté application : un jeton, un cookie ou un texte libre n'entre jamais dans un événement. */
class AuditEventTest {

    /** Valeurs synthétiques ayant la forme de secrets ; aucune n'est un vrai jeton. */
    @ParameterizedTest
    @ValueSource(strings = {
            "eyJhbGciOiJSUzI1NiJ9.eyJzdWIiOiJmaWN0aWYifQ.c2lnbmF0dXJl",
            "eyJhbGciOiJub25lIn0",
            "prefix-eyJhbGciOiJSUzI1NiJ9",
            "Bearer abc",
            "__Host-panoptes_session=abc123",
            "XSRF-TOKEN=abc",
            "texte libre avec espaces",
            "a/b+c==",
            ""})
    void secretLikeOrFreeTextValuesAreRefusedWithoutEchoingThem(String value) {
        UUID correlation = UUID.randomUUID();
        IllegalArgumentException refused = org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> AuditEvent.success(null, ActorType.USER, value, "tenant.member.add", null, null, correlation));
        if (!value.isEmpty()) {
            assertThat(refused.getMessage()).doesNotContain(value);
        }
        assertThatThrownBy(() -> AuditEvent.success(null, ActorType.USER, "u1", "tenant.member.add", "user", value,
                correlation)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void validEventsAreAccepted() {
        UUID tenant = UUID.randomUUID();
        AuditEvent ok = AuditEvent.success(tenant, ActorType.USER, UUID.randomUUID().toString(), "tenant.member.add",
                "user", UUID.randomUUID().toString(), UUID.randomUUID());
        assertThat(ok.outcome()).isEqualTo(AuditEvent.Outcome.SUCCESS);
        AuditEvent denied = AuditEvent.denied(tenant, ActorType.INTEGRATION, "panoptes-it-tenant-a",
                "transaction.read", "transaction", "tx-0001", "CROSS_TENANT", UUID.randomUUID());
        assertThat(denied.reasonCode()).isEqualTo("CROSS_TENANT");
    }

    @Test
    void inconsistentEventsAreRefused() {
        UUID c = UUID.randomUUID();
        assertThatThrownBy(() -> AuditEvent.success(null, ActorType.SYSTEM, null, "Tenant Create", null, null, c))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AuditEvent.success(null, ActorType.SYSTEM, null, "tenant.create", "tenant", null, c))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AuditEvent(UUID.randomUUID(), null, ActorType.SYSTEM, null, "tenant.create", null,
                null, AuditEvent.Outcome.SUCCESS, "CROSS_TENANT", c)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AuditEvent.denied(null, ActorType.SYSTEM, null, "tenant.create", null, null,
                "pas un code", c)).isInstanceOf(IllegalArgumentException.class);
    }
}
