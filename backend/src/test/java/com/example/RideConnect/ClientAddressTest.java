package com.example.RideConnect;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.RideConnect.common.ratelimit.ClientAddress;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class ClientAddressTest {
  @Test
  void onlyTrustOneLiteralFromConfiguredPeer() {
    var request = new MockHttpServletRequest();
    request.setRemoteAddr("192.0.2.1");
    var trusted = new ClientAddress("192.0.2.1");
    request.addHeader("X-Forwarded-For", "192.0.2.2");
    assertThat(new ClientAddress("").resolve(request)).isEqualTo("192.0.2.1");
    assertThat(new ClientAddress("192.0.2.9").resolve(request)).isEqualTo("192.0.2.1");
    assertThat(trusted.resolve(request)).isEqualTo("192.0.2.2");
    request.addHeader("X-Forwarded-For", "192.0.2.3");
    assertThat(trusted.resolve(request)).isEqualTo("192.0.2.1");
    for (String bad : new String[] {"192.0.2.2, 192.0.2.3", "other.invalid", "999.1.2.3", ""}) {
      request.removeHeader("X-Forwarded-For");
      request.addHeader("X-Forwarded-For", bad);
      assertThat(trusted.resolve(request)).isEqualTo("192.0.2.1");
    }
  }
}
