package com.mycompany.sentry.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Controller cho Kanji Detail Page
 */
@Controller
@RequestMapping("/kanji")
public class KanjiController {

    @GetMapping("/detail/{character}")
    public String detail(@PathVariable("character") String character, Model model) {
        model.addAttribute("character", character);
        return "Kanji/detail";
    }
}

