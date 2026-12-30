package io.iridium4j.extension;

import io.iridium4j.config.Environment;
import io.iridium4j.core.bean.BeanPool;
import io.iridium4j.web.router.Router;
import io.iridium4j.web.test.HttpTestClient;
import org.junit.jupiter.api.Test;

import java.util.Map;

final class TemplateExtensionTest {

  @Test
  void servesDefaultEndpointWhenEnabled() {
    final HttpTestClient client = this.createClient(Map.of());
    client.get("/extension").send()
      .expectOk()
      .expectBodyContains("iridium-extension-template");
  }

  @Test
  void honoursCustomPathAndMessageConfiguration() {
    final HttpTestClient client = this.createClient(Map.of(
      "iridium.template.path", "/custom-ext",
      "iridium.template.message", "custom-hello"
    ));

    client.get("/extension").send().expectStatus(404);
    client.get("/custom-ext").send()
      .expectOk()
      .expectBodyContains("custom-hello");
  }

  @Test
  void disablesEndpointWhenEnabledIsFalse() {
    final HttpTestClient client = this.createClient(Map.of("iridium.template.enabled", "false"));
    client.get("/extension").send().expectStatus(404);
  }

  private HttpTestClient createClient(final Map<String, String> properties) {
    final BeanPool pool = BeanPool.create();
    pool.loadRegistrars(Thread.currentThread().getContextClassLoader());
    pool.replace(Environment.class, Environment.of(properties));
    pool.ready();
    return HttpTestClient.mock(Router.load(pool));
  }
}
