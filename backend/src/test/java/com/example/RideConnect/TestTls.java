package com.example.RideConnect;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.util.HexFormat;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import org.springframework.test.context.DynamicPropertyRegistry;

/** Ephemeral, mutually trusted loopback identities. No keys in the checkout or test resources. */
final class TestTls {
  private static final String PASSWORD = "synthetic";
  private final Path server;
  private final Path client;
  private final Path trustedClients;

  TestTls() throws Exception {
    Path directory = Files.createTempDirectory("ride-test-tls");
    directory.toFile().deleteOnExit();
    server = generate(directory, "server");
    client = generate(directory, "client");
    trustedClients = directory.resolve("clients.p12");
    trustedClients.toFile().deleteOnExit();
    try (var output = Files.newOutputStream(trustedClients)) {
      trustOnly(client, "client").store(output, PASSWORD.toCharArray());
    }
  }

  private KeyStore trustOnly(Path source, String alias) throws Exception {
    var certificates = KeyStore.getInstance("PKCS12");
    certificates.load(null, null);
    certificates.setCertificateEntry(alias, load(source).getCertificate(alias));
    return certificates;
  }

  private static Path generate(Path directory, String alias) throws Exception {
    var file = directory.resolve(alias + ".p12");
    file.toFile().deleteOnExit();
    var tool = Path.of(System.getProperty("java.home"), "bin", "keytool");
    var process =
        new ProcessBuilder(
                tool.toString(),
                "-genkeypair",
                "-alias",
                alias,
                "-dname",
                "CN=" + alias,
                "-ext",
                "SAN=ip:127.0.0.1",
                "-keyalg",
                "EC",
                "-storetype",
                "PKCS12",
                "-keystore",
                file.toString(),
                "-storepass",
                PASSWORD,
                "-validity",
                "1")
            .start();
    if (process.waitFor() != 0)
      throw new IllegalStateException("Test certificate generation failed");
    return file;
  }

  void configure(DynamicPropertyRegistry properties) {
    properties.add("server.ssl.enabled", () -> true);
    properties.add("server.ssl.client-auth", () -> "want");
    properties.add("server.ssl.key-store", () -> server.toUri().toString());
    properties.add("server.ssl.key-store-password", () -> PASSWORD);
    properties.add("server.ssl.trust-store", () -> trustedClients.toUri().toString());
    properties.add("server.ssl.trust-store-password", () -> PASSWORD);
  }

  private KeyStore load(Path path) throws Exception {
    return KeyStore.getInstance(path.toFile(), PASSWORD.toCharArray());
  }

  SSLContext context(boolean presentCertificate) throws Exception {
    var keys = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
    keys.init(load(client), PASSWORD.toCharArray());
    var trust = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
    trust.init(trustOnly(server, "server"));
    SSLContext context = SSLContext.getInstance("TLS");
    context.init(
        presentCertificate ? keys.getKeyManagers() : new javax.net.ssl.KeyManager[0],
        trust.getTrustManagers(),
        null);
    return context;
  }

  String fingerprint() throws Exception {
    return HexFormat.of()
        .formatHex(
            MessageDigest.getInstance("SHA-256")
                .digest(load(client).getCertificate("client").getEncoded()));
  }
}
