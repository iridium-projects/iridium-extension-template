package cc.asylum.iridium.extension;

import cc.asylum.iridium.core.annotation.Internal;
import cc.asylum.iridium.web.response.Response;
import cc.asylum.iridium.web.router.Router;
import cc.asylum.iridium.web.webserver.WebRegistrar;

@Internal
public final class TemplateWebRegistrar implements WebRegistrar {

  @Override
  public void register(final Router router) {
    router.register("GET", "/extension", request -> Response.ok("iridium-extension-template"));
  }
}
