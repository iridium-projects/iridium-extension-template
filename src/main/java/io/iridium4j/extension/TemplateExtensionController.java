package io.iridium4j.extension;

import io.iridium4j.core.condition.RequiresProperty;
import io.iridium4j.web.controller.RestController;
import io.iridium4j.web.controller.mapping.GET;
import io.iridium4j.web.response.Response;

/**
 * Template extension controller demonstrating declarative dynamic routes and
 * property-gated registration without a manual {@code WebRegistrar}.
 */
@RestController("${iridium.template.path:/extension}")
@RequiresProperty(name = "iridium.template.enabled", havingValue = "true", matchIfMissing = true)
public final class TemplateExtensionController {

  private final TemplateExtensionConfig config;

  /**
   * Creates the controller with its bound extension configuration.
   *
   * @param config the template extension configuration
   */
  public TemplateExtensionController(final TemplateExtensionConfig config) {
    this.config = config;
  }

  /**
   * Returns the configured extension message.
   *
   * @return HTTP {@code 200} response carrying the configured message
   */
  @GET
  public Response<String> info() {
    return Response.ok(this.config.message());
  }
}
