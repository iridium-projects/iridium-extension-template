package io.iridium4j.nextcloud;

import io.iridium4j.core.annotation.Internal;
import io.iridium4j.web.response.Response;
import io.iridium4j.web.router.Router;
import io.iridium4j.web.webserver.WebRegistrar;

/**
 * Template {@link WebRegistrar} that registers a single example route.
 */
@Internal
public final class TemplateWebRegistrar implements WebRegistrar {

  /**
   * Registers the example {@code GET /extension} route.
   *
   * @param router the router to register the route on
   */
  @Override
  public void register(final Router router) {
    router.register("GET", "/extension", request -> Response.ok("iridium-extension-template"));
  }
}
