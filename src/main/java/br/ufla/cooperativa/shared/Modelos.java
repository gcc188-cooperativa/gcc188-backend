package br.ufla.cooperativa.shared;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/** Conversões entre tipos de domínio e tipos canônicos do contrato OpenAPI. */
public final class Modelos {
    private Modelos() {}

    public static OffsetDateTime dataHora(Instant i) {
        return i == null ? null : OffsetDateTime.ofInstant(i, ZoneOffset.UTC);
    }
}
