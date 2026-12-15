package cc.asylum.iridium.extension;

import cc.asylum.iridium.core.annotation.Internal;
import cc.asylum.iridium.web.response.Response;
import cc.asylum.iridium.web.router.Router;
import cc.asylum.iridium.web.webserver.WebRegistrar;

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
