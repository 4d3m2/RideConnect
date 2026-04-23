package com.example.RideConnect;

import com.example.RideConnect.common.LogMessages;
import org.slf4j.LoggerFactory;
import org.slf4j.Logger;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/")
public class RootController {

  private static final Logger log = LoggerFactory.getLogger(RootController.class);

  @GetMapping()
  public String sayHello() {
    log.info(LogMessages.RootExample.fetchStart());
    return "<h1>Hello Spring!</h1> </br> <p> Welcome to RideConnect a ride-sharing platform.</p> </br> <p> this is a temporary page, project is still under development";
  }
}
