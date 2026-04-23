package com.example.RideConnect;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/")
public class RootController {

    @GetMapping()
    public String sayHello() {
        return "<h1>Hello Spring!</h1> </br> <p> Welcome to RideConnect a ride-sharing platform.</p> </br> <p> this is a temporary page, project is still under development";
    }
}
