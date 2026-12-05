package com.oyunadasi.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SpaForwardController {

    @GetMapping({"/oyunlar", "/oda", "/join/{code}", "/liderlik", "/profil"})
    public String forwardToSpa() {
        return "forward:/index.html";
    }
}
