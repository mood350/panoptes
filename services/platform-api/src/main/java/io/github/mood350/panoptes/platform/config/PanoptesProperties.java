package io.github.mood350.panoptes.platform.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Configuration propre à PANOPTES, validée au démarrage : une valeur absente ou invalide
 * arrête l'application au lieu de produire une erreur plus tard.
 */
@Validated
@ConfigurationProperties("panoptes")
public record PanoptesProperties(@NotNull @Valid RiskEngine riskEngine) {

    /** Service de calcul Python, joignable uniquement par le réseau interne. */
    public record RiskEngine(@NotNull URI baseUrl) {}
}
