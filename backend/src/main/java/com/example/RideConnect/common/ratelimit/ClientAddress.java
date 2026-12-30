package com.example.RideConnect.common.ratelimit;

import jakarta.servlet.http.HttpServletRequest;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Collections;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** One trusted ingress must replace X-Forwarded-For with a single numeric address. */
@Component
public class ClientAddress {
  private final String trustedPeer;

  public ClientAddress(@Value("${app.trusted-proxy:}") String trustedPeer) {
    this.trustedPeer = trustedPeer;
  }

  public String resolve(HttpServletRequest request) {
    String peer = request.getRemoteAddr();
    if (trustedPeer.isBlank() || !trustedPeer.equals(peer)) return peer;
    var headers = Collections.list(request.getHeaders("X-Forwarded-For"));
    if (headers.size() != 1) return peer;
    String address = headers.getFirst().strip();
    if (!address.matches("([0-9]{1,3}\\.){3}[0-9]{1,3}")
        && !(address.contains(":") && address.matches("[0-9a-fA-F:.]{2,45}"))) return peer;
    try {
      return InetAddress.getByName(address).getHostAddress();
    } catch (UnknownHostException invalid) {
      return peer;
    }
  }
}
