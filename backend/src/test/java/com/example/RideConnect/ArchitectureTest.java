package com.example.RideConnect;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.*;
import java.util.spi.ToolProvider;
import org.junit.jupiter.api.Test;

class ArchitectureTest {
  @Test
  void checkCompiledDependencies() {
    var output = new StringWriter();
    var writer = new PrintWriter(output);
    assertThat(
            ToolProvider.findFirst("jdeps")
                .orElseThrow()
                .run(writer, writer, "-verbose:class", "-filter:none", "target/classes"))
        .isZero();
    String root = "com.example.RideConnect.";
    String directory = root + "account.directory.";
    var edges =
        output
            .toString()
            .lines()
            .map(String::trim)
            .filter(s -> s.startsWith(root))
            .map(s -> s.split("\\s+"))
            .toList();
    assertThat(edges).anyMatch(e -> e[0].equals(directory + "AccountDirectory"));
    for (var edge : edges) {
      String from = edge[0], to = edge[2];
      if (from.startsWith(directory)) {
        if (to.startsWith(root)) assertThat(to).startsWith(directory);
        if (!from.equals(directory + "JdbcDirectoryStore"))
          assertThat(to).doesNotStartWith("org.springframework.jdbc").doesNotStartWith("java.sql");
        assertThat(to)
            .doesNotStartWith("org.springframework.web")
            .doesNotStartWith("jakarta.servlet");
      } else if (to.startsWith(directory)) {
        assertThat(to.substring(directory.length()))
            .isIn(
                "AccountDirectory",
                "AccountDirectory$Page",
                "AccountDirectory$Entry",
                "InvalidDirectoryQuery");
      }
      assertThat(to).isNotIn("java.lang.ProcessBuilder", "java.lang.Runtime");
      if (from.startsWith(root + "api.controller."))
        assertThat(to)
            .doesNotStartWith(root + "infrastructure.persistence.")
            .doesNotStartWith("org.springframework.jdbc")
            .doesNotStartWith("jakarta.persistence");
    }
  }
}
