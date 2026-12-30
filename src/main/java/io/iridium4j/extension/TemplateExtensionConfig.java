package io.iridium4j.extension;

import io.iridium4j.config.ConfigurationProperties;
import io.iridium4j.config.Default;

/**
 * Configuration for the template extension endpoints.
 *
 * @param enabled whether the template extension endpoint is registered
 * @param path    HTTP path for the template extension endpoint
 * @param message response message served by the endpoint
 */
@ConfigurationProperties("iridium.template")
public record TemplateExtensionConfig(
  @Default("true") boolean enabled,
  @Default("/extension") String path,
  @Default("iridium-extension-template") String message
) {
}
